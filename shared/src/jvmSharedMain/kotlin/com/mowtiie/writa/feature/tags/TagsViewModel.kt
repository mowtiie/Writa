package com.mowtiie.writa.feature.tags

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.core.datastore.tagBranch
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.TagPath
import com.mowtiie.writa.feature.notes.Tags
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import java.security.GeneralSecurityException

/** The tag picked on the desktop's Tags page, and the notes in the list under it. */
data class TagSelection(
    val tag: String,
    val notes: List<Note>,
    /** Null once no note anywhere has the tag. */
    val summary: TagSummary? = null,
)

data class TagsUiState(
    /** The rows shown: the tree's open branches, searched and sorted. */
    val tags: List<TagEntry> = emptyList(),
    /** False until the notes have been read once, so an empty list is not mistaken for no tags. */
    val isLoaded: Boolean = false,
    /** Every tag, for the rename dialog's merge check: a name can clash with a tag the search hides. */
    val allTags: List<String> = emptyList(),
    val search: String = "",
    val isSearchOpen: Boolean = false,
    val sort: TagSort = TagSort.MOST_USED,
    val empty: TagsEmpty? = null,
    /** The keys of the tags pinned to the drawer or the rail. */
    val pinned: Set<String> = emptySet(),
)

/**
 * The Tags screen: every tag on any note, archived and trashed ones included, since this is where tags get cleaned
 * up. The search and whether it is open survive the app being restored; the sort is a setting, kept
 * across launches. Renaming and deleting change every note that has the tag; they answer false if nothing could be
 * written.
 */
class TagsViewModel(
    private val savedState: SavedStateHandle,
    private val repository: NoteRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {
    private val search = MutableStateFlow(savedState[KEY_SEARCH] ?: "")
    private val searchOpen = MutableStateFlow(savedState[KEY_SEARCH_OPEN] ?: false)

    private val everyTag: Flow<List<TagSummary>> =
        combine(repository.observeActive(), repository.observeArchived(), repository.observeTrashed()) {
            active,
            archived,
            trashed,
            ->
            TagSummary.of(active, archived, trashed)
        }

    private val sort: Flow<TagSort> = settingsStore.settings.map { it.tagSort }.distinctUntilChanged()
    private val openBranches = settingsStore.settings.map { it.openTagBranches }.distinctUntilChanged()
    private val pins = settingsStore.settings.map { it.pinnedTags }.distinctUntilChanged()

    /** Which branches are open and which tags are pinned, both by hash. */
    private val marks = combine(openBranches, pins, ::Pair)

    val state: StateFlow<TagsUiState> =
        combine(everyTag, search, searchOpen, sort, marks) { all, search, searchOpen, sort, (open, pinned) ->
            val shown = all.rows(search, sort) { tagBranch(it) in open }
            TagsUiState(
                tags = shown,
                isLoaded = true,
                allTags = all.map { it.name },
                search = search,
                isSearchOpen = searchOpen,
                sort = sort,
                empty = emptyReason(isLoaded = true, all.size, shown.size, search),
                pinned = all.filter { tagBranch(it.name) in pinned }.mapTo(HashSet()) { Tags.key(it.name) },
            )
        }.distinctUntilChanged()
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                TagsUiState(search = search.value, isSearchOpen = searchOpen.value),
            )

    /** The tag picked on the desktop's Tags page, kept like the search; its notes in the list, newest first. */
    private val selected = MutableStateFlow(savedState.get<String>(KEY_SELECTED))

    val selection: StateFlow<TagSelection?> =
        combine(selected, repository.observeActive(), everyTag) { tag, notes, all ->
            tag?.let {
                TagSelection(
                    tag = it,
                    notes = notes.filter { note -> Tags.matches(note.tags, Tags.key(it)) },
                    summary = all.firstOrNull { summary -> Tags.key(summary.name) == Tags.key(it) },
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun onSelect(tag: String?) {
        savedState[KEY_SELECTED] = tag
        selected.value = tag
    }

    fun onToggle(
        tag: String,
        open: Boolean,
    ) {
        viewModelScope.launch { settingsStore.setTagBranchOpen(tag, open) }
    }

    fun onPin(
        tag: String,
        pinned: Boolean,
    ) {
        viewModelScope.launch { settingsStore.setTagPinned(tag, pinned) }
    }

    fun onSearchOpen() {
        savedState[KEY_SEARCH_OPEN] = true
        searchOpen.value = true
    }

    fun onSearchChange(text: String) {
        savedState[KEY_SEARCH] = text
        search.value = text
    }

    /** Closing the search forgets what was typed. */
    fun onSearchClose() {
        savedState[KEY_SEARCH_OPEN] = false
        savedState[KEY_SEARCH] = ""
        searchOpen.value = false
        search.value = ""
    }

    fun onSortSelected(sort: TagSort) {
        viewModelScope.launch { settingsStore.setTagSort(sort) }
    }

    suspend fun rename(
        from: String,
        to: String,
    ): Boolean =
        written {
            val target = Tags.clean(to)
            val open = openBranches.first()
            val moved = everyTag.first().map { it.name }.filter { tagBranch(it) in open && TagPath.isUnder(it, from) }
            val pinned = pinnedUnder(from)
            repository.renameTag(from, target)
            // Pins go with their tags.
            for (tag in pinned) settingsStore.setTagPinned(tag, false)
            for (tag in pinned) settingsStore.setTagPinned(TagPath.rename(tag, from, target), true)
            // The tag is in sight under its new name, with the branches that were open still open.
            for (tag in TagPath.ancestors(target) + moved.map { TagPath.rename(it, from, target) }) {
                settingsStore.setTagBranchOpen(tag, true)
            }
        }

    suspend fun delete(
        tag: String,
        keepUnder: Boolean = false,
    ): Boolean =
        written {
            val pinned = pinnedUnder(tag)
            repository.deleteTag(tag, keepUnder)
            for (name in pinned) settingsStore.setTagPinned(name, false)
            if (keepUnder) {
                for (name in pinned) TagPath.withoutLevel(name, tag)?.let { settingsStore.setTagPinned(it, true) }
            }
        }

    /** The pinned tags that are [tag] or under it. */
    private suspend fun pinnedUnder(tag: String): List<String> {
        val pinned = pins.first()
        return everyTag.first().map { it.name }.filter { tagBranch(it) in pinned && TagPath.isUnder(it, tag) }
    }

    /** The repository throws when the device's storage or its key fails; nothing is written then. */
    private suspend fun written(block: suspend () -> Unit): Boolean =
        try {
            block()
            true
        } catch (_: IOException) {
            false
        } catch (_: GeneralSecurityException) {
            false
        }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val KEY_SEARCH = "search"
        const val KEY_SEARCH_OPEN = "searchOpen"
        const val KEY_SELECTED = "selectedTag"
    }
}

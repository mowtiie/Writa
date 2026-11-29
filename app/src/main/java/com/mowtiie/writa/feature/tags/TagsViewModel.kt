package com.mowtiie.writa.feature.tags

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.Tags
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import java.security.GeneralSecurityException
import javax.inject.Inject

/** A tag on the Tags screen, with how many notes have it in the list, in the archive and in the trash. */
data class TagSummary(
    val name: String,
    val inNotes: Int,
    val archived: Int,
    val trashed: Int,
) {
    val total: Int get() = inNotes + archived + trashed

    companion object {
        /**
         * Every tag on any of the notes, most used first and then by name. A tag spelled differently on different
         * notes is one tag, named as in the list first, then the archive, then the trash.
         */
        fun of(
            active: List<Note>,
            archived: List<Note>,
            trashed: List<Note>,
        ): List<TagSummary> {
            val counts = listOf(active, archived, trashed).map { notes -> Tags.usage(notes.map { it.tags }) }
            val names = LinkedHashMap<String, String>()
            for (usage in counts) for (name in usage.keys) names.putIfAbsent(Tags.key(name), name)

            fun countIn(
                usage: Map<String, Int>,
                key: String,
            ) = usage.entries.firstOrNull { Tags.key(it.key) == key }?.value ?: 0
            return names
                .map { (key, name) ->
                    TagSummary(name, countIn(counts[0], key), countIn(counts[1], key), countIn(counts[2], key))
                }.sortedWith(
                    compareByDescending<TagSummary> { it.total }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name },
                )
        }
    }
}

data class TagsUiState(
    /** The tags shown: searched, filtered and sorted. */
    val tags: List<TagSummary> = emptyList(),
    /** False until the notes have been read once, so an empty list is not mistaken for no tags. */
    val isLoaded: Boolean = false,
    /** Every tag, for the rename dialog's merge check: a name can clash with a tag that is filtered out. */
    val allTags: List<String> = emptyList(),
    val search: String = "",
    val isSearchOpen: Boolean = false,
    val filter: TagFilter? = null,
    val sort: TagSort = TagSort.MOST_USED,
    val empty: TagsEmpty? = null,
)

/**
 * The Tags screen: every tag on any note, archived and trashed ones included, since this is where tags get cleaned
 * up. Search, filter and whether the search is open survive the app being restored; the sort is a setting, kept
 * across launches. Renaming and deleting change every note that has the tag; they answer false if nothing could be
 * written.
 */
@HiltViewModel
class TagsViewModel
    @Inject
    constructor(
        private val savedState: SavedStateHandle,
        private val repository: NoteRepository,
        private val settingsStore: SettingsStore,
    ) : ViewModel() {
        private val search = MutableStateFlow(savedState[KEY_SEARCH] ?: "")
        private val searchOpen = MutableStateFlow(savedState[KEY_SEARCH_OPEN] ?: false)
        private val filter =
            MutableStateFlow(
                savedState.get<String>(KEY_FILTER)?.let { name ->
                    TagFilter.entries.find { it.name == name }
                },
            )

        private val everyTag: Flow<List<TagSummary>> =
            combine(repository.observeActive(), repository.observeArchived(), repository.observeTrashed()) {
                active,
                archived,
                trashed,
                ->
                TagSummary.of(active, archived, trashed)
            }

        private val sort: Flow<TagSort> = settingsStore.settings.map { it.tagSort }.distinctUntilChanged()

        val state: StateFlow<TagsUiState> =
            combine(everyTag, search, searchOpen, filter, sort) { all, search, searchOpen, filter, sort ->
                val shown = all.shown(search, filter, sort)
                TagsUiState(
                    tags = shown,
                    isLoaded = true,
                    allTags = all.map { it.name },
                    search = search,
                    isSearchOpen = searchOpen,
                    filter = filter,
                    sort = sort,
                    empty = emptyReason(isLoaded = true, all.size, shown.size, search, filter),
                )
            }.distinctUntilChanged()
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    TagsUiState(search = search.value, isSearchOpen = searchOpen.value, filter = filter.value),
                )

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

        /** Picks [chosen], or clears the filter when it is the one already on. */
        fun onFilterToggle(chosen: TagFilter) {
            val next = if (filter.value == chosen) null else chosen
            savedState[KEY_FILTER] = next?.name
            filter.value = next
        }

        fun onSortSelected(sort: TagSort) {
            viewModelScope.launch { settingsStore.setTagSort(sort) }
        }

        suspend fun rename(
            from: String,
            to: String,
        ): Boolean = written { repository.renameTag(from, to) }

        suspend fun delete(tag: String): Boolean = written { repository.deleteTag(tag) }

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
            const val KEY_FILTER = "filter"
        }
    }

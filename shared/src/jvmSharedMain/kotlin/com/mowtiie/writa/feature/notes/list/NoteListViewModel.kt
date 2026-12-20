package com.mowtiie.writa.feature.notes.list

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.feature.notebooks.NewNotebook
import com.mowtiie.writa.feature.notebooks.Notebook
import com.mowtiie.writa.feature.notebooks.NotebookRepository
import com.mowtiie.writa.feature.notebooks.NotebookTree
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.NoteListQuery
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.RefreshFailure
import com.mowtiie.writa.feature.notes.RefreshState
import com.mowtiie.writa.feature.notes.SearchableNotes
import com.mowtiie.writa.feature.notes.Sort
import com.mowtiie.writa.feature.notes.SyncState
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.feature.notes.ui.TagChoice
import com.mowtiie.writa.feature.notes.ui.TagFilter
import com.mowtiie.writa.feature.notes.ui.TagFilterState
import com.mowtiie.writa.feature.notes.ui.rangeSelection
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.security.GeneralSecurityException

/** What the list state takes from the tags and notebooks, which change apart from the notes. */
private data class Shown(
    val knownTags: List<String>,
    val notebook: NotebookView?,
    val notebooks: List<Notebook>,
)

/** A notebook inside the one shown, listed above its notes. */
data class FolderRow(
    val id: String,
    val name: String,
    /** The notes directly in it. */
    val noteCount: Int,
    /** The notebooks directly in it. */
    val folderCount: Int,
)

/** The notebook a list shows: its name, whether it sits inside another, and the notebooks inside it. */
data class NotebookView(
    val id: String,
    val name: String,
    val parentId: String?,
    val folders: List<FolderRow>,
    /** The notebooks above it, from the top level down: the breadcrumb of its view. */
    val ancestors: List<NotebookCrumb> = emptyList(),
    /** The top-level notebook it is in, itself at the top: the one whose colour it has. */
    val topLevelId: String = id,
    /** Pinned to the top of the navigation on this device. */
    val pinned: Boolean = false,
)

/** A notebook above the one in view, for its breadcrumb. */
data class NotebookCrumb(
    val id: String,
    val name: String,
)

/** Notes that were swiped away or trashed from the selection, waiting out the undo period before the trash. */
data class PendingDelete(
    val noteIds: Set<Long>,
)

sealed interface NoteListMessage {
    data object ActionFailed : NoteListMessage

    /** Notes from this device were uploaded to the account the user just signed in to. */
    data class AddedToAccount(
        val count: Int,
    ) : NoteListMessage
}

data class NoteListUiState(
    val items: List<NoteListItem> = emptyList(),
    /** False until the notes have been read once, so an empty list is not mistaken for no notes. */
    val isLoaded: Boolean = false,
    val search: String = "",
    val isSearchOpen: Boolean = false,
    /** The tag this list shows the notes of, or null for every note. */
    val tag: String? = null,
    val sort: Sort = Sort.NEWEST,
    val isRefreshing: Boolean = false,
    val banner: NotesBanner? = null,
    val emptyReason: EmptyReason? = null,
    val pendingChanges: Int = 0,
    /** The database lacks part of `schema.sql`; the notes are replaced by the update screen until it is fixed. */
    val schemaOutdated: Boolean = false,
    val pendingDelete: PendingDelete? = null,
    val message: NoteListMessage? = null,
    /** Someone is signed in, so there is something to refresh. */
    val isSyncing: Boolean = false,
    /** Every tag in use, for "Tags…". */
    val knownTags: List<String> = emptyList(),
    /** Every notebook, for the cards' paths and the "Move to notebook" picker. */
    val notebooks: List<Notebook> = emptyList(),
    /** The notebook this list shows, with the notebooks inside it; null in Notes and in a tag view. */
    val notebook: NotebookView? = null,
    /** The tag filter row (none in a tag view, already about one tag). */
    val tagFilter: TagFilterState = TagFilterState(),
    /** The keys ([NoteListItem.key]) of the selected notes, all of them listed. Empty when not selecting. */
    val selected: Set<Long> = emptySet(),
) {
    val isSelecting: Boolean get() = selected.isNotEmpty()

    /** The selected notes, in the order they are listed. */
    val selectedNotes: List<Note> get() = items.filter { it.key in selected }.map { it.note }
}

/**
 * The notes list: what is shown follows the local database, so every change made here or by a refresh or upload
 * appears by itself. Search, tag filter and sort are applied on the device. The tag comes from the screen's route
 * ([com.mowtiie.writa.navigation.TagRoute]); without one, every note is shown.
 *
 * A long press selects notes; actions in the top bar then apply to all of them. The selection is kept by the notes'
 * stable keys, survives the process being killed, and only ever includes notes that are listed.
 *
 * Swiping a note away (or trashing the selection) hides it and starts an undo period. The move to the trash is committed when the period ends,
 * when another note is swiped, or when the screen stops, and Undo within the period cancels it.
 */
class NoteListViewModel(
    private val savedState: SavedStateHandle,
    private val repository: NoteRepository,
    private val settingsStore: SettingsStore,
    private val applicationScope: CoroutineScope,
    private val defaultDispatcher: CoroutineDispatcher,
    private val notebooks: NotebookRepository? = null,
) : ViewModel() {
    private val search = MutableStateFlow(savedState[KEY_SEARCH] ?: "")
    private val searchOpen = MutableStateFlow(savedState[KEY_SEARCH_OPEN] ?: false)
    private val tag: String? = savedState.get<String>(KEY_TAG)
    private val tagKey: String? = tag?.let(Tags::key)
    private val notebookId: String? = savedState.get<String>(KEY_NOTEBOOK)
    private val pendingDelete = MutableStateFlow<PendingDelete?>(null)
    private val committing = MutableStateFlow<Set<Long>>(emptySet())
    private val message = MutableStateFlow<NoteListMessage?>(null)
    private val selection = MutableStateFlow(savedState.get<LongArray>(KEY_SELECTED)?.toSet() ?: emptySet())
    private var undoTimer: Job? = null

    private val sort: Flow<Sort> = settingsStore.settings.map { it.sort }.distinctUntilChanged()
    private val filter = TagFilter(savedState)
    val tagFilterActions = filter.actions

    /** The notes the user can see: a note being swiped away, or on its way to the trash, is left out. */
    private val visible: Flow<Visible> =
        combine(repository.observeActive(), repository.observeStableKeys(), pendingDelete, committing) {
            notes,
            keys,
            pending,
            committing,
            ->
            val hidden = committing + pending?.noteIds.orEmpty()
            // A notebook's view lists only the notes directly in it.
            val inView = if (notebookId == null) notes else notes.filter { it.notebookId == notebookId }
            Visible(inView.filterNot { it.id in hidden }.map { NoteListItem(keys[it.id] ?: it.id, it) }, pending)
        }

    /** The search text of every note is lowercased once per change of the notes, not once per keystroke. */
    private val indexed: Flow<Indexed> = visible.map(::index).flowOn(defaultDispatcher)

    private fun index(visible: Visible) =
        Indexed(visible.items, SearchableNotes(visible.items.map { it.note }), visible.pendingDelete)

    private val listing: Flow<Listing> =
        combine(indexed, search, sort, filter.choice) { indexed, search, sort, choice ->
            // A tag view is about one tag already: no filter row there.
            val tags = if (tagKey == null) choice else TagChoice(emptySet(), true)
            indexed.shape(search, tagKey, sort, tags, if (tagKey == null) filter.state(indexed.notes, tags) else null)
        }.flowOn(defaultDispatcher)

    private val chrome: Flow<Chrome> =
        combine(search, searchOpen, sort, message, ::Chrome)

    /** Stays true while the schema is checked again, so the update screen does not flicker away and back. */
    private val schemaOutdated: Flow<Boolean> =
        repository.refreshState
            .scan(false) { outdated, refresh ->
                when (refresh) {
                    is RefreshState.Failed -> refresh.reason == RefreshFailure.SchemaOutdated
                    RefreshState.Idle -> false
                    RefreshState.Loading -> outdated
                }
            }.distinctUntilChanged()

    private val sync: Flow<Sync> =
        combine(
            repository.refreshState,
            repository.observePendingCount(),
            schemaOutdated,
            repository.isSyncing,
            ::Sync,
        )

    /** The notebook in view, and the notebooks inside it; null when this list is not a notebook's. */
    private val notebookView: Flow<NotebookView?> =
        if (notebookId == null || notebooks == null) {
            flowOf(null)
        } else {
            combine(
                notebooks.observeNotebooks(),
                notebooks.observeNoteCounts(),
                settingsStore.settings.map { it.pinnedNotebooks },
            ) { all, counts, pins ->
                val here = all.firstOrNull { it.id == notebookId } ?: return@combine null
                val inside = NotebookTree.childrenOf(all, notebookId)
                val path = NotebookTree.path(all, notebookId)
                NotebookView(
                    id = here.id,
                    topLevelId = path.firstOrNull()?.id ?: here.id,
                    name = here.name,
                    parentId = here.parentId?.takeIf { parent -> all.any { it.id == parent } },
                    pinned = notebookId in pins,
                    ancestors = path.dropLast(1).map { NotebookCrumb(it.id, it.name) },
                    folders =
                        inside.map { child ->
                            FolderRow(
                                child.id,
                                child.name,
                                counts[child.id] ?: 0,
                                NotebookTree.childrenOf(all, child.id).size,
                            )
                        },
                )
            }.distinctUntilChanged()
        }

    private val notebookList: Flow<List<Notebook>> = notebooks?.observeNotebooks() ?: flowOf(emptyList())

    private val shown: Flow<Shown> = combine(repository.observeKnownTags(), notebookView, notebookList, ::Shown)

    val state: StateFlow<NoteListUiState> =
        combine(listing, chrome, sync, selection, shown) {
            listing,
            chrome,
            sync,
            selection,
            (knownTags, notebook, allNotebooks),
            ->
            val refresh = sync.refresh
            val pendingChanges = sync.pendingChanges
            NoteListUiState(
                items = listing.items,
                isLoaded = true,
                search = chrome.search,
                isSearchOpen = chrome.searchOpen,
                tag = tag,
                sort = listing.sort,
                isRefreshing = refresh is RefreshState.Loading,
                banner = NotesBanner.of(refresh, pendingChanges),
                emptyReason =
                    EmptyReason.of(
                        isLoaded = true,
                        totalNotes = listing.total,
                        shown = listing.items.size,
                        search = listing.search,
                        loadFailed = refresh is RefreshState.Failed,
                        tag = tag,
                        filtering = listing.tagFilter?.isActive == true,
                    ),
                pendingChanges = pendingChanges,
                schemaOutdated = sync.schemaOutdated,
                pendingDelete = listing.pendingDelete,
                message = chrome.message,
                isSyncing = sync.isSyncing,
                selected = listing.items.mapNotNullTo(LinkedHashSet()) { it.key.takeIf(selection::contains) },
                tagFilter = listing.tagFilter ?: TagFilterState(),
                knownTags = knownTags,
                notebook = notebook,
                notebooks = allNotebooks,
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            NoteListUiState(search = search.value, isSearchOpen = searchOpen.value, tag = tag),
        )

    init {
        // Refresh on opening, and again whenever someone signs in: the notes made on this device upload, and the
        // account's notes come down. Without an account a refresh does nothing.
        viewModelScope.launch {
            repository.isSyncing.distinctUntilChanged().collect { syncing -> if (syncing) repository.refresh() }
        }
        viewModelScope.launch {
            repository.addedToAccount.filterNotNull().collect { count ->
                message.value = NoteListMessage.AddedToAccount(count)
                repository.onAddedToAccountShown()
            }
        }
        viewModelScope.launch {
            repository.observeActive().collect { notes ->
                forgetCommittedNotesThatAreGone(notes.mapTo(HashSet()) { it.id })
            }
        }
    }

    // ---------------------------- refreshing ----------------------------

    fun refresh() {
        viewModelScope.launch { repository.refresh() }
    }

    // ---------------------------- search and sort ----------------------------

    fun onSearchOpen() {
        savedState[KEY_SEARCH_OPEN] = true
        searchOpen.value = true
    }

    fun onSearchChange(text: String) {
        if (text != search.value) setSelection(emptySet())
        savedState[KEY_SEARCH] = text
        search.value = text
    }

    /** Closing the search forgets what was typed. */
    fun onSearchClose() {
        savedState[KEY_SEARCH_OPEN] = false
        savedState[KEY_SEARCH] = ""
        setSelection(emptySet())
        searchOpen.value = false
        search.value = ""
    }

    /** Shows only the notes with [tag] (the desktop's Tags page sends here); any search is closed. */
    fun showOnlyTag(tag: String) {
        onSearchClose()
        filter.only(Tags.key(tag))
    }

    /** "Tags…": puts [tag] on the notes [ids], or takes it off them ([add] false). */
    fun setTag(
        ids: Collection<Long>,
        tag: String,
        add: Boolean,
    ) {
        viewModelScope.launch { repository.setTag(ids, tag, add) }
    }

    /** Files the notes [ids] in a notebook, or in none (null). */
    fun moveToNotebook(
        ids: Collection<Long>,
        notebookId: String?,
    ) {
        viewModelScope.launch {
            try {
                repository.moveToNotebook(ids, notebookId)
            } catch (_: IOException) {
                message.value = NoteListMessage.ActionFailed
            } catch (_: GeneralSecurityException) {
                message.value = NoteListMessage.ActionFailed
            }
        }
    }

    /** Makes a notebook at the top level, for the picker's "New notebook…". */
    suspend fun createNotebook(name: String): NewNotebook =
        try {
            notebooks?.create(name, null) ?: NewNotebook.Invalid
        } catch (_: IOException) {
            NewNotebook.Invalid
        } catch (_: GeneralSecurityException) {
            NewNotebook.Invalid
        }

    fun onSortSelected(sort: Sort) {
        viewModelScope.launch { settingsStore.setSort(sort) }
    }

    // ---------------------------- swiping a note away ----------------------------

    fun onSwipeDelete(noteId: Long) = startPendingDelete(setOf(noteId))

    private fun startPendingDelete(noteIds: Set<Long>) {
        commitPendingDelete()
        pendingDelete.value = PendingDelete(noteIds)
        undoTimer =
            viewModelScope.launch {
                delay(UNDO_DURATION_MS)
                commitPendingDelete()
            }
    }

    fun onUndo() {
        undoTimer?.cancel()
        undoTimer = null
        pendingDelete.value = null
    }

    /** The screen is no longer in front: a note waiting out its undo period goes to the trash now. */
    fun onScreenStopped() = commitPendingDelete()

    private fun commitPendingDelete() {
        val pending = pendingDelete.value ?: return
        undoTimer?.cancel()
        undoTimer = null
        committing.update { it + pending.noteIds }
        pendingDelete.value = null
        viewModelScope.launch {
            try {
                repository.moveToTrash(pending.noteIds)
            } catch (e: IOException) {
                showAgain(pending.noteIds)
            } catch (e: GeneralSecurityException) {
                showAgain(pending.noteIds)
            }
        }
    }

    /**
     * A note that was sent to the trash stays hidden until the database list has caught up. Un-hiding it when the
     * write returns would show it again for a moment, because the list is updated a little later.
     */
    private fun forgetCommittedNotesThatAreGone(listed: Set<Long>) {
        committing.update { ids -> ids.filterTo(HashSet()) { it in listed } }
    }

    /** Only a failed move brings the notes back; moved ones stay hidden until the list stops containing them. */
    private fun showAgain(noteIds: Set<Long>) {
        committing.update { it - noteIds }
        message.value = NoteListMessage.ActionFailed
    }

    override fun onCleared() {
        // The screen is gone for good (for example the session ended); finish what the user asked for.
        pendingDelete.value?.let { pending ->
            applicationScope.launch {
                try {
                    repository.moveToTrash(pending.noteIds)
                } catch (_: IOException) {
                    // Signed out or unwritable: the note simply stays where it was.
                } catch (_: GeneralSecurityException) {
                    // Same.
                }
            }
        }
    }

    // ---------------------------- actions on a note ----------------------------

    fun setPinned(
        noteId: Long,
        pinned: Boolean,
    ) = act { repository.setPinned(noteId, pinned) }

    fun archive(noteId: Long) = act { repository.setArchived(noteId, true) }

    fun retryFailed(noteId: Long) = act { repository.retryFailed(noteId) }

    fun discardFailed(noteId: Long) = act { repository.discardFailed(noteId) }

    // ---------------------------- the selection ----------------------------

    /** Selects the note with [key] (a [NoteListItem.key]), or unselects it if it is selected. */
    fun onToggleSelected(key: Long) {
        val current = currentSelection()
        setSelection(if (key in current) current - key else current + key)
        selectionAnchor = key
    }

    /** Selects every note from the last one selected or unselected to the one with [key] (Shift+click). */
    fun onSelectRange(key: Long) {
        val order = state.value.items.map { it.key }
        setSelection(rangeSelection(order, currentSelection(), selectionAnchor, key))
        selectionAnchor = key
    }

    /** Where Shift+click ranges from: the note clicked last. */
    private var selectionAnchor: Long? = null

    fun onSelectAll() = setSelection(state.value.items.mapTo(LinkedHashSet()) { it.key })

    fun onClearSelection() = setSelection(emptySet())

    /** Pins every selected note, or unpins them all when every one is pinned already. */
    fun pinSelected() {
        val notes = takeSelected()
        if (notes.isEmpty()) return
        val pin = !notes.all { it.pinned }
        act { repository.setPinned(notes.map { it.id }, pin) }
    }

    fun archiveSelected() {
        val ids = takeSelected().map { it.id }
        if (ids.isNotEmpty()) act { repository.setArchived(ids, true) }
    }

    /** Hides the selected notes at once and moves them to the trash when the undo period ends, as a swipe does. */
    fun trashSelected() {
        val ids = takeSelected().mapTo(LinkedHashSet()) { it.id }
        if (ids.isNotEmpty()) startPendingDelete(ids)
    }

    fun retrySelected() {
        val ids = takeSelected().filter { it.syncState == SyncState.Failed }.map { it.id }
        if (ids.isNotEmpty()) act { ids.forEach { repository.retryFailed(it) } }
    }

    fun discardSelected() {
        val ids = takeSelected().filter { it.syncState == SyncState.Failed }.map { it.id }
        if (ids.isNotEmpty()) act { ids.forEach { repository.discardFailed(it) } }
    }

    /** The selected notes; running an action on them ends the selection. */
    private fun takeSelected(): List<Note> {
        val keys = currentSelection()
        onClearSelection()
        return state.value.items
            .filter { it.key in keys }
            .map { it.note }
    }

    /**
     * The selection as just changed, limited to the listed notes. [state] may not have caught up with a change
     * made a moment ago, so two quick taps are both counted.
     */
    private fun currentSelection(): Set<Long> {
        val listed = state.value.items.mapTo(HashSet()) { it.key }
        return selection.value.filterTo(LinkedHashSet()) { it in listed }
    }

    private fun setSelection(keys: Set<Long>) {
        savedState[KEY_SELECTED] = keys.toLongArray()
        selection.value = keys
    }

    fun onMessageShown() {
        message.value = null
    }

    private fun act(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (_: IOException) {
                message.value = NoteListMessage.ActionFailed
            } catch (_: GeneralSecurityException) {
                message.value = NoteListMessage.ActionFailed
            }
        }
    }

    // ---------------------------- shaping the list ----------------------------

    /** The notes the user can see, and the swipe that is waiting out its undo period, which hid one of them. */
    private class Sync(
        val refresh: RefreshState,
        val pendingChanges: Int,
        val schemaOutdated: Boolean,
        val isSyncing: Boolean,
    )

    private class Visible(
        val items: List<NoteListItem>,
        val pendingDelete: PendingDelete?,
    )

    private class Chrome(
        val search: String,
        val searchOpen: Boolean,
        val sort: Sort,
        val message: NoteListMessage?,
    )

    /** The list together with the search and sort it was made for, so the screen never mixes old and new. */
    private class Listing(
        val items: List<NoteListItem>,
        val total: Int,
        val search: String,
        val sort: Sort,
        val pendingDelete: PendingDelete?,
        val tagFilter: TagFilterState?,
    )

    private class Indexed(
        val items: List<NoteListItem>,
        val searchable: SearchableNotes,
        val pendingDelete: PendingDelete?,
    ) {
        val notes: List<Note> get() = items.map { it.note }

        fun shape(
            search: String,
            tagKey: String?,
            sort: Sort,
            choice: TagChoice,
            tagFilter: TagFilterState?,
        ): Listing {
            val byId = items.associateBy { it.note.id }
            val query = NoteListQuery(search, tagKey, sort, choice.selected, choice.matchAll)
            val shown = searchable.apply(query).map { byId.getValue(it.id) }
            return Listing(shown, items.size, search, sort, pendingDelete, tagFilter)
        }
    }

    companion object {
        const val UNDO_DURATION_MS = 6_000L
        private const val STOP_TIMEOUT_MS = 5_000L
        private const val KEY_SEARCH = "search"
        private const val KEY_SEARCH_OPEN = "searchOpen"
        private const val KEY_SELECTED = "selected"

        /** The tag view's tag: the name [com.mowtiie.writa.navigation.TagRoute] gives it in the saved state. */
        const val KEY_TAG = "tag"
        const val KEY_NOTEBOOK = "notebook"
    }
}

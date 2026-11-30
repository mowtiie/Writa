package com.mowtiie.writa.feature.archive

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.attempt
import com.mowtiie.writa.feature.notes.ui.NoteSearch
import com.mowtiie.writa.feature.notes.ui.NoteSearchState
import com.mowtiie.writa.feature.notes.ui.TagFilterState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ArchiveUiState(
    /** The archived notes shown: searched and sorted. */
    val notes: List<Note> = emptyList(),
    /** False until the notes have been read once, so an empty list is not mistaken for no archived notes. */
    val isLoaded: Boolean = false,
    val actionFailed: Boolean = false,
    val search: NoteSearchState = NoteSearchState(),
    val tagFilter: TagFilterState = TagFilterState(),
    /** Every tag in use, for "Tags…". */
    val knownTags: List<String> = emptyList(),
    /** How many notes are archived, whatever the search: none, or none that match. */
    val total: Int = 0,
)

/**
 * The archived notes, which follow the local database, searched and sorted as the notes list is ([NoteSearch]).
 * Notes can be unarchived or moved to the trash from here.
 */
class ArchiveViewModel(
    private val repository: NoteRepository,
    settingsStore: SettingsStore,
    savedState: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val actionFailed = MutableStateFlow(false)
    private val search = NoteSearch(savedState, settingsStore, viewModelScope)
    val searchActions = search.actions
    val tagFilterActions = search.tagActions

    val state: StateFlow<ArchiveUiState> =
        combine(search.apply(repository.observeArchived()), actionFailed, repository.observeKnownTags()) {
            searched,
            failed,
            known,
            ->
            ArchiveUiState(
                searched.notes,
                isLoaded = true,
                actionFailed = failed,
                search = searched.search,
                tagFilter = searched.tagFilter,
                knownTags = known,
                total = searched.total,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ArchiveUiState())

    fun onUnarchive(ids: List<Long>) = change { repository.setArchived(ids, false) > 0 }

    fun onMoveToTrash(ids: List<Long>) = change { repository.moveToTrash(ids) > 0 }

    /** "Tags…": puts [tag] on the notes [ids], or takes it off them ([add] false). */
    fun onSetTag(
        ids: Collection<Long>,
        tag: String,
        add: Boolean,
    ) = change {
        repository.setTag(ids, tag, add)
        true
    }

    fun onMessageShown() = actionFailed.update { false }

    private fun change(block: suspend () -> Boolean) {
        viewModelScope.launch { if (!attempt(block)) actionFailed.value = true }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

package com.mowtiie.writa.feature.trash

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

data class TrashUiState(
    /** The notes in the trash shown: searched and sorted. */
    val notes: List<Note> = emptyList(),
    /** False until the notes have been read once, so an empty list is not mistaken for an empty trash. */
    val isLoaded: Boolean = false,
    val actionFailed: Boolean = false,
    val search: NoteSearchState = NoteSearchState(),
    val tagFilter: TagFilterState = TagFilterState(),
    /** How many notes are in the trash, whatever the search: none, or none that match. */
    val total: Int = 0,
)

/**
 * The notes in the trash, searched and sorted as the notes list is ([NoteSearch]): newest means most recently
 * trashed. Nothing is removed automatically: a note leaves the trash when the user restores it or deletes it for good,
 * a few at a time or all at once.
 */
class TrashViewModel(
    private val repository: NoteRepository,
    settingsStore: SettingsStore,
    savedState: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val actionFailed = MutableStateFlow(false)
    private val search = NoteSearch(savedState, settingsStore, viewModelScope)
    val searchActions = search.actions
    val tagFilterActions = search.tagActions

    val state: StateFlow<TrashUiState> =
        combine(
            search.apply(repository.observeTrashed().map { notes -> notes.sortedByDescending { it.deletedAt } }),
            actionFailed,
        ) { searched, failed ->
            TrashUiState(
                searched.notes,
                isLoaded = true,
                actionFailed = failed,
                searched.search,
                searched.tagFilter,
                searched.total,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TrashUiState())

    fun onRestore(ids: List<Long>) = change { repository.restore(ids) > 0 }

    fun onDeleteForever(ids: List<Long>) = change { repository.deletePermanently(ids) == ids.distinct().size }

    fun onEmptyTrash() = change { repository.emptyTrash() }

    fun onMessageShown() = actionFailed.update { false }

    private fun change(block: suspend () -> Boolean) {
        viewModelScope.launch { if (!attempt(block)) actionFailed.value = true }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

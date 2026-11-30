package com.mowtiie.writa.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.feature.notes.NoteRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** What the drawer shows beyond its fixed places. */
data class DrawerData(
    /** The notes in the list: not archived or trashed. */
    val noteCount: Int = 0,
    /** The desktop's rail counts these too; the phone's drawer shows only [noteCount]. */
    val archivedCount: Int = 0,
    val trashedCount: Int = 0,
    val tagCount: Int = 0,
)

/** What the drawer shows beyond its fixed places: how many notes are in the list (not archived or trashed). */
class DrawerViewModel(
    repository: NoteRepository,
) : ViewModel() {
    val data: StateFlow<DrawerData> =
        repository
            .observeActive()
            .combine(repository.observeArchived()) { active, archived -> DrawerData(active.size, archived.size) }
            .combine(repository.observeTrashed()) { data, trashed -> data.copy(trashedCount = trashed.size) }
            .combine(repository.observeKnownTags()) { data, tags -> data.copy(tagCount = tags.size) }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DrawerData())

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

/** What the drawer shows, from a [DrawerViewModel] kept for as long as the activity. */
@Composable
fun collectDrawerData(
    viewModel: DrawerViewModel = appViewModel { app -> DrawerViewModel(app.noteRepository) },
): DrawerData {
    val data by viewModel.data.collectAsStateWithLifecycle()
    return data
}

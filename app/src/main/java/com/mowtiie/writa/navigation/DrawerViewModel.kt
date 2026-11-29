package com.mowtiie.writa.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.Tags
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * What the drawer lists beyond its fixed places: the tags on the notes in the list (not archived or trashed), most
 * used first. A tag leaves the drawer with its last such note.
 */
@HiltViewModel
class DrawerViewModel
    @Inject
    constructor(
        repository: NoteRepository,
    ) : ViewModel() {
        val tags: StateFlow<List<String>> =
            repository
                .observeActive()
                .map { notes -> Tags.usage(notes.map { it.tags }).keys.toList() }
                .distinctUntilChanged()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }

/** The drawer's tags, from a [DrawerViewModel] kept for as long as the activity. */
@Composable
fun drawerTags(viewModel: DrawerViewModel = hiltViewModel()): List<String> {
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    return tags
}

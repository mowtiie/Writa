package com.mowtiie.writa.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.core.datastore.tagBranch
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.Tags
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The tags pinned to the drawer or the rail, by name, and how to take one off. */
class PinnedTags(
    val tags: List<String> = emptyList(),
    val onUnpin: (String) -> Unit = {},
)

/**
 * The pinned tags that a note in Notes or the Archive still has; one that none has stays pinned out of sight and
 * comes back with its tag. The settings remember them by hash, so their names are read from the notes.
 */
class PinnedTagsViewModel(
    repository: NoteRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {
    val tags: StateFlow<List<String>> =
        combine(
            repository.observeKnownTags(),
            settingsStore.settings.map { it.pinnedTags }.distinctUntilChanged(),
        ) { known, pinned ->
            Tags
                .withAncestors(known)
                .filter { tagBranch(it) in pinned }
                .sortedWith(String.CASE_INSENSITIVE_ORDER)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun unpin(tag: String) {
        viewModelScope.launch { settingsStore.setTagPinned(tag, false) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

@Composable
fun rememberPinnedTags(
    viewModel: PinnedTagsViewModel =
        appViewModel { app -> PinnedTagsViewModel(app.noteRepository, app.settingsStore) },
): PinnedTags {
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    return PinnedTags(tags, viewModel::unpin)
}

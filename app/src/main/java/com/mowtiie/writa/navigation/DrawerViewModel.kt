package com.mowtiie.writa.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import java.io.IOException
import java.security.GeneralSecurityException
import javax.inject.Inject

/** A tag in the drawer, with how many notes in the list have it. */
data class DrawerTag(
    val name: String,
    val count: Int,
)

/** What the drawer shows beyond its fixed places. */
data class DrawerData(
    /** The notes in the list: not archived or trashed. */
    val noteCount: Int = 0,
    val tags: List<DrawerTag> = emptyList(),
)

/** Renaming and deleting a tag across every note. Each answers false if the change could not be written. */
class TagChanges(
    val rename: suspend (from: String, to: String) -> Boolean = { _, _ -> true },
    val delete: suspend (tag: String) -> Boolean = { true },
)

/**
 * What the drawer shows beyond its fixed places, counting only the notes in the list (not archived or trashed): how
 * many there are, and their tags, most used first, each with its count. A tag leaves the drawer with its last such
 * note. It also renames and deletes tags across every note.
 */
@HiltViewModel
class DrawerViewModel
    @Inject
    constructor(
        private val repository: NoteRepository,
    ) : ViewModel() {
        val data: StateFlow<DrawerData> =
            repository
                .observeActive()
                .map { notes ->
                    DrawerData(
                        noteCount = notes.size,
                        tags = Tags.usage(notes.map { it.tags }).map { (name, count) -> DrawerTag(name, count) },
                    )
                }.distinctUntilChanged()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DrawerData())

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
        }
    }

/** What the drawer shows, from a [DrawerViewModel] kept for as long as the activity. */
@Composable
fun collectDrawerData(viewModel: DrawerViewModel = hiltViewModel()): DrawerData {
    val data by viewModel.data.collectAsStateWithLifecycle()
    return data
}

/** Tag renaming and deleting through a [DrawerViewModel] kept for as long as the activity. */
@Composable
fun rememberTagChanges(viewModel: DrawerViewModel = hiltViewModel()): TagChanges =
    remember(viewModel) { TagChanges(viewModel::rename, viewModel::delete) }

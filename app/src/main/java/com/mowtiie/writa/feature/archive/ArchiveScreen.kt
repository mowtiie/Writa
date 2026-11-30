package com.mowtiie.writa.feature.archive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mowtiie.writa.R
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.feature.notes.ui.Confirmation
import com.mowtiie.writa.feature.notes.ui.NoteAction
import com.mowtiie.writa.feature.notes.ui.NoteCollection

/** What the user can do on the archive. */
class ArchiveActions(
    val onUnarchive: (List<Long>) -> Unit = {},
    val onMoveToTrash: (List<Long>) -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

@Composable
fun ArchiveDestination(
    onOpenNote: (Long) -> Unit,
    onOpenDrawer: () -> Unit,
    viewModel: ArchiveViewModel = appViewModel { app -> ArchiveViewModel(app.noteRepository) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions =
        remember(viewModel) {
            ArchiveActions(viewModel::onUnarchive, viewModel::onMoveToTrash, viewModel::onMessageShown)
        }
    ArchiveScreen(state, actions, onOpenNote, onOpenDrawer)
}

@Composable
fun ArchiveScreen(
    state: ArchiveUiState,
    actions: ArchiveActions,
    onOpenNote: (Long) -> Unit,
    onOpenDrawer: () -> Unit,
) {
    NoteCollection(
        title = stringResource(R.string.archive_title),
        emptyText = stringResource(R.string.archive_empty),
        notes = state.notes,
        isLoaded = state.isLoaded,
        actionFailed = state.actionFailed,
        onMessageShown = actions.onMessageShown,
        onOpenDrawer = onOpenDrawer,
        onOpen = { onOpenNote(it.id) },
        canShare = true,
        actionsFor = { notes ->
            val ids = notes.map { it.id }
            val count = notes.size
            listOf(
                NoteAction(stringResource(R.string.archive_unarchive), R.drawable.ic_unarchive) {
                    actions.onUnarchive(ids)
                },
                NoteAction(
                    stringResource(R.string.notes_action_trash),
                    R.drawable.ic_delete,
                    Confirmation(
                        title = pluralStringResource(R.plurals.notes_trash_confirm_title_many, count, count),
                        message = pluralStringResource(R.plurals.notes_trash_confirm_message_many, count, count),
                    ),
                ) { actions.onMoveToTrash(ids) },
            )
        },
    )
}

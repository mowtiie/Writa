package com.mowtiie.writa.feature.archive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.feature.notes.ui.Confirmation
import com.mowtiie.writa.feature.notes.ui.NoteAction
import com.mowtiie.writa.feature.notes.ui.NoteCollection
import com.mowtiie.writa.feature.notes.ui.NoteSearchActions
import com.mowtiie.writa.feature.notes.ui.NoteTagging
import com.mowtiie.writa.feature.notes.ui.TagFilterActions
import com.mowtiie.writa.feature.notes.ui.emptyText
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.archive_empty
import com.mowtiie.writa.shared.generated.resources.archive_title
import com.mowtiie.writa.shared.generated.resources.archive_unarchive
import com.mowtiie.writa.shared.generated.resources.ic_archive
import com.mowtiie.writa.shared.generated.resources.ic_delete
import com.mowtiie.writa.shared.generated.resources.ic_unarchive
import com.mowtiie.writa.shared.generated.resources.notes_action_trash
import com.mowtiie.writa.shared.generated.resources.notes_trash_confirm_message_many
import com.mowtiie.writa.shared.generated.resources.notes_trash_confirm_title_many
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What the user can do on the archive. */
class ArchiveActions(
    val onUnarchive: (List<Long>) -> Unit = {},
    val onMoveToTrash: (List<Long>) -> Unit = {},
    val onMessageShown: () -> Unit = {},
    val onSetTag: (ids: Collection<Long>, tag: String, add: Boolean) -> Unit = { _, _, _ -> },
)

@Composable
fun ArchiveDestination(
    onOpenNote: (Long) -> Unit,
    onOpenDrawer: () -> Unit,
    viewModel: ArchiveViewModel =
        appViewModel { app -> ArchiveViewModel(app.noteRepository, app.settingsStore, createSavedStateHandle()) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions =
        remember(viewModel) {
            ArchiveActions(
                viewModel::onUnarchive,
                viewModel::onMoveToTrash,
                viewModel::onMessageShown,
                viewModel::onSetTag,
            )
        }
    ArchiveScreen(state, actions, onOpenNote, onOpenDrawer, viewModel.searchActions, viewModel.tagFilterActions)
}

@Composable
fun ArchiveScreen(
    state: ArchiveUiState,
    actions: ArchiveActions,
    onOpenNote: (Long) -> Unit,
    onOpenDrawer: () -> Unit,
    searchActions: NoteSearchActions = NoteSearchActions(),
    tagFilterActions: TagFilterActions = TagFilterActions(),
) {
    NoteCollection(
        title = stringResource(Res.string.archive_title),
        emptyIcon = Res.drawable.ic_archive,
        emptyText =
            emptyText(state.search.search, state.total, Res.string.archive_empty, filtering = state.tagFilter.isActive),
        search = state.search,
        searchActions = searchActions,
        tagFilter = state.tagFilter,
        tagFilterActions = tagFilterActions,
        tagging = NoteTagging(state.knownTags, actions.onSetTag),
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
                NoteAction(stringResource(Res.string.archive_unarchive), Res.drawable.ic_unarchive) {
                    actions.onUnarchive(ids)
                },
                NoteAction(
                    stringResource(Res.string.notes_action_trash),
                    Res.drawable.ic_delete,
                    Confirmation(
                        title = pluralStringResource(Res.plurals.notes_trash_confirm_title_many, count, count),
                        message = pluralStringResource(Res.plurals.notes_trash_confirm_message_many, count, count),
                    ),
                    isDelete = true,
                ) { actions.onMoveToTrash(ids) },
            )
        },
    )
}

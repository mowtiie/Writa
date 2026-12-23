package com.mowtiie.writa.feature.trash

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.core.ui.IconButton
import com.mowtiie.writa.core.ui.MenuEntry
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.WritaMenu
import com.mowtiie.writa.feature.editor.LocalDesktopEditor
import com.mowtiie.writa.feature.notes.ui.ConfirmDialog
import com.mowtiie.writa.feature.notes.ui.Confirmation
import com.mowtiie.writa.feature.notes.ui.NoteAction
import com.mowtiie.writa.feature.notes.ui.NoteCollection
import com.mowtiie.writa.feature.notes.ui.NoteSearchActions
import com.mowtiie.writa.feature.notes.ui.TagFilterActions
import com.mowtiie.writa.feature.notes.ui.emptyText
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_delete
import com.mowtiie.writa.shared.generated.resources.ic_more_vert
import com.mowtiie.writa.shared.generated.resources.ic_restore_from_trash
import com.mowtiie.writa.shared.generated.resources.notes_menu_more
import com.mowtiie.writa.shared.generated.resources.trash_delete_forever
import com.mowtiie.writa.shared.generated.resources.trash_delete_forever_message_many
import com.mowtiie.writa.shared.generated.resources.trash_delete_forever_title_many
import com.mowtiie.writa.shared.generated.resources.trash_empty
import com.mowtiie.writa.shared.generated.resources.trash_empty_message
import com.mowtiie.writa.shared.generated.resources.trash_empty_title
import com.mowtiie.writa.shared.generated.resources.trash_menu_empty
import com.mowtiie.writa.shared.generated.resources.trash_restore
import com.mowtiie.writa.shared.generated.resources.trash_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What the user can do in the trash. */
class TrashActions(
    val onRestore: (List<Long>) -> Unit = {},
    val onDeleteForever: (List<Long>) -> Unit = {},
    val onEmptyTrash: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

@Composable
fun TrashDestination(
    onOpenDrawer: () -> Unit,
    viewModel: TrashViewModel =
        appViewModel { app -> TrashViewModel(app.noteRepository, app.settingsStore, createSavedStateHandle()) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions =
        remember(viewModel) {
            TrashActions(
                viewModel::onRestore,
                viewModel::onDeleteForever,
                viewModel::onEmptyTrash,
                viewModel::onMessageShown,
            )
        }
    // The desktop lays it out as Notes and Archive are, with the note picked shown beside the list.
    if (LocalDesktopEditor.current) {
        TrashWithPreview(state, actions, onOpenDrawer, viewModel.searchActions, viewModel.tagFilterActions)
    } else {
        TrashScreen(
            state,
            actions,
            onOpenDrawer,
            searchActions = viewModel.searchActions,
            tagFilterActions = viewModel.tagFilterActions,
        )
    }
}

@Composable
fun TrashScreen(
    state: TrashUiState,
    actions: TrashActions,
    onOpenDrawer: () -> Unit,
    /** Shows a note read only (the desktop); on the phone notes in the trash do not open. */
    onOpenNote: ((Long) -> Unit)? = null,
    searchActions: NoteSearchActions = NoteSearchActions(),
    tagFilterActions: TagFilterActions = TagFilterActions(),
) {
    var menuOpen by remember { mutableStateOf(false) }
    var confirmEmpty by rememberSaveable { mutableStateOf(false) }

    NoteCollection(
        title = stringResource(Res.string.trash_title),
        emptyIcon = Res.drawable.ic_delete,
        emptyText =
            emptyText(state.search.search, state.total, Res.string.trash_empty, filtering = state.tagFilter.isActive),
        search = state.search,
        searchActions = searchActions,
        tagFilter = state.tagFilter,
        tagFilterActions = tagFilterActions,
        notes = state.notes,
        isLoaded = state.isLoaded,
        actionFailed = state.actionFailed,
        onMessageShown = actions.onMessageShown,
        onOpenDrawer = onOpenDrawer,
        onOpen = onOpenNote?.let { open -> { note -> open(note.id) } },
        actionsFor = { notes ->
            val ids = notes.map { it.id }
            val count = notes.size
            listOf(
                NoteAction(stringResource(Res.string.trash_restore), Res.drawable.ic_restore_from_trash) {
                    actions.onRestore(ids)
                },
                NoteAction(
                    stringResource(Res.string.trash_delete_forever),
                    Res.drawable.ic_delete,
                    Confirmation(
                        title = pluralStringResource(Res.plurals.trash_delete_forever_title_many, count, count),
                        message = pluralStringResource(Res.plurals.trash_delete_forever_message_many, count, count),
                    ),
                    isDelete = true,
                ) { actions.onDeleteForever(ids) },
            )
        },
        topBarActions = {
            // The menu shares a box with its button so it opens under ⋮.
            Box {
                val more = stringResource(Res.string.notes_menu_more)
                TooltipIconButton(label = more, onClick = { menuOpen = true }) {
                    Icon(painterResource(Res.drawable.ic_more_vert), contentDescription = more)
                }
                WritaMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    groups =
                        {
                            listOf(
                                listOf(
                                    MenuEntry(
                                        stringResource(Res.string.trash_menu_empty),
                                        enabled = state.notes.isNotEmpty(),
                                    ) {
                                        menuOpen = false
                                        confirmEmpty = true
                                    },
                                ),
                            )
                        },
                )
            }
        },
    )

    if (confirmEmpty) {
        ConfirmDialog(
            title = stringResource(Res.string.trash_empty_title),
            message = stringResource(Res.string.trash_empty_message),
            confirmLabel = stringResource(Res.string.trash_menu_empty),
            onConfirm = {
                confirmEmpty = false
                actions.onEmptyTrash()
            },
            onDismiss = { confirmEmpty = false },
        )
    }
}

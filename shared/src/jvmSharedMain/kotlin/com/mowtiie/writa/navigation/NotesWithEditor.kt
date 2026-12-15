package com.mowtiie.writa.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mowtiie.writa.core.di.LocalAppContainer
import com.mowtiie.writa.core.ui.ListDetailPanes
import com.mowtiie.writa.core.ui.PaneHint
import com.mowtiie.writa.core.ui.TwoPaneMinWidth
import com.mowtiie.writa.feature.editor.EditorDestination
import com.mowtiie.writa.feature.editor.EditorViewModel
import com.mowtiie.writa.feature.editor.LocalNoteOpener
import com.mowtiie.writa.feature.notes.list.NotesNavigation
import com.mowtiie.writa.feature.notes.ui.LocalOpenNote
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.notes_pane_empty
import org.jetbrains.compose.resources.stringResource

/** How a list opens notes into the pane beside it. */
internal class PaneOpeners(
    val onOpenNote: (Long) -> Unit,
    val onCreateNote: () -> Unit,
)

/**
 * The desktop's notes list (or a tag view) with the editor in a pane beside it. [tag] is the tag view's. When
 * [newNoteRequested] (the rail's New note), a new note opens in the pane, and [onNewNoteHandled] is called.
 */
@Composable
internal fun NotesWithEditor(
    navigation: NotesNavigation,
    tag: String?,
    notebook: String?,
    notes: @Composable (NotesNavigation) -> Unit,
    newNoteRequested: Boolean = false,
    onNewNoteHandled: () -> Unit = {},
    /** A note to open in the pane (the desktop's Tags page sends it); [onOpenNoteHandled] once it is open. */
    openNoteRequested: Long? = null,
    onOpenNoteHandled: () -> Unit = {},
) = ListWithEditor(newNoteTag = tag, newNoteNotebook = notebook) { openers ->
    LaunchedEffect(openNoteRequested, openers) {
        openNoteRequested?.let { id ->
            openers.onOpenNote(id)
            onOpenNoteHandled()
        }
    }
    LaunchedEffect(newNoteRequested, openers) {
        if (newNoteRequested) {
            openers.onCreateNote()
            onNewNoteHandled()
        }
    }
    val listNavigation =
        remember(navigation, openers) {
            NotesNavigation(
                onOpenNote = openers.onOpenNote,
                onCreateNote = openers.onCreateNote,
                onOpenDrawer = navigation.onOpenDrawer,
                onBack = navigation.onBack,
                showTag = navigation.showTag,
                onShowTagHandled = navigation.onShowTagHandled,
                onOpenNotebook = navigation.onOpenNotebook,
                onNewNotebookInside = navigation.onNewNotebookInside,
            )
        }
    notes(listNavigation)
}

/**
 * A desktop list of notes with the editor in a pane of its own, instead of the editor replacing the list as it does
 * on the phone. In a window at least [TwoPaneMinWidth] wide the two sit side by side, with a hint where no note is
 * open, and the open note is highlighted in the list ([LocalOpenNote]); narrower, the open note fills the window and
 * Back returns to the list.
 *
 * Opening another note while one is open asks the open editor to close first, as Back does, so unsaved changes are
 * still asked about; choosing to keep editing cancels the switch. Closing the note, or anything that takes it out of
 * the list (archiving, trashing, unarchiving), empties the pane. A new note starts with [newNoteTag].
 */
@Composable
internal fun ListWithEditor(
    newNoteTag: String?,
    /** The notebook a new note is filed in (a notebook's view). */
    newNoteNotebook: String? = null,
    list: @Composable (PaneOpeners) -> Unit,
) {
    val tag = newNoteTag
    val notebook = newNoteNotebook
    // The open note (or EditorRoute.NEW_NOTE), and a count that gives each opening an editor of its own.
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openTag by rememberSaveable { mutableStateOf<String?>(null) }
    var openNotebook by rememberSaveable { mutableStateOf<String?>(null) }
    var openHeading by rememberSaveable { mutableStateOf<String?>(null) }
    var session by rememberSaveable { mutableIntStateOf(0) }
    // A note waiting for the open editor to close, and how many times it has been asked to.
    var pendingId by remember { mutableStateOf<Long?>(null) }
    var pendingTag by remember { mutableStateOf<String?>(null) }
    var pendingNotebook by remember { mutableStateOf<String?>(null) }
    var pendingHeading by remember { mutableStateOf<String?>(null) }
    var closeRequests by remember { mutableIntStateOf(0) }

    fun open(
        id: Long,
        withTag: String?,
        atHeading: String?,
        inNotebook: String? = null,
    ) {
        openId = id
        openTag = withTag
        openNotebook = inNotebook
        openHeading = atHeading
        session++
        closeRequests = 0
    }

    fun show(
        id: Long,
        withTag: String?,
        atHeading: String? = null,
        inNotebook: String? = null,
    ) {
        val current = openId
        when {
            current == null -> {
                open(id, withTag, atHeading, inNotebook)
            }

            current == id && id != EditorRoute.NEW_NOTE -> {
                Unit
            }

            else -> {
                pendingId = id
                pendingTag = withTag
                pendingNotebook = inNotebook
                pendingHeading = atHeading
                closeRequests++
            }
        }
    }

    val openers =
        remember(tag, notebook) {
            PaneOpeners(
                onOpenNote = { show(it, null) },
                onCreateNote = { show(EditorRoute.NEW_NOTE, tag, inNotebook = notebook) },
            )
        }

    val noteId = openId
    ListDetailPanes(
        detailOpen = noteId != null,
        list = { CompositionLocalProvider(LocalOpenNote provides noteId) { list(openers) } },
        detail = {
            if (noteId != null) {
                EditorPane(
                    onOpenNote = { id, heading -> show(id, null, heading) },
                    noteId = noteId,
                    tag = openTag,
                    notebook = openNotebook,
                    heading = openHeading,
                    session = session,
                    closeRequests = closeRequests,
                    onClose = {
                        val next = pendingId
                        if (next != null) {
                            pendingId = null
                            open(next, pendingTag, pendingHeading, pendingNotebook)
                        } else {
                            openId = null
                        }
                    },
                    onCloseCancelled = { pendingId = null },
                )
            }
        },
        empty = { PaneHint(stringResource(Res.string.notes_pane_empty)) },
    )
}

/** One opening of a note: its editor and ViewModel live as long as this [session], then are cleared. */
@Composable
private fun EditorPane(
    /** A linked note, opened in this one's place (after asking about unsaved changes). */
    onOpenNote: (Long, String?) -> Unit,
    noteId: Long,
    tag: String?,
    notebook: String?,
    heading: String?,
    session: Int,
    closeRequests: Int,
    onClose: () -> Unit,
    onCloseCancelled: () -> Unit,
) {
    val owner = remember(session) { PaneOwner() }
    DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
    val repository = LocalAppContainer.current.noteRepository
    val notebookRepository = LocalAppContainer.current.notebookRepository
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
        val viewModel =
            viewModel(viewModelStoreOwner = owner) {
                val args =
                    mapOf(
                        EditorRoute.NOTE_ID_KEY to noteId,
                        EditorRoute.TAG_KEY to tag,
                        EditorRoute.HEADING_KEY to heading,
                        EditorRoute.NOTEBOOK_KEY to notebook,
                    )
                EditorViewModel(
                    SavedStateHandle(args),
                    repository,
                    keepOpenOnSave = true,
                    notebookRepository = notebookRepository,
                )
            }
        CompositionLocalProvider(LocalNoteOpener provides onOpenNote) {
            // A new composition for each opening: what the editor remembers (the text field above all) must not
            // carry over from the note before, or that note's text would show here and be saved as this one's.
            key(session) {
                EditorDestination(
                    onClose = onClose,
                    viewModel = viewModel,
                    closeRequests = closeRequests,
                    onCloseCancelled = onCloseCancelled,
                )
            }
        }
    }
}

private class PaneOwner : ViewModelStoreOwner {
    override val viewModelStore = ViewModelStore()
}

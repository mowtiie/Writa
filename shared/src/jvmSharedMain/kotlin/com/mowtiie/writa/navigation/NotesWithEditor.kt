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
import com.mowtiie.writa.core.ui.LocalPaneColor
import com.mowtiie.writa.feature.editor.EditorDestination
import com.mowtiie.writa.feature.editor.EditorViewModel
import com.mowtiie.writa.feature.notes.list.NotesNavigation
import com.mowtiie.writa.feature.notes.ui.LocalOpenNote
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.notes_pane_empty
import org.jetbrains.compose.resources.stringResource

/** The window width (beside the rail) from which the list and the editor sit side by side. */
private val TwoPaneMinWidth = 720.dp

/** The list's width beside the editor: Material's list pane width. */
private val ListPaneWidth = 360.dp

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
    notes: @Composable (NotesNavigation) -> Unit,
    newNoteRequested: Boolean = false,
    onNewNoteHandled: () -> Unit = {},
) = ListWithEditor(newNoteTag = tag) { openers ->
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
    list: @Composable (PaneOpeners) -> Unit,
) {
    val tag = newNoteTag
    // The open note (or EditorRoute.NEW_NOTE), and a count that gives each opening an editor of its own.
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openTag by rememberSaveable { mutableStateOf<String?>(null) }
    var session by rememberSaveable { mutableIntStateOf(0) }
    // A note waiting for the open editor to close, and how many times it has been asked to.
    var pendingId by remember { mutableStateOf<Long?>(null) }
    var pendingTag by remember { mutableStateOf<String?>(null) }
    var closeRequests by remember { mutableIntStateOf(0) }

    fun open(
        id: Long,
        withTag: String?,
    ) {
        openId = id
        openTag = withTag
        session++
        closeRequests = 0
    }

    fun show(
        id: Long,
        withTag: String?,
    ) {
        val current = openId
        when {
            current == null -> {
                open(id, withTag)
            }

            current == id && id != EditorRoute.NEW_NOTE -> {
                Unit
            }

            else -> {
                pendingId = id
                pendingTag = withTag
                closeRequests++
            }
        }
    }

    val openers =
        remember(tag) {
            PaneOpeners(
                onOpenNote = { show(it, null) },
                onCreateNote = { show(EditorRoute.NEW_NOTE, tag) },
            )
        }

    // The screens draw their own backgrounds; the empty pane and the divider need the app's below them.
    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val twoPane = maxWidth >= TwoPaneMinWidth
        val noteId = openId
        Row(Modifier.fillMaxSize()) {
            // The list keeps its place whether or not the editor is beside it, so it keeps its scroll and search.
            if (twoPane || noteId == null) {
                Box(if (twoPane) Modifier.width(ListPaneWidth).fillMaxHeight() else Modifier.weight(1f)) {
                    CompositionLocalProvider(
                        LocalOpenNote provides noteId,
                        // Beside the editor, a tone darker, so the list and the note read as two panes (frame 01).
                        LocalPaneColor provides if (twoPane) MaterialTheme.colorScheme.surfaceContainerLow else null,
                    ) { list(openers) }
                }
            }
            if (twoPane) VerticalDivider()
            // Narrow, with no note open, the list has the whole width.
            if (twoPane || noteId != null) {
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    if (noteId != null) {
                        EditorPane(
                            noteId = noteId,
                            tag = openTag,
                            session = session,
                            closeRequests = closeRequests,
                            onClose = {
                                val next = pendingId
                                if (next != null) {
                                    pendingId = null
                                    open(next, pendingTag)
                                } else {
                                    openId = null
                                }
                            },
                            onCloseCancelled = { pendingId = null },
                        )
                    } else if (twoPane) {
                        EmptyPane()
                    }
                }
            }
        }
    }
}

/** One opening of a note: its editor and ViewModel live as long as this [session], then are cleared. */
@Composable
private fun EditorPane(
    noteId: Long,
    tag: String?,
    session: Int,
    closeRequests: Int,
    onClose: () -> Unit,
    onCloseCancelled: () -> Unit,
) {
    val owner = remember(session) { PaneOwner() }
    DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
    val repository = LocalAppContainer.current.noteRepository
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
        val viewModel =
            viewModel(viewModelStoreOwner = owner) {
                val args = mapOf(EditorRoute.NOTE_ID_KEY to noteId, EditorRoute.TAG_KEY to tag)
                EditorViewModel(SavedStateHandle(args), repository, keepOpenOnSave = true)
            }
        EditorDestination(
            onClose = onClose,
            viewModel = viewModel,
            closeRequests = closeRequests,
            onCloseCancelled = onCloseCancelled,
        )
    }
}

@Composable
private fun EmptyPane() {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            stringResource(Res.string.notes_pane_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private class PaneOwner : ViewModelStoreOwner {
    override val viewModelStore = ViewModelStore()
}

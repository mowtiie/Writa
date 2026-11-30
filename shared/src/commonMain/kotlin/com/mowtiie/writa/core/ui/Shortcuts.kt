package com.mowtiie.writa.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type

/** The desktop's keyboard shortcuts. */
enum class Shortcut {
    /** Ctrl+N */
    NewNote,

    /** Ctrl+F */
    Search,

    /** Ctrl+S */
    Save,

    /** Esc: close what was opened last (the note, the search, the selection). */
    Close,

    /** Ctrl+A: select every note listed. A text field with focus selects its text instead. */
    SelectAll,

    /** Delete: move the selected notes to the trash (or, in the trash, delete them). A text field deletes a letter. */
    Delete,

    /** Ctrl+Shift+P: the editor's next view, Write → Preview → Split. */
    NextView,

    /** Ctrl+B, Ctrl+I, Ctrl+K: bold, italic and a link, in the note's text (as the formatting toolbar does). */
    Bold,
    Italic,
    Link,

    /** Ctrl+1 … 4: the notes, the archive, the trash, the tags. */
    GoToNotes,
    GoToArchive,
    GoToTrash,
    GoToTags,

    /** Ctrl+, */
    GoToSettings,

    /** Ctrl+/ */
    ShowShortcuts,
    ;

    /** Whether a focused text field has its own use for the key and gets it first. */
    val textFieldsFirst: Boolean get() = this == SelectAll || this == Delete

    companion object {
        /** The shortcut [event] is, if any. Only key presses count, and only with exactly the modifiers listed. */
        fun of(event: KeyEvent): Shortcut? {
            if (event.type != KeyEventType.KeyDown || event.isAltPressed || event.isMetaPressed) return null
            if (event.isCtrlPressed && event.isShiftPressed) return if (event.key == Key.P) NextView else null
            if (event.isShiftPressed) return null
            return if (event.isCtrlPressed) {
                when (event.key) {
                    Key.N -> NewNote
                    Key.B -> Bold
                    Key.I -> Italic
                    Key.K -> Link
                    Key.F -> Search
                    Key.S -> Save
                    Key.A -> SelectAll
                    Key.One -> GoToNotes
                    Key.Two -> GoToArchive
                    Key.Three -> GoToTrash
                    Key.Four -> GoToTags
                    Key.Comma -> GoToSettings
                    Key.Slash -> ShowShortcuts
                    else -> null
                }
            } else {
                when (event.key) {
                    Key.Escape -> Close
                    Key.Delete -> Delete
                    else -> null
                }
            }
        }
    }
}

/**
 * Who answers each [Shortcut]: the screens on show register while they are, and the one registered last (the most
 * recently shown, such as a note opened beside the list) answers. Provided by the desktop window only; on the phone
 * there is none and [OnShortcut] does nothing.
 */
class Shortcuts {
    private class Handler(
        val shortcut: Shortcut,
        val action: () -> Unit,
    )

    private val handlers = mutableListOf<Handler>()

    /** Runs the answer to [shortcut]; false if nothing on screen answers it. */
    fun dispatch(shortcut: Shortcut): Boolean {
        val handler = handlers.lastOrNull { it.shortcut == shortcut } ?: return false
        handler.action()
        return true
    }

    internal fun register(
        shortcut: Shortcut,
        action: () -> Unit,
    ): Any = Handler(shortcut, action).also { handlers += it }

    internal fun unregister(handler: Any) {
        handlers.remove(handler)
    }
}

val LocalShortcuts = staticCompositionLocalOf<Shortcuts?> { null }

/** Answers [shortcut] with [action] while this is on screen and [enabled]. */
@Composable
fun OnShortcut(
    shortcut: Shortcut,
    enabled: Boolean = true,
    action: () -> Unit,
) {
    val shortcuts = LocalShortcuts.current ?: return
    val current by rememberUpdatedState(action)
    DisposableEffect(shortcuts, shortcut, enabled) {
        val handler = if (enabled) shortcuts.register(shortcut) { current() } else null
        onDispose { handler?.let(shortcuts::unregister) }
    }
}

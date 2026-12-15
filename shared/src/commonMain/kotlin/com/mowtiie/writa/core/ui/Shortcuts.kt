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
import androidx.compose.ui.input.key.utf16CodePoint

/** The desktop's keyboard shortcuts, each with its [keys] as tooltips, menus and the keyboard map show them. */
enum class Shortcut(
    val keys: String,
) {
    NewNote("Ctrl+N"),
    Search("Ctrl+F"),
    Save("Ctrl+S"),

    /** Close what was opened last (the note, the search, the selection). */
    Close("Esc"),

    /** Select every note listed. A text field with focus selects its text instead. */
    SelectAll("Ctrl+A"),

    /** Move the selected notes to the trash (or, in the trash, delete them). A text field deletes a letter. */
    Delete("Delete"),

    /** The editor's next view, Write → Preview → Split. */
    NextView("Ctrl+Shift+P"),

    /** Formatting in the note's text, as the format bar does. */
    Bold("Ctrl+B"),
    Italic("Ctrl+I"),
    Link("Ctrl+K"),
    Strikethrough("Ctrl+Shift+X"),
    Code("Ctrl+E"),
    NumberedList("Ctrl+Shift+7"),
    BulletList("Ctrl+Shift+8"),
    Checklist("Ctrl+Shift+9"),
    Outdent("Ctrl+["),
    Indent("Ctrl+]"),

    /** The text style of the note's lines: normal text, or a heading of level 1 to 3. */
    NormalText("Ctrl+Alt+0"),
    Heading1("Ctrl+Alt+1"),
    Heading2("Ctrl+Alt+2"),
    Heading3("Ctrl+Alt+3"),

    /** The notes, the archive, the trash, the tags. */
    GoToNotes("Ctrl+1"),
    GoToArchive("Ctrl+2"),
    GoToTrash("Ctrl+3"),
    GoToTags("Ctrl+4"),
    GoToSettings("Ctrl+,"),
    ShowShortcuts("Ctrl+/"),

    /** "Go to notebook": a search over the notebooks, to open one (Ctrl+K is the editor's link). */
    GoToNotebook("Ctrl+P"),
    ;

    /** Whether a focused text field has its own use for the key and gets it first. */
    val textFieldsFirst: Boolean get() = this == SelectAll || this == Delete

    companion object {
        /** The text styles, in order of their level (0 for normal text). */
        val TextStyles = listOf(NormalText, Heading1, Heading2, Heading3)

        /** The shortcut [event] is, if any. Only key presses count, and only with exactly the modifiers listed. */
        fun of(event: KeyEvent): Shortcut? =
            if (event.type != KeyEventType.KeyDown) {
                null
            } else {
                of(
                    key = event.key,
                    ctrl = event.isCtrlPressed,
                    shift = event.isShiftPressed,
                    alt = event.isAltPressed,
                    meta = event.isMetaPressed,
                    typed = event.utf16CodePoint,
                )
            }

        /**
         * The shortcut a key press is, from its [key], modifiers and the character it [typed] (0 for none). Ctrl+Alt
         * counts only when the key types nothing else: on many keyboards AltGr reaches the app as Ctrl+Alt, and
         * AltGr+0, 2 or 3 types `}`, `²` or `³`, which stays typing.
         */
        internal fun of(
            key: Key,
            ctrl: Boolean,
            shift: Boolean,
            alt: Boolean,
            meta: Boolean,
            typed: Int = 0,
        ): Shortcut? {
            if (meta) return null
            if (alt) {
                if (!ctrl || shift || !typesNothingElse(key, typed)) return null
                return when (key) {
                    Key.Zero -> NormalText
                    Key.One -> Heading1
                    Key.Two -> Heading2
                    Key.Three -> Heading3
                    else -> null
                }
            }
            if (ctrl && shift) {
                return when (key) {
                    Key.P -> NextView
                    Key.X -> Strikethrough
                    Key.Seven -> NumberedList
                    Key.Eight -> BulletList
                    Key.Nine -> Checklist
                    else -> null
                }
            }
            if (shift) return null
            return if (ctrl) {
                when (key) {
                    Key.N -> NewNote
                    Key.B -> Bold
                    Key.I -> Italic
                    Key.K -> Link
                    Key.E -> Code
                    Key.LeftBracket -> Outdent
                    Key.RightBracket -> Indent
                    Key.F -> Search
                    Key.S -> Save
                    Key.A -> SelectAll
                    Key.One -> GoToNotes
                    Key.Two -> GoToArchive
                    Key.Three -> GoToTrash
                    Key.Four -> GoToTags
                    Key.Comma -> GoToSettings
                    Key.Slash -> ShowShortcuts
                    Key.P -> GoToNotebook
                    else -> null
                }
            } else {
                when (key) {
                    Key.Escape -> Close
                    Key.Delete -> Delete
                    else -> null
                }
            }
        }

        /** No character, a control character, or the digit on the key itself. */
        private fun typesNothingElse(
            key: Key,
            typed: Int,
        ): Boolean {
            if (typed == 0 || typed == UNDEFINED_CHAR || typed < ' '.code) return true
            val digit = DigitKeys.indexOf(key)
            return digit >= 0 && typed == '0'.code + digit
        }

        private val DigitKeys = listOf(Key.Zero, Key.One, Key.Two, Key.Three)

        /** What a key press with no character carries on the desktop (AWT's CHAR_UNDEFINED). */
        private const val UNDEFINED_CHAR = 0xFFFF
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

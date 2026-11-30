package com.mowtiie.writa.core.ui

import androidx.compose.ui.input.key.Key
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ShortcutTest {
    private fun ctrl(
        key: Key,
        shift: Boolean = false,
    ) = Shortcut.of(key, ctrl = true, shift = shift, alt = false, meta = false)

    private fun ctrlAlt(
        key: Key,
        typed: Int = 0,
    ) = Shortcut.of(key, ctrl = true, shift = false, alt = true, meta = false, typed = typed)

    @Test
    fun theFormattingKeysAreRead() {
        assertEquals(Shortcut.Bold, ctrl(Key.B))
        assertEquals(Shortcut.Code, ctrl(Key.E))
        assertEquals(Shortcut.Outdent, ctrl(Key.LeftBracket))
        assertEquals(Shortcut.Indent, ctrl(Key.RightBracket))
        assertEquals(Shortcut.Strikethrough, ctrl(Key.X, shift = true))
        assertEquals(Shortcut.NumberedList, ctrl(Key.Seven, shift = true))
        assertEquals(Shortcut.BulletList, ctrl(Key.Eight, shift = true))
        assertEquals(Shortcut.Checklist, ctrl(Key.Nine, shift = true))
        assertEquals(Shortcut.NextView, ctrl(Key.P, shift = true))
    }

    @Test
    fun ctrlAltAndADigitSetsTheTextStyle() {
        assertEquals(Shortcut.NormalText, ctrlAlt(Key.Zero))
        assertEquals(Shortcut.Heading1, ctrlAlt(Key.One))
        assertEquals(Shortcut.Heading2, ctrlAlt(Key.Two, typed = '2'.code))
        assertEquals(Shortcut.Heading3, ctrlAlt(Key.Three, typed = 0xFFFF))
        assertNull(ctrlAlt(Key.Four))
    }

    @Test
    fun altGrTypingACharacterIsNoShortcut() {
        // AltGr reaches the app as Ctrl+Alt: on a German keyboard AltGr+0, 2 and 3 type }, ² and ³.
        assertNull(ctrlAlt(Key.Zero, typed = '}'.code))
        assertNull(ctrlAlt(Key.Two, typed = '²'.code))
        assertNull(ctrlAlt(Key.Three, typed = '³'.code))
    }

    @Test
    fun otherModifiersMakeNoShortcut() {
        assertNull(Shortcut.of(Key.Two, ctrl = false, shift = false, alt = true, meta = false))
        assertNull(Shortcut.of(Key.Two, ctrl = true, shift = true, alt = true, meta = false))
        assertNull(Shortcut.of(Key.B, ctrl = true, shift = false, alt = false, meta = true))
        assertNull(ctrl(Key.B, shift = true))
    }

    @Test
    fun everyShortcutHasItsKeys() {
        assertEquals("Ctrl+Shift+X", Shortcut.Strikethrough.keys)
        assertEquals(
            listOf("Ctrl+Alt+0", "Ctrl+Alt+1", "Ctrl+Alt+2", "Ctrl+Alt+3"),
            Shortcut.TextStyles.map { it.keys },
        )
    }
}

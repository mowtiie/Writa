package com.mowtiie.writa.core.ui

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AndroidShortcutKeysTest {
    @Test
    fun keysAreReadIntoAndroidsTerms() {
        assertEquals(AndroidKeys(KeyEvent.KEYCODE_B, KeyEvent.META_CTRL_ON), AndroidShortcutKeys.of(Shortcut.Bold))
        assertEquals(
            AndroidKeys(KeyEvent.KEYCODE_7, KeyEvent.META_CTRL_ON or KeyEvent.META_SHIFT_ON),
            AndroidShortcutKeys.of(Shortcut.NumberedList),
        )
        assertEquals(
            AndroidKeys(KeyEvent.KEYCODE_LEFT_BRACKET, KeyEvent.META_CTRL_ON),
            AndroidShortcutKeys.of(Shortcut.Outdent),
        )
        assertEquals(
            AndroidKeys(KeyEvent.KEYCODE_2, KeyEvent.META_CTRL_ON or KeyEvent.META_ALT_ON),
            AndroidShortcutKeys.of(Shortcut.Heading2),
        )
    }

    @Test
    fun everyPhoneFormattingKeyIsKnown() {
        val formatting =
            listOf(
                Shortcut.Bold,
                Shortcut.Italic,
                Shortcut.Link,
                Shortcut.Strikethrough,
                Shortcut.Code,
                Shortcut.NumberedList,
                Shortcut.BulletList,
                Shortcut.Checklist,
                Shortcut.Outdent,
                Shortcut.Indent,
            ) + Shortcut.TextStyles
        for (shortcut in formatting) assertEquals(shortcut.name, true, AndroidShortcutKeys.of(shortcut) != null)
        assertNull(AndroidShortcutKeys.of(Shortcut.Close)) // Esc: not one of them
    }
}

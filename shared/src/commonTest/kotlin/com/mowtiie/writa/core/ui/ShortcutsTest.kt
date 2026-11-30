package com.mowtiie.writa.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShortcutsTest {
    @Test
    fun nothingAnswersAShortcutNobodyRegistered() {
        assertFalse(Shortcuts().dispatch(Shortcut.Save))
    }

    @Test
    fun theMostRecentlyShownAnswersAndTheOneBelowTakesOverWhenItGoes() {
        val shortcuts = Shortcuts()
        val answered = mutableListOf<String>()
        shortcuts.register(Shortcut.Close) { answered += "list" }
        val editor = shortcuts.register(Shortcut.Close) { answered += "editor" }

        assertTrue(shortcuts.dispatch(Shortcut.Close))
        shortcuts.unregister(editor)
        assertTrue(shortcuts.dispatch(Shortcut.Close))

        assertEquals(listOf("editor", "list"), answered)
    }

    @Test
    fun eachShortcutHasItsOwnAnswer() {
        val shortcuts = Shortcuts()
        val answered = mutableListOf<Shortcut>()
        shortcuts.register(Shortcut.Save) { answered += Shortcut.Save }
        shortcuts.register(Shortcut.NewNote) { answered += Shortcut.NewNote }

        shortcuts.dispatch(Shortcut.Save)

        assertEquals(listOf(Shortcut.Save), answered)
    }
}

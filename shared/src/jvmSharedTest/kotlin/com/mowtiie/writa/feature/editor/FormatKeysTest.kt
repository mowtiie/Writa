package com.mowtiie.writa.feature.editor

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import com.mowtiie.writa.core.ui.Shortcut
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The phone's formatting keys (a hardware keyboard): the same as the desktop's. */
class FormatKeysTest {
    private fun field(
        text: String,
        start: Int,
        end: Int = start,
    ) = TextFieldState(text, TextRange(start, end))

    @Test
    fun formattingKeysFormatTheSelection() {
        val bold = field("Buy milk", 4, 8)
        assertTrue(bold.answerFormatKey(Shortcut.Bold))
        assertEquals("Buy **milk**", bold.text.toString())

        val list = field("Milk", 0)
        assertTrue(list.answerFormatKey(Shortcut.BulletList))
        assertEquals("- Milk", list.text.toString())
    }

    @Test
    fun textStyleKeysSetTheLinesHeading() {
        val line = field("Groceries", 3)
        assertTrue(line.answerFormatKey(Shortcut.Heading2))
        assertEquals("## Groceries", line.text.toString())
        assertTrue(line.answerFormatKey(Shortcut.NormalText))
        assertEquals("Groceries", line.text.toString())
    }

    @Test
    fun otherKeysAreLeftToTheField() {
        val text = field("Note", 2)
        for (shortcut in listOf(Shortcut.SelectAll, Shortcut.NewNote, Shortcut.Delete, Shortcut.Close)) {
            assertFalse(text.answerFormatKey(shortcut), shortcut.name)
        }
        assertEquals("Note", text.text.toString())
    }
}

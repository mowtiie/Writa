package com.mowtiie.writa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextRange
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The table editor: opened from the formatted note or the Table button, its cells, menus, Done and Cancel. */
@OptIn(ExperimentalTestApi::class)
class TableEditorTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun hoveringATableInPreviewOffersEditAndDoneWritesTheCellsBackLinedUp() =
        app {
            openNote()
            onNodeWithText("Preview").performClick()
            awaitText("Rent", substring = true)

            onNodeWithText("Rent").performMouseInput { moveTo(center) } // the cell, not the list's card
            awaitDescription("Edit table")
            onNodeWithContentDescription("Edit table").performClick()

            awaitText("Edit table")
            onNodeWithContentDescription("Row 1, column 2").performTextReplacement("950")
            screenshot("table-editor")
            onNodeWithText("Done").performClick()
            waitUntil("closed", UI_TIMEOUT_MS) { onAllNodesWithText("Add row").fetchSemanticsNodes().isEmpty() }
            awaitText("950")
            screenshot("table-edited-preview")

            onNodeWithText("Write").performClick()
            waitUntil("written back", UI_TIMEOUT_MS) {
                content() ==
                    "Costs:\n\n| Item | Amount |\n| ---- | -----: |\n| Rent |    950 |\n| Food |    300 |\n\nEnd."
            }
        }

    @Test
    fun theTableButtonInATableOpensTheEditorAndAColumnMenuAlignsIt() =
        app {
            openNote()
            val text = onNodeWithContentDescription("Content")
            text.performClick()
            text.performTextInputSelection(TextRange(content().indexOf("Rent")))
            onNodeWithContentDescription("Table").performClick()

            awaitText("Edit table")
            assertEquals(0, onAllNodesWithText("| Column 1", substring = true).fetchSemanticsNodes().size)
            onNodeWithContentDescription("Column 1 options").performClick()
            onNodeWithText("Centre").performClick()
            onNodeWithText("Done").performClick()

            waitUntil("centred", UI_TIMEOUT_MS) { content().contains("| :--: | -----: |") }
        }

    @Test
    fun cancellingAfterAChangeAsksAndLeavesTheNoteAsItWas() =
        app {
            openNote()
            val before = content()
            onNodeWithText("Preview").performClick()
            awaitText("Rent", substring = true)
            onNodeWithText("Rent").performMouseInput { moveTo(center) } // the cell, not the list's card
            awaitDescription("Edit table")
            onNodeWithContentDescription("Edit table").performClick()
            awaitText("Edit table")

            onNodeWithText("Add row").performClick()
            onNodeWithContentDescription("Cancel").performClick()
            awaitText("Discard changes to the table?")
            onNodeWithText("Discard").performClick()

            waitUntil("closed", UI_TIMEOUT_MS) { onAllNodesWithText("Add row").fetchSemanticsNodes().isEmpty() }
            onNodeWithText("Write").performClick()
            assertEquals(before, content())
        }

    @Test
    fun tabMovesToTheNextCellAndEnterAddsARow() =
        app {
            openNote()
            val text = onNodeWithContentDescription("Content")
            text.performClick()
            text.performTextInputSelection(TextRange(content().indexOf("Rent") + 2))

            text.performKeyInput { pressKey(Key.Tab) }
            waitUntil("on to 900, lined up", UI_TIMEOUT_MS) {
                content().contains("| Rent |    900 |") && selected() == "900"
            }

            text.performTextInputSelection(TextRange(content().indexOf("| Food |    300 |") + 17))
            text.performTextInput("\n")
            waitUntil("a row added", UI_TIMEOUT_MS) {
                content().contains("| Food |    300 |\n|      |        |\n\nEnd.")
            }
        }

    @Test
    fun leavingATableLinesItUp() =
        app {
            openNote()
            val text = onNodeWithContentDescription("Content")
            text.performClick()
            text.performTextInputSelection(TextRange(content().indexOf("Rent")))
            waitForIdle()

            text.performTextInputSelection(TextRange(content().length))

            waitUntil("lined up", UI_TIMEOUT_MS) {
                content().contains("| Item | Amount |\n| ---- | -----: |\n| Rent |    900 |")
            }
            assertEquals(content().length, selectionStart()) // still at the end
        }

    private fun ComposeUiTest.selected(): String {
        val node = onNodeWithContentDescription("Content").fetchSemanticsNode().config
        val range = node[SemanticsProperties.TextSelectionRange]
        return node[SemanticsProperties.EditableText].text.substring(range.start, range.end)
    }

    private fun ComposeUiTest.selectionStart(): Int =
        onNodeWithContentDescription("Content")
            .fetchSemanticsNode()
            .config[SemanticsProperties.TextSelectionRange]
            .start

    private fun ComposeUiTest.openNote() {
        onAllNodesWithText("Costs").onFirst().performClick()
        awaitText("Saved")
    }

    private fun ComposeUiTest.content(): String =
        onNodeWithContentDescription("Content")
            .fetchSemanticsNode()
            .config[SemanticsProperties.EditableText]
            .text

    private fun ComposeUiTest.awaitText(
        text: String,
        substring: Boolean = false,
    ) = waitUntil("\"$text\" shows", UI_TIMEOUT_MS) {
        onAllNodesWithText(text, substring).fetchSemanticsNodes().isNotEmpty()
    }

    private fun ComposeUiTest.awaitDescription(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) {
            onAllNodesWithContentDescription(text).fetchSemanticsNodes().isNotEmpty()
        }

    private fun app(checks: ComposeUiTest.() -> Unit) =
        runApp(
            folder.root,
            width = 1400,
            seed = {
                noteRepository.create(
                    "Costs",
                    "Costs:\n\n| Item | Amount |\n|---|---:|\n| Rent | 900 |\n| Food | 300 |\n\nEnd.",
                    emptyList(),
                    pinned = false,
                )
            },
            checks = checks,
        )
}

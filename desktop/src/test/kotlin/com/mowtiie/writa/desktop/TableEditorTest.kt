package com.mowtiie.writa.desktop

import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.test.rightClick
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
    fun editTableInTheBarOpensTheEditorAndAColumnMenuAlignsIt() =
        app {
            openNote()
            val text = onNodeWithContentDescription("Content")
            text.performClick()
            text.performTextInputSelection(TextRange(content().indexOf("Rent")))
            // The table group's Edit table (the Table button, last in the bar, folds into ⋯ to make room).
            awaitDescription("Edit table")
            onNodeWithContentDescription("Edit table").performClick()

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

    @Test
    fun inATableTheBarHasTheTablesActions() =
        app {
            openNote()
            assertEquals(0, onAllNodesWithContentDescription("Insert row below").fetchSemanticsNodes().size)
            val text = onNodeWithContentDescription("Content")
            text.performClick()
            text.performTextInputSelection(TextRange(content().indexOf("Rent")))

            awaitDescription("Insert row below")
            screenshot("table-bar")
            onNodeWithContentDescription("Insert row below").performClick()
            waitUntil("a row", UI_TIMEOUT_MS) { content().contains("| Rent |    900 |\n|      |        |\n| Food |") }

            onNodeWithContentDescription("Centre").performClick()
            waitUntil("centred", UI_TIMEOUT_MS) { content().contains("| :--: | -----: |") }

            onNodeWithContentDescription("Delete column").performClick()
            waitUntil("one column left", UI_TIMEOUT_MS) { content().startsWith("Costs:\n\n| Amount |") }

            // Out of the table, the group goes.
            text.performTextInputSelection(TextRange(content().length))
            waitUntil("gone", UI_TIMEOUT_MS) {
                onAllNodesWithContentDescription("Insert row below").fetchSemanticsNodes().isEmpty()
            }
        }

    @Test
    fun theTextsMenuHasATableSubmenuInATable() =
        app {
            openNote()
            val text = onNodeWithContentDescription("Content")
            text.performClick()
            text.performTextInputSelection(TextRange(content().indexOf("Food")))
            text.performMouseInput { rightClick(Offset(20f, 120f)) }
            awaitText("Cut")
            onNodeWithText("Table").performClick()
            awaitText("Delete row")
            screenshot("table-menu")
            onNodeWithText("Delete row").performClick()

            waitUntil("deleted", UI_TIMEOUT_MS) { !content().contains("Food") || !content().contains("Rent") }
        }

    @Test
    fun pastingASpreadsheetsCellsMakesATable() =
        app {
            openNote()
            val text = onNodeWithContentDescription("Content")
            text.performClick()
            text.performTextInputSelection(TextRange(content().length))
            text.performTextInput("City\tCountry\r\nLisbon\tPortugal\r\n")

            waitUntil("a table", UI_TIMEOUT_MS) {
                content().endsWith("End.\n\n| City   | Country  |\n| ------ | -------- |\n| Lisbon | Portugal |")
            }
        }

    @Test
    fun theTablesMenuOffersCopyAsCsv() =
        app {
            openNote()
            val text = onNodeWithContentDescription("Content")
            text.performClick()
            text.performTextInputSelection(TextRange(content().indexOf("Food")))
            text.performMouseInput { rightClick(Offset(20f, 120f)) }
            awaitText("Cut")
            onNodeWithText("Table").performClick()
            // Not clicked: it would replace what's on this computer's clipboard.
            awaitText("Copy as CSV")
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
        toWrite()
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

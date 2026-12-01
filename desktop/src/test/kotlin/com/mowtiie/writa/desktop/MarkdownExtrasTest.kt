package com.mowtiie.writa.desktop

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Markdown beyond the basics in the formatted note: tables, code blocks, links between notes. */
@OptIn(ExperimentalTestApi::class)
class MarkdownExtrasTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun aTableIsDrawnAsATable() =
        app {
            openPreview("Budget")
            awaitText("After the table.")
            screenshot("markdown-table")
            onAllNodesWithText("Rent", substring = true).onFirst().assertIsDisplayed()
        }

    @Test
    fun codeIsColouredByItsLanguageAndPlainWithoutOne() =
        app {
            openPreview("Snippets")
            awaitText("fun total", substring = true)
            awaitText("just text", substring = true)
            screenshot("markdown-code")
        }

    @Test
    fun aWideTableInANarrowWindow() =
        app(width = 520) {
            openPreview("Trips")
            awaitText("After the wide table.")
            screenshot("markdown-table-wide")
        }

    @Test
    fun theTableButtonInsertsAStarterTableWithItsFirstCellSelected() =
        app {
            onAllNodesWithText("Budget").onFirst().performClick()
            awaitText("Saved")
            onNodeWithContentDescription("Content").performClick()
            onNodeWithContentDescription("Table").performClick()

            waitUntil("inserted", UI_TIMEOUT_MS) { contentText().contains("| Column 1 | Column 2 |") }
            onNodeWithContentDescription("Content").performTextInput("Item")
            waitUntil("typed over", UI_TIMEOUT_MS) { contentText().contains("| Item | Column 2 |") }
        }

    private fun ComposeUiTest.contentText(): String =
        onNodeWithContentDescription("Content")
            .fetchSemanticsNode()
            .config[SemanticsProperties.EditableText]
            .text

    private fun ComposeUiTest.openPreview(title: String) {
        onAllNodesWithText(title).onFirst().performClick()
        awaitText("Saved")
        onNodeWithText("Preview").performClick()
    }

    private fun ComposeUiTest.awaitText(
        text: String,
        substring: Boolean = false,
    ) = waitUntil("\"$text\" shows", UI_TIMEOUT_MS) {
        onAllNodesWithText(text, substring).fetchSemanticsNodes().isNotEmpty()
    }

    private fun app(
        width: Int = 1400,
        checks: ComposeUiTest.() -> Unit,
    ) = runApp(
        folder.root,
        width = width,
        seed = {
            noteRepository.create(
                "Budget",
                "Monthly costs:\n\n| Item | Amount | Note |\n|---|---:|---|\n| Rent | 900 | due on the 1st |\n" +
                    "| Food | 300 | |\n\nAfter the table.\n\n```kotlin\nfun total(a: Int, b: Int) = a + b // sum\n```\n",
                emptyList(),
                pinned = false,
            )
            noteRepository.create(
                "Snippets",
                "Kotlin:\n\n```kotlin\n// Adds two numbers\nfun total(a: Int, b: Int): Int = a + b * 2 // \"sum\"\n" +
                    "val name = \"Writa\"\n```\n\nNo language:\n\n```\njust text, if (not) code\n```\n",
                emptyList(),
                pinned = false,
            )
            noteRepository.create(
                "Trips",
                "| City | Country | Dates | Hotel | Budget | Notes |\n|---|---|---|---|---|---|\n" +
                    "| Lisbon | Portugal | 12-19 May | Casa do Rio, Alfama | 1,200 EUR | Tram 28 tickets, fado |\n" +
                    "| Porto | Portugal | 20-23 May | Ribeira Guest House | 600 EUR | Port tasting |\n\n" +
                    "After the wide table.\n",
                emptyList(),
                pinned = false,
            )
        },
        checks = checks,
    )
}

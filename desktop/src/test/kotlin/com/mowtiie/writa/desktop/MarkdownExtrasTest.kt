package com.mowtiie.writa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import org.junit.Assert.assertEquals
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
    fun everyElementIsSetApart() =
        app {
            openPreview("Everything")
            awaitText("Three days in Kyoto")
            screenshot("markdown-elements")
        }

    @Test
    fun aNoteLinkShowsAsALink() =
        app {
            openPreview("Plans")
            awaitText("Packing list", substring = true)
            screenshot("markdown-note-link")
            // Only the code keeps its brackets; the note card shows the titles too.
            assertEquals(1, onAllNodesWithText("[[", substring = true).fetchSemanticsNodes().size)
            awaitText("First see Packing list, then Somewhere new.", substring = true)
        }

    @Test
    fun aClickOnALinkOpensTheNoteAndOneToNoNoteOffersToCreateIt() =
        app {
            openPreview("Plans")
            awaitText("Packing list", substring = true)

            clickWords("Packing list")
            toWrite("Packing list")

            openPreview("Plans")
            awaitText("Somewhere new", substring = true)
            clickWords("Somewhere new")
            awaitText("No note called \u201cSomewhere new\u201d")
            screenshot("markdown-note-link-missing")
            onNodeWithText("Create").performClick()

            toWrite("Somewhere new")
        }

    /** Clicks [words] where they are drawn in the formatted note's paragraph (a link is no node of its own). */
    private fun ComposeUiTest.clickWords(words: String) {
        // The formatted paragraph, not the note's card: its links keep their invisible markers.
        val paragraph = onNode(hasText("​$words", substring = true))
        val layouts = mutableListOf<TextLayoutResult>()
        paragraph
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(layouts)
        val layout = layouts.first()
        val at = layout.layoutInput.text.indexOf(words) + 1
        val box = layout.getBoundingBox(at)
        paragraph.performMouseInput { click(box.center) }
    }

    private fun ComposeUiTest.titleIs(title: String): Boolean =
        onAllNodesWithContentDescription("Title")
            .fetchSemanticsNodes()
            .any { title == it.config.getOrElseNullable(SemanticsProperties.EditableText) { null }?.text }

    @Test
    fun typingALinkSuggestsTitlesAndEnterCompletesIt() =
        app {
            onAllNodesWithText("Plans").onFirst().performClick()
            awaitText("Saved")
            toWrite()
            val text = onNodeWithContentDescription("Content")
            text.performClick()
            text.performTextInputSelection(TextRange(contentText().length))
            val before = onAllNodesWithText("Packing list").fetchSemanticsNodes().size // the list's card

            text.performTextInput("\n[[pac")

            waitUntil("suggested", UI_TIMEOUT_MS) {
                onAllNodesWithText("Packing list").fetchSemanticsNodes().size == before + 1
            }
            screenshot("note-link-suggestions")

            text.performKeyInput { pressKey(Key.Enter) }
            waitUntil("completed", UI_TIMEOUT_MS) { contentText().endsWith("\n[[Packing list]]") }
            waitUntil("closed", UI_TIMEOUT_MS) {
                onAllNodesWithText("Packing list").fetchSemanticsNodes().size == before
            }
        }

    @Test
    fun escClosesTheSuggestionsNotTheNote() =
        app {
            onAllNodesWithText("Plans").onFirst().performClick()
            awaitText("Saved")
            toWrite()
            val text = onNodeWithContentDescription("Content")
            text.performClick()
            text.performTextInputSelection(TextRange(contentText().length))
            val before = onAllNodesWithText("Budget").fetchSemanticsNodes().size

            text.performTextInput(" [[")
            waitUntil("suggested", UI_TIMEOUT_MS) { onAllNodesWithText("Budget").fetchSemanticsNodes().size > before }

            text.performKeyInput { pressKey(Key.Escape) }
            waitUntil("closed", UI_TIMEOUT_MS) { onAllNodesWithText("Budget").fetchSemanticsNodes().size == before }
            onNodeWithContentDescription("Content").assertExists() // still editing
            assertEquals(true, contentText().endsWith(" [["))
        }

    @Test
    fun renamingANoteUpdatesTheLinksToItAndSaysSo() =
        app {
            onAllNodesWithText("Packing list").onFirst().performClick()
            awaitText("Saved")
            toWrite()
            onNodeWithContentDescription("Title").performTextReplacement("Packing")
            onNodeWithContentDescription("Save").performClick()

            awaitText("Updated the link in 1 note")
            awaitText("First see Packing, then Somewhere new.", substring = true) // the linking note's card
        }

    @Test
    fun theNotesLinkingHereAreListedUnderTheNoteAndOpenFromThere() =
        app {
            openPreview("Packing list")
            awaitText("Linked from 1 note")
            screenshot("note-backlinks")

            // The row under the note (its only text the title), not the note's card in the list.
            onNode(
                SemanticsMatcher("only the text Plans") {
                    it.config.getOrElseNullable(SemanticsProperties.Text) { null }?.map { t -> t.text } ==
                        listOf("Plans")
                },
            ).performClick()
            toWrite("Plans")
        }

    @Test
    fun aWideTableInANarrowWindow() =
        app(width = 520) {
            openPreview("Trips")
            awaitText("After the wide table.")
            screenshot("markdown-table-wide")
        }

    @Test
    fun theTableButtonAsksTheSizeAndInsertsATableWithItsFirstCellSelected() =
        app {
            onAllNodesWithText("Budget").onFirst().performClick()
            awaitText("Saved")
            toWrite()
            val text = onNodeWithContentDescription("Content")
            text.performClick()
            // Outside the note's table (in one, the button edits it).
            text.performTextInputSelection(TextRange(contentText().length))
            onNodeWithContentDescription("Table").performClick()

            awaitText("Insert table")
            awaitText("3 columns × 2 rows")
            screenshot("table-size")
            onNodeWithContentDescription("More Columns").performClick()
            awaitText("4 columns × 2 rows")
            onNodeWithText("Insert").performClick()

            waitUntil("inserted", UI_TIMEOUT_MS) {
                contentText().contains("| Column 1 | Column 2 | Column 3 | Column 4 |")
            }
            text.performTextInput("Item")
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
                "Plans",
                "First see [[Packing list]], then [[Somewhere new]].\n\n- [ ] book\n\n`[[in code]]` stays.\n",
                emptyList(),
                pinned = false,
            )
            noteRepository.create("Packing list", "- Passport", emptyList(), pinned = false)
            noteRepository.create(
                "Snippets",
                "Kotlin:\n\n```kotlin\n// Adds two numbers\nfun total(a: Int, b: Int): Int = a + b * 2 // \"sum\"\n" +
                    "val name = \"Writa\"\n```\n\nNo language:\n\n```\njust text, if (not) code\n```\n",
                emptyList(),
                pinned = false,
            )
            noteRepository.create(
                "Everything",
                "## Three days in Kyoto\n\nFly in on Friday, with `JR Pass` and [a map](https://example.com).\n\n" +
                    "### Before I go\n\n- [x] Book the ryokan\n- [ ] Pocket Wi-Fi\n\n" +
                    "> Bring cash: many small shops don't take cards.\n\n" +
                    "> [!TIP]\n> Go to Fushimi Inari at sunrise.\n\n" +
                    "## Budget\n\n1. Rail\n2. Food\n   - Lunch\n   - Dinner\n\n" +
                    "```kotlin\nval total = 900 + 300 // yen\n```\n\n" +
                    "| Item | Yen |\n|---|---:|\n| Rail | 900 |\n\n---\n\nLast words.\n",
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

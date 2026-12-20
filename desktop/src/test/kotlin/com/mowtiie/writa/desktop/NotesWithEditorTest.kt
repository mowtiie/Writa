package com.mowtiie.writa.desktop

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.withKeyDown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Year

/**
 * The desktop's notes list with the editor in a pane beside it (or over it, in a narrow window), and the desktop
 * editor: Write / Preview / Split, the save state, and the format bar docked above the text.
 */
@OptIn(ExperimentalTestApi::class)
class NotesWithEditorTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun aWideWindowOpensTheNoteBesideTheList() =
        app(width = 1400) {
            onNodeWithText("Select a note to read or edit it").assertIsDisplayed()

            openNote("Groceries")

            onNodeWithContentDescription("Title").assertTextContains("Groceries")
            onNodeWithText("Saved").assertIsDisplayed()
            onNodeWithText("Holiday plans").assertIsDisplayed() // the list is still there
            screenshot("pane-open")
        }

    @Test
    fun anotherNoteReplacesAnUnchangedOneAtOnce() =
        app(width = 1400) {
            openNote("Groceries")

            onNodeWithText("Holiday plans").performClick()
            toWrite("Holiday plans")
        }

    @Test
    fun unsavedChangesAreAskedAboutBeforeAnotherNoteOpens() =
        app(width = 1400) {
            openNote("Groceries")
            onNodeWithContentDescription("Title").performTextReplacement("Groceries and more")

            onNodeWithText("Holiday plans").performClick()
            awaitText("Discard changes?")
            screenshot("pane-discard")
            onNodeWithText("Keep editing").performClick()
            waitForIdle()
            onNodeWithContentDescription("Title").assertTextContains("Groceries and more")

            onNodeWithText("Holiday plans").performClick()
            awaitText("Discard changes?")
            onNodeWithText("Discard").performClick()
            toWrite("Holiday plans")
        }

    @Test
    fun savingKeepsTheNoteOpenAsSavedAndTheListShowsTheChange() =
        app(width = 1400) {
            openNote("Groceries")
            onNodeWithContentDescription("Title").performTextReplacement("Groceries list")
            awaitDescription("Save") // the Save button, while there is a change to save
            screenshot("editor-unsaved")

            onNodeWithContentDescription("Save").performClick()

            awaitText("Saved")
            awaitText("Groceries list") // in the list as well as the field
            onNodeWithContentDescription("Title").assertTextContains("Groceries list")
        }

    @Test
    fun theAddButtonStartsANewNoteInThePaneThatStaysOpenOnceSaved() =
        app(width = 1400) {
            onNodeWithText("New note").performClick()
            awaitDescription("Title")
            onNodeWithContentDescription("Save").assertIsDisplayed()
            onNodeWithText("Groceries").assertIsDisplayed()

            onNodeWithContentDescription("Title").performTextReplacement("Packing")
            onNodeWithContentDescription("Save").performClick()

            awaitText("Saved")
            awaitText("Packing")
        }

    @Test
    fun aNoteOpensInPreviewAndANewOneInWrite() =
        app(width = 1400) {
            onNodeWithText("Groceries").performClick()
            awaitText("Milk, eggs")
            onNodeWithText("Preview").assertIsOn()
            assertEquals(0, onAllNodesWithContentDescription("Content").fetchSemanticsNodes().size)
            screenshot("opens-in-preview")

            onNodeWithText("New note").performClick()
            awaitDescription("Content")
            onNodeWithText("Write").assertIsOn()
        }

    @Test
    fun aNewNoteWithTextButNoTitleIsSavedWithTheDateAndTime() =
        app(width = 1400) {
            onNodeWithText("New note").performClick()
            awaitDescription("Title")
            onNodeWithContentDescription("Content").performTextReplacement("Call the plumber")
            onNodeWithContentDescription("Save").performClick()

            awaitText("Saved")
            val title =
                onNodeWithContentDescription("Title")
                    .fetchSemanticsNode()
                    .config[SemanticsProperties.EditableText]
                    .text
            // "Dec 2, 2026, 9:41 AM" in this locale: the year, and the time after the last comma.
            assertTrue(title, title.contains(Year.now().toString()) && title.contains(":"))
            screenshot("untitled-saved")
        }

    @Test
    fun theRailsNewNoteGoesToTheNotesFromAnotherPlace() =
        app(width = 1400) {
            onNodeWithText("Archive").performClick()
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { onAllNodesWithText("Groceries").fetchSemanticsNodes().isEmpty() }

            onNodeWithText("New note").performClick()

            awaitDescription("Title")
            awaitText("Groceries") // the notes list, beside the new note
            screenshot("rail-new-note")
        }

    @Test
    fun theIconOnlyRailHasNewNoteToo() =
        app(width = 1000) {
            onNodeWithContentDescription("New note").performClick()
            awaitDescription("Title")
        }

    @Test
    fun narrowWindowsHaveNewNoteOverTheList() =
        app(width = 700) {
            // No rail beside the list: its + is there instead.
            onNodeWithContentDescription("New note").performClick()
            awaitDescription("Title")
        }

    @Test
    fun splitShowsTheTextAndThePreviewSideBySide() =
        app(width = 1400) {
            openNote("Holiday plans")

            onNodeWithText("Split").performClick()
            waitForIdle()

            onNodeWithContentDescription("Content").assertIsDisplayed()
            // The preview renders the note's text too, beside the field.
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
                onAllNodesWithText("Beach, then mountains").fetchSemanticsNodes().size >= 2
            }
            screenshot("editor-split")

            onNodeWithText("Preview").performClick()
            waitForIdle()
            assertEquals(0, onAllNodesWithContentDescription("Content").fetchSemanticsNodes().size)
        }

    @Test
    fun theFormatBarIsAlwaysAboveTheTextAndFormatsItFromTheTitle() =
        app(width = 1400) {
            openNote("Holiday plans")
            // Shown before the text is touched, every group of it in a wide window.
            awaitDescription("Bold")
            for (button in listOf("Undo", "Text style", "Strikethrough", "Numbered list", "Indent", "Quote", "Link")) {
                onNodeWithContentDescription(button).assertIsDisplayed()
            }
            assertEquals(0, onAllNodesWithContentDescription("More formatting").fetchSemanticsNodes().size)
            screenshot("editor-format-bar")

            // From the title, a button formats the text where its cursor was, and the text gets the focus.
            onNodeWithContentDescription("Title").performClick()
            onNodeWithContentDescription("Bold").performClick()

            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText().contains("****") }
            onNodeWithContentDescription("Content").assertIsFocused()

            onNodeWithText("Preview").performClick()
            waitForIdle()
            assertEquals(0, onAllNodesWithContentDescription("Bold").fetchSemanticsNodes().size)
        }

    @Test
    fun aNarrowEditorFoldsTheLastGroupsIntoMore() =
        app(width = 520) {
            openNote("Holiday plans")
            awaitDescription("More formatting")
            onNodeWithContentDescription("Undo").assertIsDisplayed()
            assertEquals(0, onAllNodesWithContentDescription("Link").fetchSemanticsNodes().size)

            onNodeWithContentDescription("More formatting").performClick()
            awaitText("Link")
            onNodeWithText("Ctrl+K").assertIsDisplayed()
            screenshot("editor-format-bar-narrow")

            onNodeWithText("Quote").performClick()
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText().startsWith("> ") }
        }

    @Test
    fun ctrlShiftZRedoesAsTheTooltipSays() =
        app(width = 1400) {
            openNote("Holiday plans")
            onNodeWithContentDescription("Content").performClick()
            onNodeWithContentDescription("Bold").performClick()
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText().contains("****") }

            onNodeWithContentDescription("Content").performKeyInput {
                withKeyDown(Key.CtrlLeft) { pressKey(Key.Z) }
            }
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText() == "Beach, then mountains" }

            onNodeWithContentDescription("Content").performKeyInput {
                withKeyDown(Key.CtrlLeft) { withKeyDown(Key.ShiftLeft) { pressKey(Key.Z) } }
            }
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText().contains("****") }
        }

    @Test
    fun theTextStyleMenuMakesTheLineAHeadingAndShowsIt() =
        app(width = 1400) {
            openNote("Holiday plans")
            onNodeWithContentDescription("Content").performClick()
            onNodeWithContentDescription("Text style").assert(hasStateDescription("Normal text"))

            onNodeWithContentDescription("Text style").performClick()
            awaitText("Heading 2")
            screenshot("editor-text-style")
            onNodeWithText("Heading 2").performClick()

            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText() == "## Beach, then mountains" }
            onNodeWithContentDescription("Text style").assert(hasStateDescription("Heading 2"))
            onNodeWithContentDescription("Content").assertIsFocused()

            onNodeWithContentDescription("Text style").performClick()
            awaitText("Normal text")
            onAllNodesWithText("Normal text").onLast().performClick()
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText() == "Beach, then mountains" }
        }

    @Test
    fun boldIsLitInBoldTextAndAClickThereTakesItOff() =
        app(width = 1400) {
            openNote("Holiday plans")
            onNodeWithContentDescription("Content").performClick()
            onNodeWithContentDescription("Bold").assertIsOff()

            onNodeWithContentDescription("Bold").performClick() // a pair, the cursor between
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText().contains("****") }
            onNodeWithContentDescription("Bold").assertIsOn()
            onNodeWithContentDescription("Bulleted list").assertIsOff()
            screenshot("editor-bold-lit")

            onNodeWithContentDescription("Bold").performClick()
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText() == "Beach, then mountains" }
            onNodeWithContentDescription("Bold").assertIsOff()

            onNodeWithContentDescription("Bulleted list").performClick()
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText().startsWith("- ") }
            onNodeWithContentDescription("Bulleted list").assertIsOn()
        }

    @Test
    fun theFormattingKeysWorkInTheText() =
        app(width = 1400) {
            openNote("Holiday plans")
            val text = onNodeWithContentDescription("Content")
            text.performClick()

            text.performKeyInput { withKeyDown(Key.CtrlLeft) { withKeyDown(Key.ShiftLeft) { pressKey(Key.Eight) } } }
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText() == "- Beach, then mountains" }
            onNodeWithContentDescription("Bulleted list").assertIsOn()

            text.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.RightBracket) } }
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText() == "  - Beach, then mountains" }
            text.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.LeftBracket) } }
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText() == "- Beach, then mountains" }

            text.performKeyInput { withKeyDown(Key.CtrlLeft) { withKeyDown(Key.ShiftLeft) { pressKey(Key.Eight) } } }
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText() == "Beach, then mountains" }

            text.performKeyInput { withKeyDown(Key.CtrlLeft) { withKeyDown(Key.AltLeft) { pressKey(Key.Two) } } }
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText() == "## Beach, then mountains" }
            onNodeWithContentDescription("Text style").assert(hasStateDescription("Heading 2"))
            text.performKeyInput { withKeyDown(Key.CtrlLeft) { withKeyDown(Key.AltLeft) { pressKey(Key.Zero) } } }
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText() == "Beach, then mountains" }

            text.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.E) } }
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText().contains("``") }
            text.performKeyInput { withKeyDown(Key.CtrlLeft) { withKeyDown(Key.ShiftLeft) { pressKey(Key.X) } } }
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText().contains("`~~~~`") }
        }

    @Test
    fun rightClickingTheTextGivesTheTextActionsThenTheFormatting() =
        app(width = 1400) {
            openNote("Holiday plans")
            val text = onNodeWithContentDescription("Content")
            text.performClick()

            text.performMouseInput { rightClick(Offset(12f, 10f)) } // on "Beach", which it selects
            awaitText("Cut")
            for (item in listOf(
                "Copy",
                "Paste",
                "Select all",
                "Bold",
                "Strikethrough",
                "Text style",
                "List",
                "Quote",
            )) {
                onNodeWithText(item).assertIsDisplayed()
            }
            onNodeWithText("Ctrl+Shift+X").assertIsDisplayed()
            screenshot("editor-text-menu")

            onNodeWithText("Bold").performClick()
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText() == "**Beach**, then mountains" }
            assertEquals(0, onAllNodesWithText("Cut").fetchSemanticsNodes().size)

            text.performMouseInput { rightClick(Offset(12f, 10f)) }
            awaitText("Text style")
            onNodeWithText("Text style").performClick()
            awaitText("Heading 2")
            onNodeWithText("Ctrl+Alt+2").assertIsDisplayed()
            screenshot("editor-text-menu-styles")
            onNodeWithText("Heading 2").performClick()

            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText() == "## **Beach**, then mountains" }
            assertEquals(0, onAllNodesWithText("Heading 2").fetchSemanticsNodes().size)
        }

    @Test
    fun theListSubmenuNestsAnItem() =
        app(width = 1400) {
            openNote("Holiday plans")
            val text = onNodeWithContentDescription("Content")
            text.performClick()
            text.performMouseInput { rightClick(Offset(12f, 10f)) }
            onNodeWithText("List").performClick()
            awaitText("Bulleted list")
            onNodeWithText("Bulleted list").performClick()
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText() == "- Beach, then mountains" }

            text.performMouseInput { rightClick(Offset(40f, 10f)) }
            onNodeWithText("List").performClick()
            awaitText("Indent")
            onNodeWithText("Indent").performClick()
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { contentText() == "  - Beach, then mountains" }
        }

    private fun hasStateDescription(text: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text)

    private fun ComposeUiTest.contentText(): String =
        onNodeWithContentDescription("Content")
            .fetchSemanticsNode()
            .config[SemanticsProperties.EditableText]
            .text

    @Test
    fun aNarrowWindowShowsTheNoteInsteadOfTheListAndUpReturns() =
        app(width = 700) {
            openNote("Groceries")
            assertEquals(0, onAllNodesWithText("Holiday plans").fetchSemanticsNodes().size)
            screenshot("pane-narrow")

            onNodeWithContentDescription("Navigate up").performClick()
            awaitText("Holiday plans")
        }

    private fun ComposeUiTest.openNote(title: String) {
        onNodeWithText(title).performClick()
        toWrite(title)
    }

    private fun ComposeUiTest.awaitText(text: String) =
        waitUntil(timeoutMillis = UI_TIMEOUT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.awaitDescription(text: String) =
        waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
            onAllNodesWithContentDescription(text).fetchSemanticsNodes().isNotEmpty()
        }

    private fun ComposeUiTest.titleIs(text: String): Boolean =
        try {
            onNodeWithContentDescription("Title").assertTextContains(text)
            true
        } catch (_: AssertionError) {
            false
        }

    private fun app(
        width: Int,
        checks: ComposeUiTest.() -> Unit,
    ) = runApp(
        folder.root,
        width,
        seed = {
            noteRepository.create("Holiday plans", "Beach, then mountains", emptyList(), pinned = false)
            noteRepository.create("Groceries", "Milk, eggs", emptyList(), pinned = false)
        },
        checks = checks,
    )
}

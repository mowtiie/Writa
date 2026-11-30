package com.mowtiie.writa.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * The desktop's notes list with the editor in a pane beside it (or over it, in a narrow window), and the desktop
 * editor: Write / Preview / Split, the save state, and formatting that floats over the text.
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
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { titleIs("Holiday plans") }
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
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { titleIs("Holiday plans") }
        }

    @Test
    fun savingKeepsTheNoteOpenAsSavedAndTheListShowsTheChange() =
        app(width = 1400) {
            openNote("Groceries")
            onNodeWithContentDescription("Title").performTextReplacement("Groceries list")
            awaitText("Save") // the filled button, while there is a change to save
            screenshot("editor-unsaved")

            onNodeWithText("Save").performClick()

            awaitText("Saved")
            awaitText("Groceries list") // in the list as well as the field
            onNodeWithContentDescription("Title").assertTextContains("Groceries list")
        }

    @Test
    fun theAddButtonStartsANewNoteInThePaneThatStaysOpenOnceSaved() =
        app(width = 1400) {
            onNodeWithText("New note").performClick()
            awaitDescription("Title")
            onNodeWithText("Save").assertIsDisplayed()
            onNodeWithText("Groceries").assertIsDisplayed()

            onNodeWithContentDescription("Title").performTextReplacement("Packing")
            onNodeWithText("Save").performClick()

            awaitText("Saved")
            awaitText("Packing")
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
            onNodeWithContentDescription("Add note").performClick()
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
    fun formattingFloatsOverTheTextWhileItIsEdited() =
        app(width = 1400) {
            openNote("Holiday plans")
            assertEquals(0, onAllNodesWithContentDescription("Bold").fetchSemanticsNodes().size)

            onNodeWithContentDescription("Content").performClick()
            awaitDescription("Bold")

            onNodeWithContentDescription("Italic").assertIsDisplayed()
            onNodeWithContentDescription("Checklist").assertIsDisplayed()
            screenshot("editor-floating-toolbar")
        }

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
        waitUntil(timeoutMillis = UI_TIMEOUT_MS) { titleIs(title) }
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

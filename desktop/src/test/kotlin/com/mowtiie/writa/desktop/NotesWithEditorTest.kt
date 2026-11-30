package com.mowtiie.writa.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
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

/** The desktop's notes list with the editor in a pane beside it (or over it, in a narrow window). */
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

            onNodeWithText("Groceries").performClick()
            awaitText("Edit note")

            onNodeWithContentDescription("Title").assertTextContains("Groceries")
            onNodeWithText("Holiday plans").assertIsDisplayed() // the list is still there
            screenshot("pane-open")
        }

    @Test
    fun anotherNoteReplacesAnUnchangedOneAtOnce() =
        app(width = 1400) {
            onNodeWithText("Groceries").performClick()
            awaitText("Edit note")

            onNodeWithText("Holiday plans").performClick()
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { titleIs("Holiday plans") }
        }

    @Test
    fun unsavedChangesAreAskedAboutBeforeAnotherNoteOpens() =
        app(width = 1400) {
            onNodeWithText("Groceries").performClick()
            awaitText("Edit note")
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
    fun savingEmptiesThePaneAndTheListShowsTheChange() =
        app(width = 1400) {
            onNodeWithText("Groceries").performClick()
            awaitText("Edit note")
            onNodeWithContentDescription("Title").performTextReplacement("Groceries list")

            onNodeWithContentDescription("Save").performClick()

            awaitText("Select a note to read or edit it")
            awaitText("Groceries list")
        }

    @Test
    fun theAddButtonStartsANewNoteInThePane() =
        app(width = 1400) {
            onNodeWithContentDescription("Add note").performClick()
            awaitText("New note")
            onNodeWithText("Groceries").assertIsDisplayed()
        }

    @Test
    fun aNarrowWindowShowsTheNoteInsteadOfTheListAndUpReturns() =
        app(width = 700) {
            onNodeWithText("Groceries").performClick()
            awaitText("Edit note")
            assertEquals(0, onAllNodesWithText("Holiday plans").fetchSemanticsNodes().size)
            screenshot("pane-narrow")

            onNodeWithContentDescription("Navigate up").performClick()
            awaitText("Holiday plans")
        }

    private fun ComposeUiTest.awaitText(text: String) =
        waitUntil(timeoutMillis = UI_TIMEOUT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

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

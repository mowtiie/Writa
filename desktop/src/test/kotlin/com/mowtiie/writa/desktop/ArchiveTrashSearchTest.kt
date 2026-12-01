package com.mowtiie.writa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.withKeyDown
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Archive and Trash on the desktop: the notes list's header, with its search field and sort. */
@OptIn(ExperimentalTestApi::class)
class ArchiveTrashSearchTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun theArchiveHasTheNotesHeaderAndCtrlFSearchesIt() =
        app {
            onAllNodesWithText("Archive").onFirst().performClick()
            awaitText("Old plans")
            onNodeWithContentDescription("Search notes").assertIsDisplayed()
            onNodeWithContentDescription("Sort").assertIsDisplayed()
            screenshot("archive-header")

            onNodeWithText("Old plans").requestFocus()
            onAllNodes(isRoot()).onFirst().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.F) } }
            // Into the header's field, where it is: no search bar of its own.
            waitUntil("the field has the focus", UI_TIMEOUT_MS) { searchFocused() }
            onNodeWithContentDescription("Search notes").performTextInput("receipt")

            waitUntil("only the match shows", UI_TIMEOUT_MS) {
                onAllNodesWithText("Old plans").fetchSemanticsNodes().isEmpty()
            }
            onNodeWithText("Old receipt").assertIsDisplayed()
        }

    private fun ComposeUiTest.searchFocused() =
        onAllNodes(hasContentDescription("Search notes") and isFocused()).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun theTrashHasTheNotesHeaderWithItsMenuBesideSort() =
        app {
            onAllNodesWithText("Trash").onFirst().performClick()
            awaitText("Torn page")
            onNodeWithContentDescription("Search notes").assertIsDisplayed()
            onNodeWithContentDescription("Sort").assertIsDisplayed()
            onNodeWithContentDescription("More options").assertIsDisplayed()
            screenshot("trash-header")

            onNodeWithContentDescription("Sort").performClick()
            onNodeWithText("Title (A-Z)").performClick()
            waitForIdle()
        }

    private fun ComposeUiTest.awaitText(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.awaitDescription(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) {
            onAllNodesWithContentDescription(text).fetchSemanticsNodes().isNotEmpty()
        }

    private fun app(checks: ComposeUiTest.() -> Unit) =
        runApp(
            folder.root,
            width = 1400,
            seed = {
                val plans = noteRepository.create("Old plans", "Q3", emptyList(), pinned = false)
                val receipt = noteRepository.create("Old receipt", "Coffee", emptyList(), pinned = false)
                noteRepository.setArchived(listOf(plans.id, receipt.id), true)
                val torn = noteRepository.create("Torn page", "Scraps", emptyList(), pinned = false)
                noteRepository.moveToTrash(listOf(torn.id))
            },
            checks = checks,
        )
}

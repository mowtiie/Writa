package com.mowtiie.writa.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The open note highlighted in the list, and the archive opening its notes in the pane. */
@OptIn(ExperimentalTestApi::class)
class PaneExtrasTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun theOpenNoteIsHighlightedInTheList() =
        app {
            assertEquals(0, highlighted("Groceries"))

            openNote("Groceries")
            assertEquals(1, highlighted("Groceries"))
            screenshot("pane-highlight")

            openNote("Holiday plans")
            assertEquals(0, highlighted("Groceries"))
            assertEquals(1, highlighted("Holiday plans"))
        }

    @Test
    fun theArchiveOpensItsNotesBesideTheList() =
        app {
            onNodeWithText("Archive").performClick()
            awaitText("Old letters")

            openNote("Old letters")

            onAllNodesWithText("Old letters")[0].assertIsDisplayed() // still listed beside the editor
            assertEquals(1, highlighted("Old letters"))
        }

    @Test
    fun unarchivingFromThePaneEmptiesItAndTheNoteLeavesTheArchive() =
        app {
            onNodeWithText("Archive").performClick()
            awaitText("Old letters")
            openNote("Old letters")

            onNodeWithContentDescription("More options").performClick()
            awaitText("Unarchive")
            onNodeWithText("Unarchive").performClick()

            awaitText("Select a note to read or edit it")
            waitUntil("the note leaves the archive", UI_TIMEOUT_MS) {
                onAllNodesWithText("Old letters").fetchSemanticsNodes().isEmpty()
            }
        }

    /** How many list items with [title] are highlighted (selected for screen readers). */
    private fun ComposeUiTest.highlighted(title: String) =
        onAllNodes(hasText(title) and isSelected(), useUnmergedTree = false).fetchSemanticsNodes().size

    private fun ComposeUiTest.openNote(title: String) {
        onAllNodesWithText(title)[0].performClick()
        waitUntil("$title opens", UI_TIMEOUT_MS) {
            try {
                onNodeWithContentDescription("Title").assertTextContains(title)
                true
            } catch (_: AssertionError) {
                false
            }
        }
    }

    private fun ComposeUiTest.awaitText(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun app(checks: ComposeUiTest.() -> Unit) =
        runApp(
            folder.root,
            width = 1400,
            seed = {
                noteRepository.create("Holiday plans", "Beach, then mountains", emptyList(), pinned = false)
                noteRepository.create("Groceries", "Milk, eggs", emptyList(), pinned = false)
                val old = noteRepository.create("Old letters", "From 2019", emptyList(), pinned = false)
                noteRepository.setArchived(listOf(old.id), true)
            },
            checks = checks,
        )
}

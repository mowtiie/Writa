package com.mowtiie.writa.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The desktop's trash: laid out as Notes and Archive are, with a trashed note shown read only beside the list. */
@OptIn(ExperimentalTestApi::class)
class TrashTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun theTrashListSitsInItsPaneWithAHintBesideIt() =
        app {
            openTrash()

            onNodeWithText("Select a note to read it. Restore it to edit it").assertIsDisplayed()
            val row = onNodeWithText("Old receipt").getBoundsInRoot()
            assertTrue("the row is ${row.width} wide", row.width <= 360.dp)
        }

    @Test
    fun aTrashedNoteOpensReadOnlyAndRestoreTakesItOut() =
        app {
            openTrash()

            onNodeWithText("Old receipt").performClick()
            awaitText("This note is in the trash. Restore it to edit it.")
            // Its title and text, read only: no field to type in.
            assertEquals(2, onAllNodesWithText("Old receipt").fetchSemanticsNodes().size)
            awaitText("Coffee, 4.50")
            assertEquals(0, onAllNodesWithText("Title").fetchSemanticsNodes().size)
            screenshot("trash-preview")

            onNodeWithText("Restore").performClick()

            waitUntil(
                timeoutMillis = UI_TIMEOUT_MS,
            ) { onAllNodesWithText("Old receipt").fetchSemanticsNodes().isEmpty() }
            awaitText("Select a note to read it. Restore it to edit it")
            onNodeWithText("Draft letter").assertIsDisplayed()
        }

    @Test
    fun deleteForeverAsksFirst() =
        app {
            openTrash()
            onNodeWithText("Draft letter").performClick()
            awaitText("This note is in the trash. Restore it to edit it.")

            onAllNodesWithText("Delete forever").onFirst().performClick()
            awaitText("Cancel")
            onAllNodesWithText("Delete forever").onLast().performClick() // the dialog's

            waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
                onAllNodesWithText("Draft letter").fetchSemanticsNodes().isEmpty()
            }
            onNodeWithText("Old receipt").assertIsDisplayed()
        }

    private fun ComposeUiTest.openTrash() {
        onAllNodesWithText("Trash").onFirst().performClick()
        awaitText("Old receipt")
    }

    private fun ComposeUiTest.awaitText(text: String) =
        waitUntil(timeoutMillis = UI_TIMEOUT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun app(checks: ComposeUiTest.() -> Unit) =
        runApp(
            folder.root,
            width = 1400,
            seed = {
                val receipt = noteRepository.create("Old receipt", "Coffee, 4.50", emptyList(), pinned = false)
                val letter = noteRepository.create("Draft letter", "Dear Sam", emptyList(), pinned = false)
                noteRepository.create("Groceries", "Milk, eggs", emptyList(), pinned = false)
                noteRepository.moveToTrash(listOf(receipt.id, letter.id))
            },
            checks = checks,
        )
}

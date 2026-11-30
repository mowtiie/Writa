package com.mowtiie.writa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.withKeyDown
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The desktop's right-click menus: on notes (the list, the archive) and on tags. */
@OptIn(ExperimentalTestApi::class)
class RightClickTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun aNoteOffersPinArchiveAndMoveToTrash() =
        app {
            rightClick("Beta")

            awaitText("Pin")
            awaitText("Move to trash")
            // "Archive" is the rail's label too; the menu adds a second one.
            assertEquals(2, onAllNodesWithText("Archive").fetchSemanticsNodes().size)
            screenshot("menu-note")

            onNodeWithText("Pin").performClick()
            awaitText("Pinned")
        }

    @Test
    fun theMenuKeyAndShiftF10OpenTheFocusedNotesMenu() =
        app {
            onAllNodesWithText("Beta").onLast().requestFocus()
            onAllNodesWithText("Beta").onLast().performKeyInput { pressKey(Key.Menu) }
            awaitText("Move to trash")

            // Offscreen, keys reach only what has the focus; in the app the menu takes it as it opens.
            onNodeWithText("Move to trash").requestFocus()
            onNodeWithText("Move to trash").performKeyInput { pressKey(Key.Escape) }
            waitUntil("the menu closes", UI_TIMEOUT_MS) {
                onAllNodesWithText("Move to trash").fetchSemanticsNodes().isEmpty()
            }

            onAllNodesWithText("Beta").onLast().requestFocus()
            onAllNodesWithText("Beta").onLast().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.F10) } }
            awaitText("Move to trash")
        }

    @Test
    fun aTagsMenuOpensFromTheKeyboardToo() =
        app {
            onNodeWithText("Tags").performClick()
            awaitText("home")
            onNodeWithText("home").requestFocus()

            onNodeWithText("home").performKeyInput { pressKey(Key.Menu) }

            awaitText("Rename")
        }

    @Test
    fun moveToTrashFromTheMenuTakesTheNoteOutOfTheList() =
        app {
            rightClick("Beta")
            awaitText("Move to trash")

            onNodeWithText("Move to trash").performClick()

            waitUntil("Beta leaves the list", UI_TIMEOUT_MS) {
                onAllNodesWithText("Beta").fetchSemanticsNodes().isEmpty()
            }
        }

    @Test
    fun anArchivedNoteOffersTheArchivesActions() =
        app {
            onNodeWithText("Archive").performClick()
            awaitText("Old")

            rightClick("Old")

            awaitText("Unarchive")
            onAllNodesWithText("Move to trash").onLast().performClick()
            awaitText("Move to trash?") // asked first, as from the selection bar
        }

    @Test
    fun aTagOffersRenameAndDelete() =
        app {
            onNodeWithText("Tags").performClick()
            awaitText("home")

            rightClick("home")

            awaitText("Delete")
            screenshot("menu-tag-rename")
            onNodeWithText("Rename").performClick()
            awaitText("Name") // the tag's name, a field beside the list
        }

    private fun ComposeUiTest.rightClick(text: String) {
        onAllNodesWithText(text).onLast().performMouseInput { rightClick() }
        waitForIdle()
    }

    private fun ComposeUiTest.awaitText(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun app(checks: ComposeUiTest.() -> Unit) =
        runApp(
            folder.root,
            width = 1400,
            seed = {
                noteRepository.create("Alpha", "About Alpha", listOf("home"), pinned = false)
                noteRepository.create("Beta", "About Beta", emptyList(), pinned = false)
                val old = noteRepository.create("Old", "Put away", emptyList(), pinned = false)
                noteRepository.setArchived(listOf(old.id), true)
            },
            checks = checks,
        )
}

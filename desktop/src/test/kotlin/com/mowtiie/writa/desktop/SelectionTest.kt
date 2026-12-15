package com.mowtiie.writa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.withKeyDown
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Selecting notes with the desktop's mouse and keys: Ctrl+click, Shift+click, Ctrl+A, Delete. */
@OptIn(ExperimentalTestApi::class)
class SelectionTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun ctrlClickSelectsANoteWithoutOpeningIt() =
        app {
            withKey(Key.CtrlLeft) { clickNote("Beta") }

            awaitSelected("1 selected")
            onNodeWithText("Select a note to read or edit it").assertIsDisplayed()

            withKey(Key.CtrlLeft) { clickNote("Beta") }
            waitUntil(
                timeoutMillis = UI_TIMEOUT_MS,
            ) { onAllNodesWithContentDescription("1 selected").fetchSemanticsNodes().isEmpty() }
        }

    @Test
    fun escClearsTheSelection() =
        app {
            withKey(Key.CtrlLeft) { clickNote("Beta") }
            awaitSelected("1 selected")
            onNodeWithContentDescription("Clear selection").requestFocus()

            window().performKeyInput { pressKey(Key.Escape) }

            waitUntil("the selection ends", UI_TIMEOUT_MS) {
                onAllNodesWithContentDescription("1 selected").fetchSemanticsNodes().isEmpty()
            }
        }

    @Test
    fun shiftClickSelectsEveryNoteBetween() =
        app {
            withKey(Key.CtrlLeft) { clickNote("Alpha") }
            withKey(Key.ShiftLeft) { clickNote("Gamma") }

            awaitSelected("3 selected")
            screenshot("selection-range")
        }

    @Test
    fun ctrlAThenDeleteMovesEveryNoteToTheTrash() =
        app {
            // Not the search field: Ctrl+A there selects its text, as in any text field.
            onNodeWithContentDescription("Sort").requestFocus()

            window().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.A) } }
            awaitSelected("3 selected")
            // The selection bar replaced the focused Sort button. In the app the window takes keys when nothing has
            // focus; offscreen there is no window, so focus the bar, as tabbing would.
            onNodeWithContentDescription("Clear selection").requestFocus()

            window().performKeyInput { pressKey(Key.Delete) }
            awaitText("No notes yet. Click New note or press Ctrl+N to add one")
        }

    @Test
    fun ctrlAInATextFieldSelectsItsTextNotTheNotes() =
        app {
            clickNote("Alpha")
            toWrite("Alpha")
            onNodeWithContentDescription("Title").requestFocus()

            window().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.A) } }
            waitForIdle()

            assertEquals(0, onAllNodesWithContentDescription("3 selected").fetchSemanticsNodes().size)
        }

    @Test
    fun deleteInTheArchiveAsksBeforeMovingToTheTrash() =
        app(archived = true) {
            onNodeWithText("Archive").performClick()
            awaitText("Alpha")
            withKey(Key.CtrlLeft) { clickNote("Alpha") }
            awaitSelected("1 selected")

            window().performKeyInput { pressKey(Key.Delete) }

            awaitText("Move to trash?")
        }

    // The window's own root: a focused button's tooltip is a root of its own.
    private fun ComposeUiTest.window() = onAllNodes(isRoot()).onFirst()

    /** Runs [block] with [key] held, as a click with Ctrl or Shift. */
    private fun ComposeUiTest.withKey(
        key: Key,
        block: () -> Unit,
    ) {
        window().performKeyInput { keyDown(key) }
        block()
        window().performKeyInput { keyUp(key) }
    }

    private fun ComposeUiTest.clickNote(title: String) {
        onNodeWithText(title).performMouseInput { click() }
        waitForIdle()
    }

    private fun ComposeUiTest.awaitSelected(description: String) =
        waitUntil("\"$description\" shows", UI_TIMEOUT_MS) {
            onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty()
        }

    private fun ComposeUiTest.awaitText(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun app(
        archived: Boolean = false,
        checks: ComposeUiTest.() -> Unit,
    ) = runApp(
        folder.root,
        width = 1400,
        seed = {
            for (title in listOf("Gamma", "Beta", "Alpha")) {
                val note = noteRepository.create(title, "About $title", emptyList(), pinned = false)
                if (archived) noteRepository.setArchived(listOf(note.id), true)
            }
        },
        checks = checks,
    )
}

package com.mowtiie.writa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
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
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextRange
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The desktop's keyboard shortcuts, sent as real key presses through the window's content. */
@OptIn(ExperimentalTestApi::class)
class ShortcutsTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun ctrlNStartsANewNoteBesideTheList() =
        app {
            onNodeWithContentDescription("Search notes").requestFocus()

            ctrl(Key.N)

            awaitDescription("Title")
            onNodeWithText("Save").assertIsDisplayed()
            onNodeWithText("Groceries").assertIsDisplayed()
        }

    @Test
    fun ctrlNFromAnotherPlaceGoesToTheNotesWithANewNote() =
        app {
            onAllNodesWithText("Archive").onFirst().performClick()
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { onAllNodesWithText("Groceries").fetchSemanticsNodes().isEmpty() }
            onNodeWithText("New note").requestFocus()

            ctrl(Key.N)

            awaitDescription("Title")
            awaitText("Groceries") // the notes list, beside the new note
        }

    @Test
    fun ctrlFGoesIntoTheSearchFieldAndEscClearsAndLeavesIt() =
        app {
            onNodeWithText("New note").requestFocus()

            ctrl(Key.F)
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { searchFocused() }
            onNodeWithContentDescription("Search notes").performTextInput("milk")
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
                onAllNodesWithContentDescription("Clear search").fetchSemanticsNodes().isNotEmpty()
            }

            press(Key.Escape)
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
                onAllNodesWithContentDescription("Clear search").fetchSemanticsNodes().isEmpty() && !searchFocused()
            }
        }

    private fun ComposeUiTest.searchFocused() =
        onAllNodes(hasContentDescription("Search notes") and isFocused()).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun ctrlSSavesWhileTypingAndEscClosesTheNote() =
        app {
            openNote("Groceries")
            onNodeWithContentDescription("Title").performTextReplacement("Groceries list")

            ctrl(Key.S)
            awaitText("Saved")
            awaitText("Groceries list")

            press(Key.Escape)
            awaitText("Select a note to read or edit it")
        }

    @Test
    fun ctrlBIAndKFormatTheSelectedText() =
        app {
            openNote("Groceries")
            val text = onNodeWithContentDescription("Content")
            text.performClick()

            text.performTextInputSelection(TextRange(0, 4)) // "Milk"
            ctrl(Key.B)
            waitForIdle()
            text.assertTextContains("**Milk**", substring = true)

            text.performTextInputSelection(TextRange(10, 14)) // "eggs", after "**Milk**, "
            ctrl(Key.I)
            waitForIdle()
            text.assertTextContains("_eggs_", substring = true)

            text.performTextInputSelection(TextRange(2, 6)) // "Milk" again, inside the bold
            ctrl(Key.K)
            waitForIdle()
            text.assertTextContains("[Milk](", substring = true)
        }

    @Test
    fun escWithUnsavedChangesAsksFirst() =
        app {
            openNote("Groceries")
            onNodeWithContentDescription("Title").performTextReplacement("Groceries and more")

            press(Key.Escape)

            awaitText("Discard changes?")
            onNodeWithText("Keep editing").performClick()
            waitForIdle()
            onNodeWithContentDescription("Title").assertTextContains("Groceries and more")
        }

    // The window's own root: a focused button's tooltip is a root of its own.
    private fun ComposeUiTest.window() = onAllNodes(isRoot()).onFirst()

    private fun ComposeUiTest.ctrl(key: Key) = window().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(key) } }

    private fun ComposeUiTest.press(key: Key) = window().performKeyInput { pressKey(key) }

    private fun ComposeUiTest.openNote(title: String) {
        onNodeWithText(title).performClick()
        waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
            try {
                onNodeWithContentDescription("Title").assertTextContains(title)
                true
            } catch (_: AssertionError) {
                false
            }
        }
        onNodeWithContentDescription("Title").requestFocus()
    }

    private fun ComposeUiTest.awaitText(text: String) =
        waitUntil(timeoutMillis = UI_TIMEOUT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.awaitDescription(text: String) =
        waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
            onAllNodesWithContentDescription(text).fetchSemanticsNodes().isNotEmpty()
        }

    private fun app(checks: ComposeUiTest.() -> Unit) =
        runApp(
            folder.root,
            width = 1400,
            seed = {
                noteRepository.create("Holiday plans", "Beach, then mountains", emptyList(), pinned = false)
                noteRepository.create("Groceries", "Milk, eggs", emptyList(), pinned = false)
            },
            checks = checks,
        )
}

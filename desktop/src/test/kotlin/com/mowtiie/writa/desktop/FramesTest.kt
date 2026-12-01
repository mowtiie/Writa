package com.mowtiie.writa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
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
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextRange
import com.mowtiie.writa.core.ui.WindowTitle
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** What step 4e added to match the Figma frames. */
@OptIn(ExperimentalTestApi::class)
class FramesTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    // ---------------------------- shortcuts ----------------------------

    @Test
    fun ctrlShiftPCyclesWritePreviewSplit() =
        app {
            openNote("Groceries")
            onNodeWithContentDescription("Title").requestFocus()

            keys(Key.P, shift = true)
            waitUntil("Preview", UI_TIMEOUT_MS) { count("Content") == 0 }
            // Preview clears the focus; the window takes keys then, but offscreen there is no window.
            onNodeWithText("Write").requestFocus()

            keys(Key.P, shift = true)
            waitUntil("Split", UI_TIMEOUT_MS) { count("Content") == 1 }
        }

    @Test
    fun ctrlNumbersAndCommaGoToThePlaces() =
        app {
            focusSearchField()

            keys(Key.Two)
            awaitText("Old letters") // the archive
            // The focused search field went with the list; offscreen there is no window to take keys.
            onAllNodesWithText("Notes").onFirst().requestFocus()

            keys(Key.Comma)
            awaitText("Appearance") // the settings
        }

    @Test
    fun ctrlSlashListsEveryShortcut() =
        app {
            focusSearchField()

            keys(Key.Slash)

            awaitText("Keyboard shortcuts")
            onNodeWithText("Ctrl+Shift+P").assertIsDisplayed()
            screenshot("frames-shortcuts")
        }

    // ---------------------------- the list ----------------------------

    @Test
    fun theHeaderHasASearchFieldThatOpensTheSearchAndNewNoteIsInTheRail() =
        app {
            // One New note, the rail's; no + over the list.
            assertEquals(1, onAllNodesWithText("New note").fetchSemanticsNodes().size)
            assertEquals(0, onAllNodesWithContentDescription("Add note").fetchSemanticsNodes().size)

            // The field is typed in where it is: the list filters, and Esc clears it and leaves it.
            onNodeWithContentDescription("Search notes").performClick()
            onNodeWithContentDescription("Search notes").assertIsFocused()
            onNodeWithContentDescription("Search notes").performTextInput("groc")
            awaitDescription("Clear search")
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
                onAllNodesWithText("Holiday plans").fetchSemanticsNodes().isEmpty()
            }
            assertEquals(0, onAllNodesWithContentDescription("Close search").fetchSemanticsNodes().size)
            screenshot("frames-search")

            onNodeWithContentDescription("Search notes").performKeyInput { pressKey(Key.Escape) }
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
                onAllNodesWithText("Holiday plans").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithContentDescription("Search notes").assertIsNotFocused()
        }

    @Test
    fun hoveringANoteShowsNoButtonsOrSwipe() =
        app {
            // The right-click menu is the desktop's one way to a note's actions.
            onAllNodesWithText("Holiday plans").onFirst().performMouseInput { enter(center) }
            waitForIdle()
            assertEquals(0, count("Pin"))

            onAllNodesWithText("Holiday plans").onFirst().performTouchInput { swipeLeft() }
            waitForIdle()
            assertEquals(0, count("Pin"))
            assertEquals(0, count("Move to trash"))
            screenshot("frames-hover")
        }

    @Test
    fun theMenuOffersOpenAndCopyAndActsOnTheWholeSelection() =
        app {
            onAllNodesWithText("Groceries").onLast().performMouseInput { rightClick() }
            awaitText("Open")
            awaitText("Copy text")
            onNodeWithText("Open").performClick()
            waitUntil("Groceries opens", UI_TIMEOUT_MS) { titleIs("Groceries") }
            onNodeWithContentDescription("Navigate up").performClick()

            withKey(Key.CtrlLeft) { onAllNodesWithText("Groceries").onLast().performMouseInput { click() } }
            withKey(Key.CtrlLeft) { onAllNodesWithText("Holiday plans").onLast().performMouseInput { click() } }
            awaitText("2 selected")
            awaitText("Ctrl+click adds a note · Shift+click selects a range")

            onAllNodesWithText("Holiday plans").onLast().performMouseInput { rightClick() }
            awaitText("Pin 2 notes")
            onNodeWithText("Copy text (one note only)").assertIsNotEnabled()
            screenshot("frames-menu-selection")
        }

    // ---------------------------- the editor ----------------------------

    @Test
    fun theEditorShowsTagChipsAndAStatusLine() =
        app {
            openNote("Groceries")

            // On the chip, on the note in the list beside it, and in the list's tag filter.
            assertEquals(3, onAllNodesWithText("#home").fetchSemanticsNodes().size)
            onNodeWithText("Tag").assertIsDisplayed()
            // When it was edited, then its words and characters; no fixed labels or tips.
            onNodeWithText("Edited just now").assertIsDisplayed()
            onNodeWithText("2 words · 10 characters").assertIsDisplayed()
            assertEquals(0, onAllNodesWithText("Markdown").fetchSemanticsNodes().size)
            assertEquals(0, onAllNodesWithText("Ctrl+/ shows all shortcuts").fetchSemanticsNodes().size)
            screenshot("frames-editor")

            // A selection is counted against the whole.
            onNodeWithContentDescription("Content").performTextInputSelection(TextRange(0, 4)) // "Milk"
            awaitText("1 of 2 words · 4 of 10 characters")

            // The keyboard button shows the shortcuts, as Ctrl+/ does.
            onNodeWithContentDescription("Keyboard shortcuts (Ctrl+/)").performClick()
            awaitText("Keyboard shortcuts")
            onNodeWithText("Close").performClick()

            onNodeWithText("Tag").performClick()
            awaitDescription("Add a tag") // the field, in place under the title
        }

    @Test
    fun theWindowTitleNamesTheOpenNote() {
        val title = WindowTitle()
        app(title) {
            assertEquals("Writa", title.text("Writa"))

            openNote("Groceries")
            assertEquals("Groceries — Writa", title.text("Writa"))

            onNodeWithContentDescription("Navigate up").performClick()
            waitUntil("the title goes back", UI_TIMEOUT_MS) { title.text("Writa") == "Writa" }
        }
    }

    // ---------------------------- helpers ----------------------------

    private fun ComposeUiTest.window() = onAllNodes(isRoot()).onFirst()

    private fun ComposeUiTest.keys(
        key: Key,
        shift: Boolean = false,
    ) = window().performKeyInput {
        withKeyDown(Key.CtrlLeft) { if (shift) withKeyDown(Key.ShiftLeft) { pressKey(key) } else pressKey(key) }
    }

    private fun ComposeUiTest.withKey(
        key: Key,
        block: () -> Unit,
    ) {
        window().performKeyInput { keyDown(key) }
        block()
        window().performKeyInput { keyUp(key) }
        waitForIdle()
    }

    private fun ComposeUiTest.focusSearchField() = onNodeWithContentDescription("Search notes").requestFocus()

    private fun ComposeUiTest.count(description: String) =
        onAllNodesWithContentDescription(description).fetchSemanticsNodes().size

    private fun ComposeUiTest.openNote(title: String) {
        onAllNodesWithText(title).onLast().performClick()
        waitUntil("$title opens", UI_TIMEOUT_MS) { titleIs(title) }
    }

    private fun ComposeUiTest.titleIs(text: String): Boolean =
        try {
            onNodeWithContentDescription("Title").assertTextContains(text)
            true
        } catch (_: AssertionError) {
            false
        }

    private fun ComposeUiTest.awaitText(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.awaitDescription(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) { count(text) > 0 }

    private fun app(
        title: WindowTitle = WindowTitle(),
        checks: ComposeUiTest.() -> Unit,
    ) = runApp(
        folder.root,
        width = 1400,
        windowTitle = title,
        seed = {
            noteRepository.create("Holiday plans", "Beach, then mountains", emptyList(), pinned = false)
            noteRepository.create("Groceries", "Milk, eggs", listOf("home"), pinned = false)
            val old = noteRepository.create("Old letters", "From 2019", emptyList(), pinned = false)
            noteRepository.setArchived(listOf(old.id), true)
        },
        checks = checks,
    )
}

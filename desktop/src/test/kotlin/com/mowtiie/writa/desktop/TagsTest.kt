package com.mowtiie.writa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Tags on the desktop: the editor's tags page, the Tags screen, a tag view, renaming and deleting. */
@OptIn(ExperimentalTestApi::class)
class TagsTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun aTagTypedUnderTheTitleIsSavedWithTheNote() =
        app {
            openNote("Holiday plans")
            onNodeWithText("Tag").performClick()

            onNodeWithContentDescription("Add a tag").performTextInput("travel,")

            awaitText("#travel") // the chip
            onNodeWithText("Save").performClick()
            waitUntil("the list shows the tag", UI_TIMEOUT_MS) {
                // The chip, the note in the list, and the list's tag filter.
                onAllNodesWithText("#travel").fetchSemanticsNodes().size == 3
            }
        }

    @Test
    fun aTagOnTheTagsPageShowsItsNotesBesideItAndShowInNotesFiltersByIt() =
        app {
            onNodeWithText("Tags").performClick()
            awaitText("home")
            awaitText("Select a tag to see its notes")
            // The tags in their pane, as a list beside the tag picked.
            val row = onNodeWithText("home").getBoundsInRoot()
            assertTrue("the row is ${row.width} wide", row.width <= 360.dp)

            onNodeWithText("home").performClick()

            awaitText("#home") // the tag's title beside the list
            awaitText("Groceries")
            awaitText("1 note")
            assertEquals(0, onAllNodesWithText("Holiday plans").fetchSemanticsNodes().size)
            screenshot("tags")

            onNodeWithText("Show in Notes").performClick()

            // Notes, showing only the tag's notes.
            awaitText("Clear")
            waitUntil("only home's notes", UI_TIMEOUT_MS) {
                onAllNodesWithText("Holiday plans").fetchSemanticsNodes().isEmpty() &&
                    onAllNodesWithText("Groceries").fetchSemanticsNodes().isNotEmpty()
            }
            screenshot("tag-view")
        }

    @Test
    fun aNoteOfTheTagOpensInNotes() =
        app {
            onNodeWithText("Tags").performClick()
            awaitText("home")
            onNodeWithText("home").performClick()
            awaitText("Groceries")

            onAllNodesWithText("Groceries").onLast().performClick()

            waitUntil("the note opens", UI_TIMEOUT_MS) {
                onAllNodesWithText("Saved").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithContentDescription("Title").assertTextContains("Groceries")
        }

    @Test
    fun aTagIsRenamedInPlaceFromItsMenu() =
        app {
            onNodeWithText("Tags").performClick()
            awaitText("home")
            onNodeWithText("home").performMouseInput { rightClick() }
            onNodeWithText("Rename").performClick()

            // The tag's name beside the list becomes a field.
            onNode(nameField()).performTextReplacement("house")
            onNode(nameField()).performImeAction()

            awaitText("#house")
            waitUntil("home is gone", UI_TIMEOUT_MS) { onAllNodesWithText("home").fetchSemanticsNodes().isEmpty() }
        }

    @Test
    fun f2RenamesTheFocusedTagAndEscLeavesItAsItWas() =
        app {
            onNodeWithText("Tags").performClick()
            awaitText("home")
            onNodeWithText("home").requestFocus()

            onNodeWithText("home").performKeyInput { pressKey(Key.F2) }
            awaitText("Name")

            onNode(nameField()).performKeyInput { pressKey(Key.Escape) }
            waitUntil("the field closes", UI_TIMEOUT_MS) {
                onAllNodes(nameField()).fetchSemanticsNodes().isEmpty()
            }
            awaitText("#home")
        }

    @Test
    fun newTagStartsANoteWithItBesideTheTagsNotes() =
        app {
            onNodeWithText("Tags").performClick()
            awaitText("home")

            onNodeWithContentDescription("New tag").performClick()
            awaitText("Start a note")
            onNode(nameField()).performTextInput("reading")
            onNodeWithText("Start a note").performClick()

            // The tag's notes, with the new note open beside them carrying the tag.
            awaitText("#reading")
            awaitDescription("Title")
            waitUntil("the note has the tag", UI_TIMEOUT_MS) {
                onAllNodesWithText("#reading").fetchSemanticsNodes().size == 2 // the view's title and the chip
            }
            screenshot("tags-new-tag")
        }

    @Test
    fun aTagCanBeDeletedFromItsMenuAfterAsking() =
        app {
            onNodeWithText("Tags").performClick()
            awaitText("home")
            onNodeWithText("home").performMouseInput { rightClick() }
            onNodeWithText("Delete").performClick()
            awaitText("Delete #home?")

            onAllNodesWithText("Delete").onLast().performClick()

            awaitText("No tags yet. Add one with New tag, or to a note from its menu.")
        }

    private fun ComposeUiTest.press(key: Key) {
        onAllNodes(isRoot()).onFirst().performKeyInput { pressKey(key) }
        waitForIdle()
    }

    private fun ComposeUiTest.openNote(title: String) {
        onAllNodesWithText(title).onLast().performClick()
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

    private fun ComposeUiTest.awaitDescription(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) {
            onAllNodes(
                androidx.compose.ui.test
                    .hasContentDescription(text),
            ).fetchSemanticsNodes().isNotEmpty()
        }

    private fun app(checks: ComposeUiTest.() -> Unit) =
        runApp(
            folder.root,
            width = 1400,
            seed = {
                noteRepository.create("Holiday plans", "Beach, then mountains", emptyList(), pinned = false)
                noteRepository.create("Groceries", "Milk, eggs", listOf("home"), pinned = false)
            },
            checks = checks,
        )

    /** A text field other than the page's search (the rename in place, the new tag's name). */
    private fun nameField() = hasSetTextAction() and !hasContentDescription("Search tags")
}

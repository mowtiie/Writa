package com.mowtiie.writa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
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

            onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).performTextInput("travel,")
            onNodeWithText("Done").performClick()

            awaitText("#travel") // the chip
            onNodeWithContentDescription("Save").performClick()
            waitUntil("the list shows the tag", UI_TIMEOUT_MS) {
                // The chip, the note in the list, and the list's tag filter.
                onAllNodesWithText("#travel").fetchSemanticsNodes().size == 3
            }
        }

    @Test
    fun aTagOnTheTagsScreenOpensItsNotesAndBackReturnsToTheTags() =
        app {
            onNodeWithText("Tags").performClick()
            awaitText("home")
            // A list of the tags and their counts, with the editor's pane empty beside it.
            awaitText("Select a note to read or edit it")

            onNodeWithText("home").performClick()

            // The tag's notes beside the editor, under its name; not the notes without it.
            awaitText("Groceries")
            assertEquals(0, onAllNodesWithText("Holiday plans").fetchSemanticsNodes().size)
            screenshot("tag-view")

            onNodeWithContentDescription("Navigate up").performClick()
            awaitText("home")
            awaitDescription("New tag")
        }

    @Test
    fun aNoteOfTheTagOpensInNotes() =
        app {
            onNodeWithText("Tags").performClick()
            awaitText("home")
            onNodeWithText("home").performClick()
            awaitText("Groceries")

            onAllNodesWithText("Groceries").onLast().performClick()

            toWrite("Groceries")
        }

    @Test
    fun aTagIsRenamedFromItsMenu() =
        app {
            onNodeWithText("Tags").performClick()
            awaitText("home")
            onNodeWithText("home").performMouseInput { rightClick() }
            onNodeWithText("Rename").performClick()

            awaitText("Rename tag")
            onNode(nameField()).performTextReplacement("house")
            onAllNodesWithText("Rename").onLast().performClick()

            awaitText("house")
            waitUntil("home is gone", UI_TIMEOUT_MS) { onAllNodesWithText("home").fetchSemanticsNodes().isEmpty() }
        }

    @Test
    fun f2AsksToRenameTheFocusedTagAndCancelLeavesItAsItWas() =
        app {
            onNodeWithText("Tags").performClick()
            awaitText("home")
            onNodeWithText("home").requestFocus()

            onNodeWithText("home").performKeyInput { pressKey(Key.F2) }
            awaitText("Rename tag")

            onNodeWithText("Cancel").performClick()
            waitUntil("the dialog closes", UI_TIMEOUT_MS) {
                onAllNodesWithText("Rename tag").fetchSemanticsNodes().isEmpty()
            }
            awaitText("home")
        }

    @Test
    fun aTagViewsMenuRenamesTheTagAndShowsItsNewName() =
        app {
            onNodeWithText("Tags").performClick()
            awaitText("home")
            onNodeWithText("home").performClick()
            awaitText("Groceries")

            onNodeWithContentDescription("More").performClick()
            onNodeWithText("Rename").performClick()
            awaitText("Rename tag")
            // The tag view has its own search field, so the name is the one that is neither search.
            onNode(nameField() and !hasContentDescription("Search notes")).performTextReplacement("house")
            onAllNodesWithText("Rename").onLast().performClick()

            // The view follows the tag to its new name.
            awaitText("#house")
            waitUntil("home is gone", UI_TIMEOUT_MS) { onAllNodesWithText("home").fetchSemanticsNodes().isEmpty() }
            awaitText("Groceries")
        }

    @Test
    fun aTagViewsMenuDeletesTheTagAndGoesBackToTheTags() =
        app {
            onNodeWithText("Tags").performClick()
            awaitText("home")
            onNodeWithText("home").performClick()
            awaitText("Groceries")

            onNodeWithContentDescription("More").performClick()
            onNodeWithText("Delete").performClick()
            awaitText("Delete #home?")
            onAllNodesWithText("Delete").onLast().performClick()

            awaitText("No tags yet. Add one with New tag, or to a note from its menu.")
        }

    @Test
    fun newTagMakesATagWithNoNoteInTheList() =
        app {
            onNodeWithText("Tags").performClick()
            awaitText("home")

            onNodeWithContentDescription("New tag").performClick()
            awaitText("Create")
            onNode(nameField()).performTextInput("reading")
            onNodeWithText("Create").performClick()

            // It is in the list at once, with no note, and no note was started.
            awaitText("reading")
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
        toWrite(title)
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

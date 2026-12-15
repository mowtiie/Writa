package com.mowtiie.writa.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.rightClick
import com.mowtiie.writa.feature.notebooks.NewNotebook
import com.mowtiie.writa.feature.notes.Note
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Notebooks on the desktop: the rail's tree, making one, and a notebook's view. */
@OptIn(ExperimentalTestApi::class)
class NotebooksTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun theRailListsTheNotebooksAndOpensAndClosesABranch() =
        app {
            awaitText("Notebooks")
            awaitText("Work")
            waitForIdle()
            // Closed: what is inside is not listed.
            check(onAllNodesWithText("Projects").fetchSemanticsNodes().isEmpty())

            onNodeWithContentDescription("Open Work").performClick()
            awaitText("Projects")

            onNodeWithContentDescription("Close Work").performClick()
            waitUntil("the branch closes", UI_TIMEOUT_MS) {
                onAllNodesWithText("Projects").fetchSemanticsNodes().isEmpty()
            }
        }

    @Test
    fun aNotebooksViewShowsItsNotebooksThenItsOwnNotes() =
        app {
            awaitText("Work")
            onAllNodesWithText("Work").onFirst().performClick()

            // Its notebook as a row, and the note filed directly in it; not the note in the notebook inside.
            awaitText("Projects")
            awaitText("Filed in Work")
            check(onAllNodesWithText("Filed in Projects").fetchSemanticsNodes().isEmpty())
            check(onAllNodesWithText("Loose note").fetchSemanticsNodes().isEmpty())
            screenshot("notebook-view")

            // A row opens the notebook inside.
            onAllNodesWithText("Projects").onFirst().performClick()
            awaitText("Filed in Projects")
        }

    @Test
    fun newNotebookMakesAnEmptyOneInTheRail() =
        app {
            awaitText("Notebooks")
            onNodeWithContentDescription("New notebook").performClick()
            awaitText("Create")
            onNode(hasSetTextAction() and !hasContentDescription("Search notes")).performTextInput("Reading")
            onNodeWithText("Create").performClick()

            awaitText("Reading")
        }

    @Test
    fun aNoteIsMovedToANotebookFromItsRightClickMenu() =
        app {
            awaitText("Loose note")
            onNodeWithText("Loose note").performMouseInput { rightClick() }
            awaitText("Move to notebook…")
            onNodeWithText("Move to notebook…").performClick()

            // The picker: the dialog's own rows, after the rail's.
            awaitText("No notebook")
            onAllNodesWithText("Work").onLast().performClick()

            // It is in the notebook's view now.
            waitUntil("the picker closes", UI_TIMEOUT_MS) {
                onAllNodesWithText("No notebook").fetchSemanticsNodes().isEmpty()
            }
            onAllNodesWithText("Work").onFirst().performClick()
            awaitText("Filed in Work")
            awaitText("Loose note")
        }

    @Test
    fun aNoteIsFiledFromTheNotebookLineInItsEditor() =
        app {
            awaitText("Loose note")
            onNodeWithText("Loose note").performClick()
            toWrite("Loose note")

            // The quiet line above the title; it says where the note is.
            awaitText("No notebook")
            onNodeWithText("No notebook").performClick()
            awaitText("Notebook")
            onAllNodesWithText("Work").onLast().performClick()
            waitUntil("the line shows the notebook", UI_TIMEOUT_MS) {
                onAllNodesWithText("No notebook").fetchSemanticsNodes().isEmpty()
            }
            onNodeWithText("Save").performClick()

            onAllNodesWithText("Work").onFirst().performClick()
            awaitText("Loose note")
        }

    @Test
    fun newNoteInANotebooksViewIsFiledThere() =
        app {
            awaitText("Work")
            onAllNodesWithText("Work").onFirst().performClick()
            awaitText("Filed in Work")

            onNodeWithText("New note").performClick()
            awaitDescription("Title")
            onNode(hasContentDescription("Title")).performTextInput("Made in Work")
            onNodeWithText("Save").performClick()

            // Listed in the notebook, and the editor's line names it.
            awaitText("Made in Work")
        }

    private fun ComposeUiTest.awaitDescription(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) {
            onAllNodes(hasContentDescription(text)).fetchSemanticsNodes().isNotEmpty()
        }

    private fun ComposeUiTest.awaitText(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun app(checks: ComposeUiTest.() -> Unit) =
        runApp(
            folder.root,
            width = 1400,
            seed = {
                val work = (notebookRepository.create("Work", null) as NewNotebook.Created).id
                val projects = (notebookRepository.create("Projects", work) as NewNotebook.Created).id
                noteRepository.create("Filed in Work", "a", emptyList(), pinned = false).let { fileIn(it, work) }
                noteRepository
                    .create(
                        "Filed in Projects",
                        "b",
                        emptyList(),
                        pinned = false,
                    ).let { fileIn(it, projects) }
                noteRepository.create("Loose note", "c", emptyList(), pinned = false)
            },
            checks = checks,
        )

    private suspend fun com.mowtiie.writa.desktop.DesktopContainer.fileIn(
        note: Note,
        notebook: String,
    ) {
        noteRepository.save(note.copy(notebookId = notebook))
    }
}

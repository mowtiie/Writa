package com.mowtiie.writa.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
            onNodeWithText("Work").performClick()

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

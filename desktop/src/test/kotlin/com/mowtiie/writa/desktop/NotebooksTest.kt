package com.mowtiie.writa.desktop

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.withKeyDown
import com.mowtiie.writa.feature.notebooks.NewNotebook
import com.mowtiie.writa.feature.notes.Note
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
    fun aClosedNotebookCountsTheNotesInsideItToo() =
        app {
            awaitText("Work")
            // Work holds one note and Projects, inside it, another: closed, Work says 2; open, only its own 1.
            waitUntil(
                "the rolled-up count",
                UI_TIMEOUT_MS,
            ) { onAllNodesWithText("2").fetchSemanticsNodes().isNotEmpty() }
            onNodeWithContentDescription("Open Work").performClick()
            awaitText("Projects")
            waitUntil("its own count", UI_TIMEOUT_MS) { onAllNodesWithText("2").fetchSemanticsNodes().isEmpty() }
        }

    @Test
    fun tappingANotebookOpensItsViewAndItsBranch() =
        app {
            awaitText("Work")
            check(onAllNodesWithText("Projects").fetchSemanticsNodes().isEmpty())
            onAllNodesWithText("Work").onFirst().performClick()
            // One tap: the view, and the notebook inside it shown in the tree.
            awaitText("Filed in Work")
            onNodeWithContentDescription("Close Work").assertExists()
        }

    @Test
    fun aNotebookInsideAnotherNamesItsPathAboveItsTitle() =
        app {
            awaitText("Work")
            onAllNodesWithText("Work").onFirst().performClick()
            awaitText("Projects")
            onAllNodesWithText("Projects").onFirst().performClick()
            awaitText("Filed in Projects")
            // The notebooks above it, as a breadcrumb with a separator.
            awaitText("›")
            screenshot("notebook-breadcrumb")
        }

    @Test
    fun ctrlPSearchesTheNotebooksAndOpensTheOneChosen() =
        app {
            awaitText("Work")
            // A click first, so the window has the keyboard's focus.
            onAllNodesWithText("Home").onFirst().performClick()
            onAllNodes(isRoot()).onFirst().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.P) } }
            awaitText("Go to notebook")
            // Not open in the tree yet: only a search finds Projects, with the notebook it sits in above it.
            onNode(hasSetTextAction() and !hasContentDescription("Search notes")).performTextInput("proj")
            awaitText("Projects")
            onAllNodesWithText("Projects").onLast().performClick()

            // Its view opens, and the sidebar keeps it among the recent notebooks.
            awaitText("Filed in Projects")
            awaitText("Recent")
        }

    @Test
    fun aPinnedNotebookIsListedAboveTheTree() =
        app {
            awaitText("Work")
            onAllNodesWithText("Home").onFirst().performMouseInput { rightClick() }
            awaitText("Pin")
            onNodeWithText("Pin").performClick()
            awaitText("Pinned")
            // Listed twice now: pinned, and in the tree.
            waitUntil("both rows", UI_TIMEOUT_MS) { onAllNodesWithText("Home").fetchSemanticsNodes().size == 2 }
            screenshot("sidebar-pinned")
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

    @Test
    fun aNotebookIsRenamedFromItsRightClickMenu() =
        app {
            awaitText("Work")
            onAllNodesWithText("Work").onFirst().performMouseInput { rightClick() }
            awaitText("Rename")
            onNodeWithText("Rename").performClick()

            awaitText("Rename notebook")
            onNode(hasSetTextAction() and !hasContentDescription("Search notes")).performTextReplacement("Job")
            onAllNodesWithText("Rename").onLast().performClick()

            awaitText("Job")
            waitUntil("the old name goes", UI_TIMEOUT_MS) { onAllNodesWithText("Work").fetchSemanticsNodes().isEmpty() }
        }

    @Test
    fun renamingToANameInUseAsksToMerge() =
        app {
            awaitText("Work")
            onAllNodesWithText("Work").onFirst().performMouseInput { rightClick() }
            awaitText("Rename")
            onNodeWithText("Rename").performClick()
            awaitText("Rename notebook")
            onNode(hasSetTextAction() and !hasContentDescription("Search notes")).performTextReplacement("home")
            onAllNodesWithText("Rename").onLast().performClick()

            awaitText("Merge notebooks?")
            onNodeWithText("Merge").performClick()

            // Work went into Home: it is gone from the top level, and Home has notebooks inside now.
            waitUntil("Work is gone", UI_TIMEOUT_MS) { onAllNodesWithText("Work").fetchSemanticsNodes().isEmpty() }
            awaitDescription("Open Home")
        }

    @Test
    fun aNotebookIsMovedInsideAnotherFromItsMenu() =
        app {
            awaitText("Work")
            onAllNodesWithText("Work").onFirst().performMouseInput { rightClick() }
            awaitText("Move to…")
            onNodeWithText("Move to…").performClick()

            awaitText("Move notebook")
            awaitText("Top level")
            onAllNodesWithText("Home").onLast().performClick()

            // Home has a notebook inside it now, so it can be opened; Work is no longer at the top.
            awaitDescription("Open Home")
        }

    @Test
    fun deletingANotebookWithNotesAsksWhatBecomesOfThemAndMovesThemUp() =
        app {
            awaitText("Work")
            onAllNodesWithText("Work").onFirst().performMouseInput { rightClick() }
            awaitText("Delete")
            onNodeWithText("Delete").performClick()

            awaitText("Delete “Work”?")
            // Chosen to begin with: its notes and its notebook go up a level.
            awaitText("Move its notes and 1 notebook up a level")
            awaitText("Put its notes in the trash")
            onAllNodesWithText("Delete").onLast().performClick()

            waitUntil("Work is gone", UI_TIMEOUT_MS) { onAllNodesWithText("Work").fetchSemanticsNodes().isEmpty() }
            // Its notebook is at the top level now, and its note is still in Notes.
            awaitText("Projects")
            awaitText("Filed in Work")
        }

    // ---------------------------- dragging with the mouse ----------------------------

    @Test
    fun aNotebookDraggedOntoAnotherGoesInsideIt() =
        appWith { container ->
            awaitText("Home")
            drag("Home", onto = { centreOf("Work") })

            awaitParent(container, "Home", ofName = "Work")
        }

    @Test
    fun aNotebookDroppedOnTheStripAtTheFootGoesToTheTopLevel() =
        appWith { container ->
            onNodeWithContentDescription("Open Work").performClick()
            awaitText("Projects")

            drag("Projects", onto = { centreOf("Top level") }, shot = "notebook-dragging")

            awaitParent(container, "Projects", ofName = null)
        }

    @Test
    fun notesDraggedFromTheListOntoANotebookAreFiledInIt() =
        appWith { container ->
            awaitText("Loose note")
            drag("Loose note", onto = { centreOf("Home") })

            waitUntil("the note is filed in Home", UI_TIMEOUT_MS) {
                runBlocking {
                    val home =
                        container.notebookRepository
                            .observeNotebooks()
                            .first()
                            .first { it.name == "Home" }
                            .id
                    container.noteRepository
                        .observeActive()
                        .first()
                        .first { it.title == "Loose note" }
                        .notebookId ==
                        home
                }
            }
        }

    private fun ComposeUiTest.centreOf(text: String): Offset =
        onAllNodesWithText(text)
            .onFirst()
            .fetchSemanticsNode()
            .boundsInRoot.center

    /** Drags what shows as [text] with the mouse to where [onto] says once the drag has begun. */
    private fun ComposeUiTest.drag(
        text: String,
        onto: ComposeUiTest.() -> Offset,
        shot: String? = null,
    ) {
        val start = centreOf(text)
        val root = onAllNodes(isRoot()).onFirst()
        root.performMouseInput {
            moveTo(start)
            press()
            moveTo(start + Offset(0f, 40f))
        }
        waitForIdle()
        val end = onto()
        root.performMouseInput { moveTo(end) }
        waitForIdle()
        if (shot != null) screenshot(shot)
        root.performMouseInput { release() }
    }

    /** Waits until the notebook [name] is inside the notebook named [ofName] (the top level for null). */
    private fun ComposeUiTest.awaitParent(
        container: DesktopContainer,
        name: String,
        ofName: String?,
    ) = waitUntil("$name is inside ${ofName ?: "the top level"}", UI_TIMEOUT_MS) {
        runBlocking {
            val all = container.notebookRepository.observeNotebooks().first()
            val parent = all.first { it.name == name }.parentId
            parent == ofName?.let { wanted -> all.first { it.name == wanted }.id }
        }
    }

    private fun appWith(checks: ComposeUiTest.(DesktopContainer) -> Unit) =
        runAppWith(
            folder.root,
            width = 1400,
            seed = {
                val work = (notebookRepository.create("Work", null) as NewNotebook.Created).id
                notebookRepository.create("Projects", work)
                notebookRepository.create("Home", null)
                noteRepository.create("Loose note", "c", emptyList(), pinned = false)
            },
            checks = checks,
        )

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
                notebookRepository.create("Home", null)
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

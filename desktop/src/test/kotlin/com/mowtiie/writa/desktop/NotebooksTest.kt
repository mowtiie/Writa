package com.mowtiie.writa.desktop

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.rightClick
import com.mowtiie.writa.feature.notebooks.NewNotebook
import com.mowtiie.writa.feature.notes.Note
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.test.assertTrue

/** Notebooks on the desktop: the Notebooks screen's tree, making and editing one, and a notebook's notes. */
@OptIn(ExperimentalTestApi::class)
class NotebooksTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun theNotebooksScreenListsTheTreeAndOpensAndClosesABranch() =
        notebooks {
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
            screenshot("notebooks-screen")
        }

    @Test
    fun aNotebookCountsTheNotesInsideItTooWhetherOpenOrClosed() =
        notebooks {
            awaitText("Work")
            // Work holds one note and Projects, inside it, another: Work says 2, closed or open.
            awaitText("2")
            onNodeWithContentDescription("Open Work").performClick()
            awaitText("Projects")
            awaitText("2")
            // Projects holds one, Home none.
            awaitText("1")
            awaitText("0")
        }

    @Test
    fun tappingANotebookShowsItsOwnNotesAndBackReturnsToTheTree() =
        notebooks {
            awaitText("Work")
            onAllNodesWithText("Work").onFirst().performClick()

            // The note filed directly in it; not the note in the notebook inside, and no row for that notebook.
            awaitText("Filed in Work")
            check(onAllNodesWithText("Filed in Projects").fetchSemanticsNodes().isEmpty())
            check(onAllNodesWithText("Loose note").fetchSemanticsNodes().isEmpty())
            check(onAllNodesWithText("Projects").fetchSemanticsNodes().isEmpty())
            screenshot("notebook-view")

            onNodeWithContentDescription("Navigate up").performClick()
            awaitText("Home")
            awaitDescription("New notebook")
        }

    @Test
    fun aNotebookInsideAnotherNamesItsPathAboveItsTitle() =
        notebooks {
            awaitText("Work")
            onNodeWithContentDescription("Open Work").performClick()
            awaitText("Projects")
            onAllNodesWithText("Projects").onFirst().performClick()
            awaitText("Filed in Projects")
            // The notebooks above it, as a breadcrumb with a separator.
            awaitText("›")
            screenshot("notebook-breadcrumb")
        }

    @Test
    fun newNotebookMakesOneOnTheScreenWithItsOptionalDescription() =
        appWith { container ->
            goToNotebooks()
            awaitDescription("New notebook")
            onNodeWithContentDescription("New notebook").performClick()
            awaitText("Create")
            val fields = onAllNodes(hasSetTextAction() and !hasContentDescription("Search notebooks"))
            fields[0].performTextInput("Reading")
            fields[1].performTextInput("Books and long reads")
            onNodeWithText("Create").performClick()

            awaitText("Reading")
            waitUntil("the description is kept", UI_TIMEOUT_MS) {
                runBlocking {
                    container.notebookRepository
                        .observeNotebooks()
                        .first()
                        .any { it.name == "Reading" && it.description == "Books and long reads" }
                }
            }
        }

    @Test
    fun searchingFindsANotebookInsideAnotherWithItsPath() =
        notebooks {
            awaitText("Work")
            onNode(hasSetTextAction() and hasContentDescription("Search notebooks")).performTextInput("proj")

            // Projects, with the notebook above it; Home is not listed.
            awaitText("Projects")
            awaitText("Work")
            waitUntil("Home is filtered out", UI_TIMEOUT_MS) {
                onAllNodesWithText("Home").fetchSemanticsNodes().isEmpty()
            }
        }

    @Test
    fun aPinnedNotebookComesFirstAndSortingByNotesPutsTheFullestFirst() =
        notebooks {
            awaitText("Home")
            // By name: Home, then Work.
            check(top("Home") < top("Work"))

            onNodeWithContentDescription("Sort").performClick()
            awaitText("Most notes")
            onNodeWithText("Most notes").performClick()
            waitUntil("Work first", UI_TIMEOUT_MS) { top("Work") < top("Home") }

            onNodeWithText("Home").performMouseInput { rightClick() }
            awaitText("Pin")
            onNodeWithText("Pin").performClick()
            waitUntil("Home pinned above Work", UI_TIMEOUT_MS) { top("Home") < top("Work") }
        }

    private fun ComposeUiTest.top(text: String): Float =
        onAllNodesWithText(text)
            .onFirst()
            .fetchSemanticsNode()
            .boundsInRoot.top

    @Test
    fun aNotebookIsEditedFromItsRightClickMenu() =
        appWith { container ->
            goToNotebooks()
            awaitText("Work")
            onAllNodesWithText("Work").onFirst().performMouseInput { rightClick() }
            awaitText("Edit")
            onNodeWithText("Edit").performClick()

            awaitText("Edit notebook")
            val fields = onAllNodes(hasSetTextAction() and !hasContentDescription("Search notebooks"))
            fields[0].performTextReplacement("Job")
            fields[1].performTextInput("Clients and invoices")
            onNodeWithText("Save").performClick()

            awaitText("Job")
            waitUntil("the old name goes", UI_TIMEOUT_MS) { onAllNodesWithText("Work").fetchSemanticsNodes().isEmpty() }
            check(
                runBlocking {
                    container.notebookRepository
                        .observeNotebooks()
                        .first()
                        .any { it.name == "Job" && it.description == "Clients and invoices" }
                },
            )
        }

    @Test
    fun renamingToANameInUseAsksToMerge() =
        notebooks {
            awaitText("Work")
            onAllNodesWithText("Work").onFirst().performMouseInput { rightClick() }
            awaitText("Edit")
            onNodeWithText("Edit").performClick()
            awaitText("Edit notebook")
            onAllNodes(hasSetTextAction() and !hasContentDescription("Search notebooks"))[0]
                .performTextReplacement("home")
            onNodeWithText("Save").performClick()

            awaitText("Merge notebooks?")
            onNodeWithText("Merge").performClick()

            // Work went into Home: it is gone from the top level, and Home has notebooks inside now.
            waitUntil("Work is gone", UI_TIMEOUT_MS) { onAllNodesWithText("Work").fetchSemanticsNodes().isEmpty() }
            awaitDescription("Open Home")
        }

    @Test
    fun aNotebookIsMovedInsideAnotherFromItsMenu() =
        notebooks {
            awaitText("Work")
            onAllNodesWithText("Work").onFirst().performMouseInput { rightClick() }
            awaitText("Move to…")
            onNodeWithText("Move to…").performClick()

            awaitText("Move notebook")
            awaitText("Top level")
            onAllNodesWithText("Home").onLast().performClick()

            // Home has a notebook inside it now, so it can be opened.
            awaitDescription("Open Home")
        }

    @Test
    fun deletingANotebookWithNotesAsksWhatBecomesOfThemAndMovesThemUp() =
        notebooks {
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
            // Its notebook is at the top level now.
            awaitText("Projects")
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
            goToNotebooks()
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
            onNodeWithContentDescription("Save").performClick()

            goToNotebooks()
            onAllNodesWithText("Work").onFirst().performClick()
            awaitText("Loose note")
        }

    @Test
    fun theNotebookSheetHasNoSearchAndANewNotebookButtonThatPicksTheNewOne() =
        app {
            awaitText("Loose note")
            onNodeWithText("Loose note").performClick()
            toWrite("Loose note")

            awaitText("No notebook")
            onNodeWithText("No notebook").performClick()
            awaitText("Notebook")
            // The tree is the way in: no search field, no recent list.
            assertTrue(onAllNodes(hasContentDescription("Search notebooks")).fetchSemanticsNodes().isEmpty())
            assertTrue(onAllNodesWithText("Search notebooks").fetchSemanticsNodes().isEmpty())
            assertTrue(onAllNodesWithText("Recent").fetchSemanticsNodes().isEmpty())

            onNodeWithText("New notebook").performClick()
            awaitText("Create")
            // The editor's own fields are behind the dialog: the one to fill is the one named "Name".
            onNode(hasSetTextAction() and hasText("Name")).performTextInput("Errands")
            onNodeWithText("Create").performClick()

            // The new notebook is picked, and the chip says so.
            waitUntil("the chip shows the new notebook", UI_TIMEOUT_MS) {
                onAllNodesWithText("Errands").fetchSemanticsNodes().isNotEmpty() &&
                    onAllNodesWithText("No notebook").fetchSemanticsNodes().isEmpty()
            }
        }

    @Test
    fun newNoteInANotebooksViewIsFiledThere() =
        notebooks {
            awaitText("Work")
            onAllNodesWithText("Work").onFirst().performClick()
            awaitText("Filed in Work")

            onNodeWithText("New note").performClick()
            awaitDescription("Title")
            onNode(hasContentDescription("Title")).performTextInput("Made in Work")
            onNodeWithContentDescription("Save").performClick()

            // Listed in the notebook, and the editor's line names it.
            awaitText("Made in Work")
        }

    // ---------------------------- dragging with the mouse ----------------------------

    @Test
    fun aNotebookDraggedOntoAnotherGoesInsideIt() =
        appWith { container ->
            goToNotebooks()
            awaitText("Home")
            drag("Home", onto = { centreOf("Work") })

            awaitParent(container, "Home", ofName = "Work")
        }

    @Test
    fun aNotebookDroppedOnTheStripAtTheFootGoesToTheTopLevel() =
        appWith { container ->
            goToNotebooks()
            awaitDescription("Open Work")
            onNodeWithContentDescription("Open Work").performClick()
            awaitText("Projects")

            drag("Projects", onto = { centreOf("Top level") }, shot = "notebook-dragging")

            awaitParent(container, "Projects", ofName = null)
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

    /** The rail's Notebooks, then the screen it opens. */
    private fun ComposeUiTest.goToNotebooks() {
        awaitText("Notebooks")
        onAllNodesWithText("Notebooks").onFirst().performClick()
        awaitDescription("New notebook")
    }

    /** The seeded app, on the Notebooks screen. */
    private fun notebooks(checks: ComposeUiTest.() -> Unit) =
        app {
            goToNotebooks()
            checks()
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

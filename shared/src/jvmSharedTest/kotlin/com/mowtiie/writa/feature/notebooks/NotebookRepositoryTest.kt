package com.mowtiie.writa.feature.notebooks

import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.NotesFixture
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.QueueDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Clock

class NotebookRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var fixture: NotesFixture
    private lateinit var repository: NotebookRepository

    @Before
    fun setUp() {
        fixture = NotesFixture(folder.root).also { it.start() }
        (fixture.server.dispatcher as QueueDispatcher).setFailFast(MockResponse().setResponseCode(503))
        val notes =
            NoteRepository(
                fixture.cache,
                fixture.backend.remote,
                fixture.engine,
                Clock.systemUTC(),
                fixture.ownerSource,
            )
        repository = NotebookRepository(fixture.notebookCache, notes, fixture.engine)
    }

    @After
    fun tearDown() = fixture.close()

    private fun create(
        name: String,
        parent: String? = null,
    ) = runBlocking { repository.create(name, parent) }

    private fun all() = runBlocking { repository.observeNotebooks().first() }

    @Test
    fun aNotebookIsMadeEmptyAndWaitsToUpload() {
        val made = create("  Work  ") as NewNotebook.Created

        val notebook = all().single()
        assertEquals(made.id, notebook.id)
        assertEquals("Work", notebook.name)
        assertTrue(notebook.dirty)
        assertTrue(notebook.createdAt.isNotEmpty())
    }

    @Test
    fun aNameInUseHereIsNotMadeAgainWhateverItsCase() {
        val first = create("Work") as NewNotebook.Created

        assertEquals(NewNotebook.Exists(first.id), create("WORK"))
        assertEquals(1, all().size)
    }

    @Test
    fun theSameNameIsFineInAnotherPlace() {
        val work = create("Work") as NewNotebook.Created

        assertTrue(create("Work", parent = work.id) is NewNotebook.Created)
        assertTrue(create("Ideas") is NewNotebook.Created)
        assertTrue(create("Ideas", parent = work.id) is NewNotebook.Created)
        assertEquals(4, all().size)
    }

    @Test
    fun anEmptyNameIsRefused() {
        assertEquals(NewNotebook.Invalid, create("   "))
        assertTrue(all().isEmpty())
    }

    @Test
    fun theNoteCountsAreOfNotesDirectlyInEachNotebook() {
        val work = (create("Work") as NewNotebook.Created).id
        val inner = (create("Inner", work) as NewNotebook.Created).id
        runBlocking {
            for ((id, notebook) in listOf(1L to work, 2L to work, 3L to inner, 4L to null, 5L to "gone")) {
                fixture.dao.insert(
                    fixture.codec.encode(
                        Note(
                            id,
                            "t$id",
                            "c",
                            emptyList(),
                            false,
                            false,
                            "2026-11-01T10:00:00+00:00",
                            null,
                            null,
                            notebookId = notebook,
                        ),
                        id,
                    ),
                )
            }
        }

        assertEquals(mapOf(work to 2, inner to 1), runBlocking { repository.observeNoteCounts().first() })
    }

    // ---------------------------- renaming, moving, deleting ----------------------------

    private fun id(
        name: String,
        parent: String? = null,
    ) = (create(name, parent) as NewNotebook.Created).id

    private fun file(
        noteId: Long,
        notebook: String?,
        deletedAt: String? = null,
    ) = runBlocking {
        fixture.dao.insert(
            fixture.codec.encode(
                Note(
                    noteId,
                    "t$noteId",
                    "c",
                    emptyList(),
                    false,
                    false,
                    "2026-11-01T10:00:00+00:00",
                    null,
                    deletedAt,
                    notebookId = notebook,
                ),
                noteId,
            ),
        )
    }

    private fun notebookOf(noteId: Long) = runBlocking { fixture.cache.get(noteId)?.notebookId }

    private fun names() = all().map { it.name }.sorted()

    @Test
    fun aDescriptionIsOptionalTrimmedAndKeptThroughRenamingAndEditing() {
        val plain = (create("Plain") as NewNotebook.Created).id
        assertEquals("", all().first { it.id == plain }.description)

        val work =
            (
                runBlocking {
                    repository.create(
                        "Work",
                        null,
                        "  Clients and invoices  ",
                    )
                } as NewNotebook.Created
            ).id
        assertEquals("Clients and invoices", all().first { it.id == work }.description)

        // Renaming without a description leaves it; passing one replaces it, and "" clears it.
        runBlocking { repository.rename(work, "Job") }
        assertEquals("Clients and invoices", all().first { it.id == work }.description)
        runBlocking { repository.rename(work, "Job", description = "Everything for work") }
        assertEquals("Everything for work", all().first { it.id == work }.description)
        // The name alone unchanged, the description alone edited.
        assertEquals(NotebookEdit.Done, runBlocking { repository.rename(work, "Job", description = "") })
        assertEquals("", all().first { it.id == work }.description)
        assertEquals("Job", all().first { it.id == work }.name)
    }

    @Test
    fun renamingChangesTheNameAndAClashAsksFirst() {
        val work = id("Work")
        val home = id("Home")

        assertEquals(NotebookEdit.Done, runBlocking { repository.rename(work, "  Job ") })
        assertEquals(listOf("Home", "Job"), names())

        assertEquals(NotebookEdit.Clash(home, "Home"), runBlocking { repository.rename(work, "HOME") })
        assertEquals(listOf("Home", "Job"), names())
        assertEquals(NotebookEdit.Invalid, runBlocking { repository.rename(work, "   ") })
        // Only its case: not a clash with itself.
        assertEquals(NotebookEdit.Done, runBlocking { repository.rename(work, "JOB") })
        assertEquals(listOf("Home", "JOB"), names())
    }

    @Test
    fun mergingOnRenameMovesNotesAndNotebooksIntoTheOtherOne() {
        val work = id("Work")
        val home = id("Home")
        val projects = id("Projects", work)
        file(1, work)
        file(2, home)

        assertEquals(NotebookEdit.Done, runBlocking { repository.rename(work, "home", merge = true) })

        assertEquals(listOf("Home", "Projects"), names())
        assertEquals(home, all().first { it.id == projects }.parentId)
        assertEquals(home, notebookOf(1))
        assertEquals(home, notebookOf(2))
    }

    @Test
    fun mergeJoinsNotebooksOfTheSameNameBelowToo() {
        val a = id("A")
        val b = id("B")
        val aIdeas = id("Ideas", a)
        val bIdeas = id("Ideas", b)
        val onlyInA = id("Extra", a)
        file(1, aIdeas)
        file(2, bIdeas)

        // A takes B's name: the two become one.
        assertEquals(NotebookEdit.Done, runBlocking { repository.rename(a, "b", merge = true) })

        assertEquals(listOf("B", "Extra", "Ideas"), names())
        assertEquals(bIdeas, notebookOf(1))
        assertEquals(bIdeas, notebookOf(2))
        assertEquals(b, all().first { it.id == onlyInA }.parentId)
    }

    @Test
    fun aNotebookMovesInsideAnotherAndNeverInsideItselfOrWhatIsInsideIt() {
        val work = id("Work")
        val projects = id("Projects", work)
        val writa = id("Writa", projects)
        val home = id("Home")

        assertEquals(NotebookEdit.Done, runBlocking { repository.move(projects, home) })
        assertEquals(home, all().first { it.id == projects }.parentId)
        assertEquals(NotebookEdit.Invalid, runBlocking { repository.move(home, home) })
        assertEquals(NotebookEdit.Invalid, runBlocking { repository.move(home, writa) })
        assertEquals(NotebookEdit.Invalid, runBlocking { repository.move(home, "nope") })
        assertEquals(NotebookEdit.Done, runBlocking { repository.move(writa, null) })
        assertEquals(null, all().first { it.id == writa }.parentId)
    }

    @Test
    fun movingOntoANameThatIsThereAsksToMerge() {
        val work = id("Work")
        val other = id("Ideas", work)
        val mine = id("Ideas")
        file(1, mine)

        assertEquals(NotebookEdit.Clash(other, "Ideas"), runBlocking { repository.move(mine, work) })
        assertEquals(NotebookEdit.Done, runBlocking { repository.move(mine, work, merge = true) })

        assertEquals(other, notebookOf(1))
        assertEquals(listOf("Ideas", "Work"), names())
    }

    @Test
    fun deletingMovesTheNotesAndNotebooksInsideUpALevel() {
        val work = id("Work")
        val projects = id("Projects", work)
        val writa = id("Writa", projects)
        file(1, projects)
        file(2, projects, deletedAt = "2026-11-02T00:00:00Z")
        file(3, writa)

        runBlocking { repository.delete(projects, DeleteMode.MoveUp) }

        assertEquals(listOf("Work", "Writa"), names())
        assertEquals(work, all().first { it.id == writa }.parentId)
        assertEquals(work, notebookOf(1))
        // Also what is in the trash, so it comes back to the right place.
        assertEquals(work, notebookOf(2))
        assertEquals(writa, notebookOf(3))
    }

    @Test
    fun deletingATopLevelNotebookUnfilesItsNotes() {
        val work = id("Work")
        file(1, work)

        runBlocking { repository.delete(work, DeleteMode.MoveUp) }

        assertTrue(all().isEmpty())
        assertEquals(null, notebookOf(1))
        assertEquals(false, runBlocking { fixture.cache.get(1)!!.isTrashed })
    }

    @Test
    fun deletingCanPutTheNotesInTheTrashButNotTheNotebooksInside() {
        val work = id("Work")
        val inner = id("Inner", work)
        file(1, work)
        file(2, inner)

        runBlocking { repository.delete(work, DeleteMode.TrashNotes) }

        assertEquals(listOf("Inner"), names())
        assertTrue(runBlocking { fixture.cache.get(1)!!.isTrashed })
        assertEquals(false, runBlocking { fixture.cache.get(2)!!.isTrashed })
        assertEquals(inner, notebookOf(2))
        assertEquals(null, all().first { it.id == inner }.parentId)
    }

    @Test
    fun aMovedUpNotebookMergesWithOneOfTheSameNameThere() {
        val work = id("Work")
        val projects = id("Projects", work)
        val upIdeas = id("Ideas", projects)
        val topIdeas = id("Ideas", work)
        file(1, upIdeas)

        runBlocking { repository.delete(projects, DeleteMode.MoveUp) }

        assertEquals(listOf("Ideas", "Work"), names())
        assertEquals(topIdeas, notebookOf(1))
    }
}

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
}

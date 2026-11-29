package com.mowtiie.writa.navigation

import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.NotesFixture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.QueueDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.rules.Timeout
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class DrawerViewModelTest {
    @get:Rule
    val folder = TemporaryFolder()

    @get:Rule
    val timeout: Timeout = Timeout.seconds(20)

    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)
    private val clock = Clock.fixed(Instant.parse("2026-11-05T12:00:00Z"), ZoneOffset.UTC)
    private lateinit var fixture: NotesFixture
    private lateinit var repository: NoteRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        fixture = NotesFixture(folder.root.resolve("backend").also { it.mkdirs() }, clock, cacheDispatcher = dispatcher)
        fixture.start()
        (fixture.server.dispatcher as QueueDispatcher).setFailFast(MockResponse().setResponseCode(503))
        repository = NoteRepository(fixture.cache, fixture.backend.remote, fixture.engine, clock, fixture.ownerSource)
    }

    @After
    fun tearDown() {
        fixture.close()
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(): DrawerViewModel {
        val viewModel = DrawerViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(scheduler)) { viewModel.data.collect {} }
        return viewModel
    }

    private suspend fun DrawerViewModel.awaitData(until: (DrawerData) -> Boolean) = data.first(until)

    private fun seed(
        id: Long,
        tags: List<String>,
        archived: Boolean = false,
        deletedAt: String? = null,
    ) = runBlocking {
        val note =
            Note(
                id,
                "t$id",
                "c$id",
                tags,
                false,
                archived,
                "2026-11-01T10:00:00+00:00",
                "2026-11-01T10:00:00+00:00",
                deletedAt,
            )
        fixture.dao.insert(fixture.codec.encode(note, id))
    }

    @Test
    fun theNotesCountLeavesOutArchivedAndTrashedNotes() =
        runTest {
            seed(1, listOf("work"))
            seed(2, emptyList())
            seed(3, listOf("old"), archived = true)
            seed(4, listOf("gone"), deletedAt = "2026-11-02T00:00:00Z")

            assertEquals(2, viewModel().awaitData { it.noteCount > 0 }.noteCount)
        }

    @Test
    fun theNotesCountFollowsArchivingTrashingAndRestoring() =
        runTest {
            seed(1, emptyList())
            seed(2, emptyList())
            val viewModel = viewModel()
            viewModel.awaitData { it.noteCount == 2 }

            repository.setArchived(2, true)
            viewModel.awaitData { it.noteCount == 1 }
            repository.setArchived(2, false)
            repository.moveToTrash(1)
            viewModel.awaitData { it.noteCount == 1 }
            repository.restore(1)

            assertEquals(2, viewModel.awaitData { it.noteCount == 2 }.noteCount)
        }
}

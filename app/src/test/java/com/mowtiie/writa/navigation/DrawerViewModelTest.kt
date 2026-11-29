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
import org.junit.Assert.assertTrue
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

    private fun DrawerData.counts() = tags.map { it.name to it.count }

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
    fun theTagsAreListedMostUsedFirstThenByNameWithTheirCounts() =
        runTest {
            seed(1, listOf("work", "home"))
            seed(2, listOf("Work", "zeta"))
            seed(3, listOf("alpha"))

            val data = viewModel().awaitData { it.tags.isNotEmpty() }

            assertEquals(listOf("work" to 2, "alpha" to 1, "home" to 1, "zeta" to 1), data.counts())
            assertEquals(3, data.noteCount)
        }

    @Test
    fun archivedAndTrashedNotesAreNotCountedAndTheirTagsAreLeftOut() =
        runTest {
            seed(1, listOf("work"))
            seed(2, listOf("old", "work"), archived = true)
            seed(3, listOf("gone"), deletedAt = "2026-11-02T00:00:00Z")

            val data = viewModel().awaitData { it.noteCount > 0 }

            assertEquals(listOf("work" to 1), data.counts())
            assertEquals(1, data.noteCount)
        }

    @Test
    fun countsFollowArchivingTrashingAndRestoring() =
        runTest {
            seed(1, listOf("work"))
            seed(2, listOf("work", "home"))
            val viewModel = viewModel()
            viewModel.awaitData { it.noteCount == 2 }

            repository.setArchived(2, true)
            assertEquals(listOf("work" to 1), viewModel.awaitData { it.noteCount == 1 }.counts())

            repository.setArchived(2, false)
            repository.moveToTrash(1)
            val data = viewModel.awaitData { it.noteCount == 1 && it.tags.size == 2 }
            assertEquals(listOf("home" to 1, "work" to 1), data.counts())

            repository.restore(1)
            assertEquals(listOf("work" to 2, "home" to 1), viewModel.awaitData { it.noteCount == 2 }.counts())
        }

    @Test
    fun countsFollowTagChangesAndPinningChangesNothing() =
        runTest {
            seed(1, listOf("work"))
            seed(2, listOf("home"))
            val viewModel = viewModel()
            viewModel.awaitData { it.noteCount == 2 }

            repository.setPinned(2, true)
            val stored = repository.get(2)!!
            repository.save(stored.copy(tags = listOf("work")))

            val data = viewModel.awaitData { it.tags.size == 1 }
            assertEquals(listOf("work" to 2), data.counts())
            assertEquals(2, data.noteCount)
        }

    @Test
    fun aTagLeavesWithItsLastNote() =
        runTest {
            seed(1, listOf("work"))
            seed(2, listOf("home"))
            val viewModel = viewModel()
            viewModel.awaitData { it.tags.size == 2 }

            repository.moveToTrash(2)

            assertEquals(listOf("work" to 1), viewModel.awaitData { it.tags.size == 1 }.counts())
        }

    @Test
    fun renamingATagShowsUpInTheDrawer() =
        runTest {
            seed(1, listOf("home"))
            seed(2, listOf("home", "work"))
            val viewModel = viewModel()
            viewModel.awaitData { it.tags.size == 2 }

            assertTrue(viewModel.rename("home", "house"))

            assertEquals(
                listOf("house" to 2, "work" to 1),
                viewModel.awaitData { d -> d.tags.any { it.name == "house" } }.counts(),
            )
        }

    @Test
    fun deletingATagTakesItOutOfTheDrawerAndKeepsTheNotes() =
        runTest {
            seed(1, listOf("home"))
            seed(2, listOf("work"))
            val viewModel = viewModel()
            viewModel.awaitData { it.tags.size == 2 }

            assertTrue(viewModel.delete("home"))

            val data = viewModel.awaitData { it.tags.size == 1 }
            assertEquals(listOf("work" to 1), data.counts())
            assertEquals(2, data.noteCount)
        }
}

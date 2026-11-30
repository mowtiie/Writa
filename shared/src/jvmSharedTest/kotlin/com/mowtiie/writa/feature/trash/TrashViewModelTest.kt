package com.mowtiie.writa.feature.trash

import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.core.datastore.testPreferences
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.NotesFixture
import com.mowtiie.writa.feature.notes.Sort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.QueueDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.rules.Timeout
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class TrashViewModelTest {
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

    /** The settings, kept for the test: the sort is a setting. */
    private var settings: SettingsStore? = null

    private fun TestScope.settings(): SettingsStore =
        settings ?: SettingsStore(testPreferences(backgroundScope, File(folder.root, "settings.preferences_pb")))
            .also { settings = it }

    private fun TestScope.viewModel(): TrashViewModel =
        TrashViewModel(
            repository,
            settings(),
        ).also { backgroundScope.launch(UnconfinedTestDispatcher(scheduler)) { it.state.collect {} } }

    private fun seed(
        id: Long,
        deletedAt: String? = "2026-11-02T00:00:00Z",
    ) = runBlocking {
        val note = Note(id, "t$id", "c$id", emptyList(), false, false, "2026-11-01T10:00:00+00:00", null, deletedAt)
        fixture.dao.insert(fixture.codec.encode(note, id))
    }

    private suspend fun TrashViewModel.loaded() = state.first { it.isLoaded }

    @Test
    fun theStateIsNotLoadedUntilTheNotesHaveBeenRead() =
        runTest {
            seed(1)
            val viewModel = viewModel()

            assertFalse(viewModel.state.value.isLoaded)
            assertEquals(listOf(1L), viewModel.loaded().notes.map { it.id })
        }

    @Test
    fun theMostRecentlyTrashedNoteIsFirst() =
        runTest {
            seed(1, deletedAt = "2026-11-02T00:00:00Z")
            seed(2, deletedAt = "2026-11-04T00:00:00Z")
            seed(3, deletedAt = "2026-11-03T00:00:00Z")
            seed(4, deletedAt = null)

            assertEquals(listOf(2L, 3L, 1L), viewModel().loaded().notes.map { it.id })
        }

    @Test
    fun oldestFirstShowsTheLongestTrashedFirst() =
        runTest {
            seed(1, deletedAt = "2026-11-02T00:00:00Z")
            seed(2, deletedAt = "2026-11-04T00:00:00Z")
            seed(3, deletedAt = "2026-11-03T00:00:00Z")
            val viewModel = viewModel()
            viewModel.loaded()

            viewModel.searchActions.onSortSelected(Sort.OLDEST)

            assertEquals(
                listOf(1L, 3L, 2L),
                viewModel.state
                    .first { it.search.sort == Sort.OLDEST }
                    .notes
                    .map { it.id },
            )
        }

    @Test
    fun theSearchKeepsTheTrashedNotesThatMatch() =
        runTest {
            seed(1)
            seed(2)
            val viewModel = viewModel()
            viewModel.loaded()

            viewModel.searchActions.onOpen()
            viewModel.searchActions.onChange("c1")

            val searched = viewModel.state.first { it.search.search == "c1" }
            assertEquals(listOf(1L), searched.notes.map { it.id })
            assertEquals(2, searched.total)
        }

    @Test
    fun restoringBringsTheNotesBackToTheMainList() =
        runTest {
            seed(1)
            seed(2)
            seed(3)
            val viewModel = viewModel()
            viewModel.loaded()

            viewModel.onRestore(listOf(1L, 3L))
            advanceUntilIdle()

            assertEquals(
                listOf(2L),
                viewModel.state.value.notes
                    .map { it.id },
            )
            assertEquals(
                listOf(1L, 3L),
                repository
                    .observeActive()
                    .first()
                    .map { it.id }
                    .sorted(),
            )
        }

    @Test
    fun deletingForeverRemovesOnlyThoseNotes() =
        runTest {
            seed(1)
            seed(2)
            seed(3)
            val viewModel = viewModel()
            viewModel.loaded()

            viewModel.onDeleteForever(listOf(1L, 2L))
            advanceUntilIdle()

            assertEquals(
                listOf(3L),
                viewModel.state.value.notes
                    .map { it.id },
            )
            assertFalse(viewModel.state.value.actionFailed)
        }

    @Test
    fun emptyingTheTrashRemovesEveryNoteInIt() =
        runTest {
            seed(1)
            seed(2)
            seed(3, deletedAt = null)
            val viewModel = viewModel()
            viewModel.loaded()

            viewModel.onEmptyTrash()
            advanceUntilIdle()

            assertTrue(
                viewModel.state.value.notes
                    .isEmpty(),
            )
            assertEquals(listOf(3L), repository.observeActive().first().map { it.id })
        }

    @Test
    fun aChangeThatCannotBeMadeIsReportedUntilItIsShown() =
        runTest {
            val viewModel = viewModel()
            viewModel.loaded()

            viewModel.onRestore(listOf(99L))
            advanceUntilIdle()

            assertTrue(viewModel.state.value.actionFailed)

            viewModel.onMessageShown()
            advanceUntilIdle()

            assertFalse(viewModel.state.value.actionFailed)
        }
}

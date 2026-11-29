package com.mowtiie.writa.feature.tags

import androidx.lifecycle.SavedStateHandle
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.core.datastore.testPreferences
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
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class TagsViewModelTest {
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

    private lateinit var settings: SettingsStore

    private fun TestScope.viewModel(saved: SavedStateHandle = SavedStateHandle()): TagsViewModel {
        if (!::settings.isInitialized) {
            settings = SettingsStore(testPreferences(backgroundScope, File(folder.root, "settings.preferences_pb")))
        }
        val viewModel = TagsViewModel(saved, repository, settings)
        backgroundScope.launch(UnconfinedTestDispatcher(scheduler)) { viewModel.state.collect {} }
        return viewModel
    }

    private suspend fun TagsViewModel.awaitTags(until: (List<TagSummary>) -> Boolean) =
        state.first { it.isLoaded && until(it.tags) }.tags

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
    fun everyTagIsListedWithWhereItsNotesAreMostUsedFirst() =
        runTest {
            seed(1, listOf("work", "home"))
            seed(2, listOf("Work"), archived = true)
            seed(3, listOf("work", "old"), deletedAt = "2026-11-02T00:00:00Z")
            seed(4, listOf("alpha"))

            val tags = viewModel().awaitTags { it.isNotEmpty() }

            assertEquals(
                listOf(
                    TagSummary("work", inNotes = 1, archived = 1, trashed = 1),
                    TagSummary("alpha", 1, 0, 0),
                    TagSummary("home", 1, 0, 0),
                    TagSummary("old", 0, 0, 1),
                ),
                tags,
            )
        }

    @Test
    fun aTagIsNamedAsInTheListFirst() =
        runTest {
            seed(1, listOf("Home"), archived = true)
            seed(2, listOf("home"))

            assertEquals(listOf("home"), viewModel().awaitTags { it.isNotEmpty() }.map { it.name })
        }

    @Test
    fun withoutTagsTheListIsEmptyOnceLoaded() =
        runTest {
            seed(1, emptyList())

            val state = viewModel().state.first { it.isLoaded }

            assertTrue(state.tags.isEmpty())
        }

    @Test
    fun renamingATagShowsUpInTheList() =
        runTest {
            seed(1, listOf("home"))
            seed(2, listOf("home", "work"), archived = true)
            val viewModel = viewModel()
            viewModel.awaitTags { it.size == 2 }

            assertTrue(viewModel.rename("home", "house"))

            val tags = viewModel.awaitTags { list -> list.any { it.name == "house" } }
            assertEquals(listOf(TagSummary("house", 1, 1, 0), TagSummary("work", 0, 1, 0)), tags)
        }

    @Test
    fun deletingATagTakesItOutOfTheListAndKeepsTheNotes() =
        runTest {
            seed(1, listOf("home"))
            seed(2, listOf("work"))
            val viewModel = viewModel()
            viewModel.awaitTags { it.size == 2 }

            assertTrue(viewModel.delete("home"))

            assertEquals(listOf("work"), viewModel.awaitTags { it.size == 1 }.map { it.name })
            assertEquals(2, repository.observeActive().first().size)
        }

    // ---------------------------- search, filter and sort ----------------------------

    private fun names(tags: List<TagSummary>) = tags.map { it.name }

    @Test
    fun searchNarrowsTheTagsAndAMissNamesTheSearch() =
        runTest {
            seed(1, listOf("home", "homework", "work"))
            val viewModel = viewModel()
            viewModel.awaitTags { it.size == 3 }

            viewModel.onSearchChange("HOME")
            assertEquals(listOf("home", "homework"), names(viewModel.awaitTags { it.size == 2 }))

            viewModel.onSearchChange("zzz")
            val state = viewModel.state.first { it.search == "zzz" }
            assertTrue(state.tags.isEmpty())
            assertEquals(TagsEmpty.NoMatchForSearch("zzz"), state.empty)
            assertEquals(listOf("home", "homework", "work"), state.allTags.sorted())
        }

    @Test
    fun theFilterShowsTagsByWhereTheirNotesAreAndTappingItAgainClearsIt() =
        runTest {
            seed(1, listOf("home"))
            seed(2, listOf("home", "old"), archived = true)
            seed(3, listOf("gone"), deletedAt = "2026-11-02T00:00:00Z")
            val viewModel = viewModel()
            viewModel.awaitTags { it.size == 3 }

            viewModel.onFilterToggle(TagFilter.ARCHIVED)
            assertEquals(listOf("home", "old"), names(viewModel.state.first { it.filter == TagFilter.ARCHIVED }.tags))

            viewModel.onFilterToggle(TagFilter.TRASHED_ONLY)
            assertEquals(listOf("gone"), names(viewModel.state.first { it.filter == TagFilter.TRASHED_ONLY }.tags))

            viewModel.onFilterToggle(TagFilter.TRASHED_ONLY)
            assertEquals(
                3,
                viewModel.state
                    .first { it.filter == null }
                    .tags.size,
            )
        }

    @Test
    fun theSortIsASettingKeptForNextTime() =
        runTest {
            seed(1, listOf("b", "a"))
            seed(2, listOf("b"))
            val viewModel = viewModel()
            assertEquals(listOf("b", "a"), names(viewModel.awaitTags { it.size == 2 }))

            viewModel.onSortSelected(TagSort.NAME_AZ)

            assertEquals(listOf("a", "b"), names(viewModel.state.first { it.sort == TagSort.NAME_AZ }.tags))
            assertEquals(TagSort.NAME_AZ, settings.settings.first().tagSort)
        }

    @Test
    fun searchAndFilterSurviveTheProcessBeingKilledAndClosingTheSearchForgetsIt() =
        runTest {
            seed(1, listOf("home", "work"))
            seed(2, listOf("old"), archived = true)
            val saved = SavedStateHandle()
            val first = viewModel(saved)
            first.onSearchOpen()
            first.onSearchChange("o")
            first.onFilterToggle(TagFilter.IN_NOTES)

            val restored = viewModel(saved)
            val state = restored.state.first { it.isLoaded }
            assertTrue(state.isSearchOpen)
            assertEquals("o", state.search)
            assertEquals(TagFilter.IN_NOTES, state.filter)
            assertEquals(listOf("home", "work"), names(state.tags))

            restored.onSearchClose()
            val closed = restored.state.first { !it.isSearchOpen }
            assertEquals("", closed.search)
        }
}

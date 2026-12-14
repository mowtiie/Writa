package com.mowtiie.writa.feature.tags

import androidx.lifecycle.SavedStateHandle
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.core.datastore.tagBranch
import com.mowtiie.writa.core.datastore.testPreferences
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.NotesFixture
import com.mowtiie.writa.navigation.PinnedTagsViewModel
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
        state.first { state -> state.isLoaded && until(state.tags.map { it.tag }) }.tags.map { it.tag }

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

    private fun rowNames(rows: List<TagEntry>) = rows.map { it.tag.name }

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
    fun anOpenBranchIsRememberedWithoutItsNameInTheSettings() =
        runTest {
            seed(1, listOf("Work/projects"))
            val viewModel = viewModel()
            assertEquals(listOf("Work"), names(viewModel.awaitTags { it.isNotEmpty() }))

            viewModel.onToggle("Work", true)
            viewModel.awaitTags { it.size == 2 }

            assertEquals(setOf(tagBranch("work")), settings.settings.first().openTagBranches)
            assertEquals(listOf("Work", "Work/projects"), names(viewModel().awaitTags { it.size == 2 }))
            viewModel.onToggle("work", false)
            viewModel.awaitTags { it.size == 1 }
        }

    @Test
    fun aParentShowsTheNotesUnderIt() =
        runTest {
            seed(1, listOf("work/projects"))
            seed(2, listOf("work"))
            seed(3, listOf("homework"))
            val viewModel = viewModel()
            backgroundScope.launch(UnconfinedTestDispatcher(scheduler)) { viewModel.selection.collect {} }

            viewModel.onSelect("work")

            val selection = viewModel.selection.first { it?.summary != null && it.notes.size == 2 }!!
            assertEquals(listOf(1L, 2L), selection.notes.map { it.id }.sorted())
        }

    @Test
    fun aRenameOpensTheWayToTheNewName() =
        runTest {
            seed(1, listOf("plans"))
            val viewModel = viewModel()
            viewModel.awaitTags { it.size == 1 }

            assertTrue(viewModel.rename("plans", "work/plans"))

            viewModel.awaitTags { list -> list.map { it.name } == listOf("work", "work/plans") }
        }

    @Test
    fun aRenamedBranchStaysAsOpenAsItWas() =
        runTest {
            seed(1, listOf("work/projects/writa"))
            val viewModel = viewModel()
            viewModel.awaitTags { it.size == 1 }
            viewModel.onToggle("work", true)
            viewModel.onToggle("work/projects", true)
            viewModel.awaitTags { it.size == 3 }

            assertTrue(viewModel.rename("work", "job"))

            viewModel.awaitTags { list -> list.map { it.name } == listOf("job", "job/projects", "job/projects/writa") }
        }

    @Test
    fun aPinGoesWithItsTagThroughRenameAndDelete() =
        runTest {
            seed(1, listOf("work/admin"))
            val viewModel = viewModel()
            val pins = PinnedTagsViewModel(repository, settings)
            backgroundScope.launch(UnconfinedTestDispatcher(scheduler)) { pins.tags.collect {} }
            viewModel.awaitTags { it.size == 1 }

            viewModel.onPin("work/admin", true)
            pins.tags.first { it == listOf("work/admin") }
            viewModel.state.first { it.pinned == setOf("work/admin") }
            assertEquals(setOf(tagBranch("work/admin")), settings.settings.first().pinnedTags)

            assertTrue(viewModel.rename("work", "job"))
            pins.tags.first { it == listOf("job/admin") }

            assertTrue(viewModel.delete("job", keepUnder = true))
            pins.tags.first { it == listOf("admin") }

            assertTrue(viewModel.delete("admin"))
            pins.tags.first { it.isEmpty() }
            assertEquals(emptySet<String>(), settings.settings.first().pinnedTags)
        }

    @Test
    fun theSortIsASettingKeptForNextTime() =
        runTest {
            seed(1, listOf("b", "a"))
            seed(2, listOf("b"))
            val viewModel = viewModel()
            assertEquals(listOf("b", "a"), names(viewModel.awaitTags { it.size == 2 }))

            viewModel.onSortSelected(TagSort.NAME_AZ)

            assertEquals(listOf("a", "b"), rowNames(viewModel.state.first { it.sort == TagSort.NAME_AZ }.tags))
            assertEquals(TagSort.NAME_AZ, settings.settings.first().tagSort)
        }

    @Test
    fun theSearchSurvivesTheProcessBeingKilledAndClosingItForgetsIt() =
        runTest {
            seed(1, listOf("home", "work"))
            seed(2, listOf("old"), archived = true)
            val saved = SavedStateHandle()
            val first = viewModel(saved)
            first.onSearchOpen()
            first.onSearchChange("wo")

            val restored = viewModel(saved)
            val state = restored.state.first { it.isLoaded }
            assertTrue(state.isSearchOpen)
            assertEquals("wo", state.search)
            assertEquals(listOf("work"), rowNames(state.tags))

            restored.onSearchClose()
            val closed = restored.state.first { !it.isSearchOpen }
            assertEquals("", closed.search)
        }
}

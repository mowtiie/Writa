package com.mowtiie.writa.feature.editor

import androidx.compose.ui.text.TextRange
import androidx.lifecycle.SavedStateHandle
import com.mowtiie.writa.core.database.DirtyMask
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.NotesFixture
import com.mowtiie.writa.navigation.EditorRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.QueueDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.rules.Timeout
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModelTest {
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

    // ---------------------------- helpers ----------------------------

    private fun route(noteId: Long) = SavedStateHandle(mapOf(EditorRoute.NOTE_ID_KEY to noteId))

    private fun newNote(saved: SavedStateHandle = route(EditorRoute.NEW_NOTE)) = EditorViewModel(saved, repository)

    private fun note(
        id: Long,
        title: String = "t$id",
        content: String? = "c$id",
        tags: List<String> = emptyList(),
        pinned: Boolean = false,
    ) = Note(id, title, content, tags, pinned, false, "2026-11-01T10:00:00+00:00", "2026-11-01T10:00:00+00:00", null)

    private fun seed(note: Note) = runBlocking { fixture.dao.insert(fixture.codec.encode(note, note.id)) }

    private suspend fun open(
        id: Long,
        saved: SavedStateHandle = route(id),
    ): EditorViewModel = EditorViewModel(saved, repository).also { scheduler.advanceUntilIdle() }

    private suspend fun EditorViewModel.closed() = events.first() == EditorEvent.Close

    // ---------------------------- links between notes ----------------------------

    @Test
    fun aLinkOpensTheNoteWithThatTitleWhateverItsCase() =
        runTest {
            seed(note(1, "Plans", "See [[packing list]]"))
            seed(note(2, "Packing List"))
            val viewModel = open(1)

            viewModel.onNoteLink(" packing list ")

            assertEquals(EditorEvent.OpenNote(2), viewModel.events.first())
        }

    @Test
    fun aLinkToAHeadingOpensItsNoteThereUnlessATitleHasTheHash() =
        runTest {
            seed(note(1, "Plans"))
            seed(note(2, "Trip"))
            seed(note(3, "C# notes"))
            val viewModel = open(1)

            viewModel.onNoteLink("Trip#Day 1")
            assertEquals(EditorEvent.OpenNote(2, "Day 1"), viewModel.events.first())

            viewModel.onNoteLink("C# notes")
            assertEquals(EditorEvent.OpenNote(3), viewModel.events.first())

            // A heading of this note is scrolled to, not opened.
            viewModel.onNoteLink("plans#Next")
            scheduler.advanceUntilIdle()
            assertEquals("Next", viewModel.state.value.jumpTo)
            viewModel.onJumped()
            assertNull(viewModel.state.value.jumpTo)

            viewModel.onNoteLink("Nowhere#Top")
            scheduler.advanceUntilIdle()
            assertEquals("Nowhere", viewModel.state.value.missingLink)
        }

    @Test
    fun aLinkFindsArchivedNotesButNotTrashedOnes() =
        runTest {
            seed(note(1, "Plans"))
            seed(note(2, "Old").copy(archived = true))
            seed(note(3, "Gone").copy(deletedAt = "2026-11-02T10:00:00+00:00"))
            val viewModel = open(1)

            viewModel.onNoteLink("Old")
            assertEquals(EditorEvent.OpenNote(2), viewModel.events.first())

            viewModel.onNoteLink("Gone")
            scheduler.advanceUntilIdle()
            assertEquals("Gone", viewModel.state.value.missingLink)
        }

    @Test
    fun aLinkToNoNoteOffersToCreateItAndThenOpensIt() =
        runTest {
            seed(note(1, "Plans"))
            val viewModel = open(1)

            viewModel.onNoteLink("Somewhere new")
            scheduler.advanceUntilIdle()
            assertEquals("Somewhere new", viewModel.state.value.missingLink)

            viewModel.onCreateLinkedNote()
            val opened = viewModel.events.first() as EditorEvent.OpenNote
            assertNull(viewModel.state.value.missingLink)
            assertEquals("Somewhere new", repository.get(opened.id)?.title)
        }

    @Test
    fun linksCanPointAtTheOtherNotesMostRecentFirstNotThisOneNorTrashedOnes() =
        runTest {
            seed(note(1, "Plans"))
            seed(note(2, "Older").copy(updatedAt = "2026-10-01T10:00:00+00:00"))
            seed(note(3, "Newer").copy(updatedAt = "2026-11-03T10:00:00+00:00"))
            seed(note(4, "Gone").copy(deletedAt = "2026-11-02T10:00:00+00:00"))
            seed(note(5, "  "))
            val viewModel = open(1)

            assertEquals(listOf("Newer", "Older"), viewModel.state.value.noteTitles)
        }

    @Test
    fun savingANewTitlePointsTheLinksToItAndSaysHowManyNotes() =
        runTest {
            seed(note(1, "Packing list", "Passport"))
            seed(note(2, "Plans", "See [[Packing list]]"))
            // The desktop's editor stays open after saving, so the message shows.
            val viewModel =
                EditorViewModel(
                    route(1),
                    repository,
                    keepOpenOnSave = true,
                ).also { scheduler.advanceUntilIdle() }

            viewModel.onTitleChange("Packing")
            viewModel.onSave()
            scheduler.advanceUntilIdle()

            assertEquals("See [[Packing]]", repository.get(2)?.content)
            assertEquals(EditorMessage.LinksUpdated(1), viewModel.state.value.message)
        }

    @Test
    fun theNotesThatLinkHereAreListedMostRecentFirst() =
        runTest {
            seed(note(1, "Packing list", "Passport, [[Packing list]] (itself)"))
            seed(note(2, "Plans", "See [[packing list]]").copy(updatedAt = "2026-11-01T10:00:00+00:00"))
            seed(note(3, "Trip", "And [[Packing list]]").copy(updatedAt = "2026-11-03T10:00:00+00:00"))
            seed(note(4, "Code", "`[[Packing list]]` is code"))
            seed(note(5, "Gone", "[[Packing list]]").copy(deletedAt = "2026-11-02T10:00:00+00:00"))
            seed(note(6, "Other", "[[Packing]]"))
            val viewModel = open(1)

            assertEquals(listOf(Backlink(3, "Trip"), Backlink(2, "Plans")), viewModel.state.value.backlinks)
        }

    @Test
    fun aNewNoteHasNoBacklinks() =
        runTest {
            seed(note(1, "Plans", "See [[]] and [[Untitled]]"))
            val viewModel = newNote()
            scheduler.advanceUntilIdle()

            assertEquals(emptyList<Backlink>(), viewModel.state.value.backlinks)
        }

    @Test
    fun dismissingTheOfferCreatesNothing() =
        runTest {
            seed(note(1, "Plans"))
            val viewModel = open(1)
            viewModel.onNoteLink("Nowhere")
            scheduler.advanceUntilIdle()

            viewModel.onMissingLinkDismissed()

            assertNull(viewModel.state.value.missingLink)
            assertNull(repository.findByTitle("Nowhere"))
        }

    // ---------------------------- a new note ----------------------------

    private fun newChecklist() =
        newNote(
            SavedStateHandle(
                mapOf(EditorRoute.NOTE_ID_KEY to EditorRoute.NEW_NOTE, EditorRoute.CHECKLIST_KEY to true),
            ),
        )

    @Test
    fun aNewChecklistStartsWithOneEmptyItemAndNothingUnsaved() =
        runTest {
            val state = newChecklist().state.value

            assertEquals("- [ ] ", state.draft.content)
            assertEquals(TextRange(6), state.contentSelection)
            assertFalse(state.hasUnsavedChanges)
        }

    @Test
    fun savingAnUntouchedChecklistSavesNothingAndAsksForATitle() =
        runTest {
            val viewModel = newChecklist()

            viewModel.onSave()
            scheduler.advanceUntilIdle()

            assertTrue(viewModel.state.value.titleMissing)
            assertEquals(emptyList<Note>(), repository.observeActive().first())
        }

    @Test
    fun aNewNoteStartsEmptyAndReady() =
        runTest {
            val viewModel = newNote()

            assertEquals(EditorLoad.Ready, viewModel.state.value.load)
            assertTrue(viewModel.state.value.isNew)
            assertFalse(viewModel.state.value.hasUnsavedChanges)
        }

    // ---------------------------- a new note from a tag view ----------------------------

    private fun fromTag(tag: String) =
        SavedStateHandle(mapOf(EditorRoute.NOTE_ID_KEY to EditorRoute.NEW_NOTE, EditorRoute.TAG_KEY to tag))

    @Test
    fun aNewNoteFromATagViewStartsWithTheTagAndNothingToDiscard() =
        runTest {
            val viewModel = newNote(fromTag("home"))

            assertEquals(listOf("home"), viewModel.state.value.draft.tags)
            assertFalse(viewModel.state.value.hasUnsavedChanges)
        }

    @Test
    fun savingANoteFromATagViewKeepsTheTag() =
        runTest {
            val viewModel = newNote(fromTag("home"))
            viewModel.onTitleChange("Groceries")

            viewModel.onSave()
            advanceUntilIdle()

            assertTrue(viewModel.closed())
            assertEquals(
                listOf("home"),
                repository
                    .observeActive()
                    .first()
                    .single()
                    .tags,
            )
        }

    @Test
    fun theStartingTagCanBeRemovedAndThatIsAChange() =
        runTest {
            val viewModel = newNote(fromTag("home"))

            viewModel.onTagToggle("home")

            assertTrue(
                viewModel.state.value.draft.tags
                    .isEmpty(),
            )
            assertTrue(viewModel.state.value.hasUnsavedChanges)
        }

    @Test
    fun theStartingTagSurvivesTheProcessBeingKilledAfterAnEdit() =
        runTest {
            val saved = fromTag("home")
            newNote(saved).onTitleChange("Draft")

            val restored = newNote(saved)

            assertEquals(listOf("home"), restored.state.value.draft.tags)
            assertEquals("Draft", restored.state.value.draft.title)
            assertTrue(restored.state.value.hasUnsavedChanges)
        }

    @Test
    fun anExistingNoteIgnoresATag() =
        runTest {
            seed(note(7, tags = listOf("work")))

            val viewModel =
                open(7, SavedStateHandle(mapOf(EditorRoute.NOTE_ID_KEY to 7L, EditorRoute.TAG_KEY to "home")))

            assertEquals(listOf("work"), viewModel.state.value.draft.tags)
            assertFalse(viewModel.state.value.hasUnsavedChanges)
        }

    @Test
    fun savingANewNoteCreatesItAndClosesTheScreen() =
        runTest {
            val viewModel = newNote()
            viewModel.onTitleChange("  Groceries ")
            viewModel.onContentChange(" milk \n")
            viewModel.onTagInputChange("Home, #shop")
            viewModel.onPinToggle()

            viewModel.onSave()
            advanceUntilIdle()

            assertTrue(viewModel.closed())
            val saved = repository.observeActive().first().single()
            assertEquals("Groceries", saved.title)
            assertEquals("milk", saved.content)
            assertEquals(listOf("Home", "shop"), saved.tags)
            assertTrue(saved.pinned)
        }

    // ---------------------------- filing a note in a notebook ----------------------------

    private fun inNotebook(notebook: String) =
        SavedStateHandle(mapOf(EditorRoute.NOTE_ID_KEY to EditorRoute.NEW_NOTE, EditorRoute.NOTEBOOK_KEY to notebook))

    @Test
    fun aNewNoteFromANotebooksViewStartsFiledThereAndIsSavedThere() =
        runTest {
            val viewModel = newNote(inNotebook("work"))
            assertEquals("work", viewModel.state.value.draft.notebookId)
            assertFalse(viewModel.state.value.hasUnsavedChanges)

            viewModel.onTitleChange("Plan")
            viewModel.onSave()
            advanceUntilIdle()

            assertTrue(viewModel.closed())
            assertEquals(
                "work",
                repository
                    .observeActive()
                    .first()
                    .single()
                    .notebookId,
            )
        }

    @Test
    fun pickingANotebookIsAnUnsavedChangeAndTakingTheNoteOutOfItIsToo() =
        runTest {
            seed(note(1).copy(notebookId = "work"))
            val viewModel = open(1)
            assertEquals("work", viewModel.state.value.draft.notebookId)
            assertFalse(viewModel.state.value.hasUnsavedChanges)

            viewModel.onNotebookPicked("home")
            assertTrue(viewModel.state.value.hasUnsavedChanges)
            viewModel.onNotebookPicked("work")
            assertFalse(viewModel.state.value.hasUnsavedChanges)

            viewModel.onNotebookPicked(null)
            viewModel.onSave()
            advanceUntilIdle()

            assertNull(repository.get(1)?.notebookId)
            assertEquals(DirtyMask.NOTEBOOK, fixture.dao.get(1)!!.dirtyMask)
        }

    @Test
    fun theNotebookPickedSurvivesTheProcessBeingKilled() =
        runTest {
            val saved = route(EditorRoute.NEW_NOTE)
            newNote(saved).onNotebookPicked("work")

            assertEquals(
                "work",
                newNote(saved)
                    .state.value.draft.notebookId,
            )
        }

    // ---------------------------- as chosen in Settings ----------------------------

    @Test
    fun aNewNoteStartsInTheChosenNotebookAndThatAloneIsNoChange() =
        runTest {
            val viewModel = EditorViewModel(route(EditorRoute.NEW_NOTE), repository, defaultNotebook = "work")
            advanceUntilIdle()

            assertEquals("work", viewModel.state.value.draft.notebookId)
            assertFalse(viewModel.state.value.hasUnsavedChanges)
        }

    @Test
    fun aNoteWithTextOpensInTheChosenViewAndTheViewPickedIsReported() =
        runTest {
            val id = repository.create("Title", "Some text", emptyList(), pinned = false).id
            val picked = mutableListOf<EditorMode>()
            val viewModel =
                EditorViewModel(
                    route(id),
                    repository,
                    preferredMode = EditorMode.Write,
                    onModeChosen = { picked += it },
                )
            advanceUntilIdle()

            assertEquals(EditorMode.Write, viewModel.state.value.mode)
            viewModel.onModeChange(EditorMode.Preview)
            assertEquals(listOf(EditorMode.Preview), picked)
        }

    // ---------------------------- the desktop: Save keeps the note open ----------------------------

    private fun newNoteKeptOpen() = EditorViewModel(route(EditorRoute.NEW_NOTE), repository, keepOpenOnSave = true)

    @Test
    fun onTheDesktopANewNoteStaysOpenAsSavedAndLaterSavesUpdateIt() =
        runTest {
            val viewModel = newNoteKeptOpen()
            viewModel.onTitleChange("Groceries")

            viewModel.onSave()
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isNew)
            assertFalse(viewModel.state.value.hasUnsavedChanges)
            assertNull(withTimeoutOrNull(1) { viewModel.events.first() })

            viewModel.onTitleChange("Groceries list")
            assertTrue(viewModel.state.value.hasUnsavedChanges)
            viewModel.onSave()
            advanceUntilIdle()

            assertEquals(listOf("Groceries list"), repository.observeActive().first().map { it.title })
            assertFalse(viewModel.state.value.hasUnsavedChanges)
        }

    @Test
    fun onTheDesktopArchivingStillClosesTheNote() =
        runTest {
            seed(note(7))
            val viewModel =
                EditorViewModel(route(7), repository, keepOpenOnSave = true).also { scheduler.advanceUntilIdle() }

            viewModel.onArchiveToggle()
            advanceUntilIdle()

            assertTrue(viewModel.closed())
        }

    @Test
    fun aBlankContentIsSavedAsNoContent() =
        runTest {
            val viewModel = newNote()
            viewModel.onTitleChange("Title")
            viewModel.onContentChange("   ")

            viewModel.onSave()
            advanceUntilIdle()

            assertNull(
                repository
                    .observeActive()
                    .first()
                    .single()
                    .content,
            )
        }

    @Test
    fun aNoteWithTextButNoTitleIsNamedForWhenItWasSaved() =
        runTest {
            val clock = Clock.fixed(Instant.parse("2026-12-02T09:41:00Z"), ZoneOffset.UTC)
            val viewModel = EditorViewModel(route(EditorRoute.NEW_NOTE), repository, clock = clock)
            viewModel.onTitleChange("  ")
            viewModel.onContentChange("Milk, eggs")

            viewModel.onSave()
            advanceUntilIdle()

            val note = repository.observeActive().first().single()
            assertEquals(untitledTitle(clock), note.title)
            assertEquals("Milk, eggs", note.content)
            assertFalse(viewModel.state.value.titleMissing)
        }

    @Test
    fun theDateTitleFollowsTheLocale() {
        val clock = Clock.fixed(Instant.parse("2026-12-02T09:41:00Z"), ZoneOffset.UTC)
        assertEquals("Dec 2, 2026, 9:41\u202fAM", untitledTitle(clock, Locale.US))
        assertEquals("2 Dec 2026, 09:41", untitledTitle(clock, Locale.UK))
    }

    @Test
    fun aNoteWithNeitherTitleNorTextIsReportedAndNothingIsSaved() =
        runTest {
            val viewModel = newNote()
            viewModel.onTitleChange("   ")

            viewModel.onSave()
            advanceUntilIdle()

            assertTrue(viewModel.state.value.titleMissing)
            assertFalse(viewModel.state.value.isSaving)
            assertTrue(repository.observeActive().first().isEmpty())

            viewModel.onTitleChange("x")
            assertFalse(viewModel.state.value.titleMissing)
        }

    @Test
    fun trashingANewNoteJustClosesTheScreen() =
        runTest {
            val viewModel = newNote()
            viewModel.onTitleChange("never saved")

            viewModel.onTrash()

            assertTrue(viewModel.closed())
            assertTrue(repository.observeActive().first().isEmpty())
        }

    // ---------------------------- an existing note ----------------------------

    @Test
    fun anExistingNoteIsReadFromTheDatabase() =
        runTest {
            seed(note(7, "Seven", "body", listOf("a"), pinned = true))

            val state = open(7).state.value

            assertEquals(EditorLoad.Ready, state.load)
            assertFalse(state.isNew)
            assertEquals(NoteDraft("Seven", "body", listOf("a"), true), state.draft)
            assertFalse(state.hasUnsavedChanges)
        }

    @Test
    fun aNoteThatIsGoneIsUnavailable() =
        runTest {
            assertEquals(EditorLoad.Unavailable, open(99).state.value.load)
        }

    @Test
    fun editsAreUnsavedUntilTheyAreChangedBack() =
        runTest {
            seed(note(7, "Seven"))
            val viewModel = open(7)

            viewModel.onTitleChange("Seven!")
            assertTrue(viewModel.state.value.hasUnsavedChanges)

            viewModel.onTitleChange(" Seven ")
            assertFalse(viewModel.state.value.hasUnsavedChanges)
        }

    @Test
    fun aTagAddedFromThePickerCountsAsAChange() =
        runTest {
            seed(note(7))
            val viewModel = open(7)

            viewModel.onTagToggle("new")

            assertTrue(viewModel.state.value.hasUnsavedChanges)
        }

    @Test
    fun savingAnExistingNoteStoresTheEdits() =
        runTest {
            seed(note(7, "Seven", "old"))
            val viewModel = open(7)
            viewModel.onTitleChange("Seven v2")
            viewModel.onContentChange("new")
            viewModel.onTagToggle("x")

            viewModel.onSave()
            advanceUntilIdle()

            assertTrue(viewModel.closed())
            val saved = repository.get(7)
            assertEquals("Seven v2", saved?.title)
            assertEquals("new", saved?.content)
            assertEquals(listOf("x"), saved?.tags)
        }

    @Test
    fun archivingSavesTheEditsAndMovesTheNoteToTheArchive() =
        runTest {
            seed(note(7, "Seven"))
            val viewModel = open(7)
            viewModel.onTitleChange("Seven v2")

            viewModel.onArchiveToggle()
            advanceUntilIdle()

            assertTrue(viewModel.closed())
            assertTrue(repository.observeActive().first().isEmpty())
            assertEquals(listOf("Seven v2"), repository.observeArchived().first().map { it.title })
        }

    @Test
    fun anArchivedNoteOffersToUnarchiveItself() =
        runTest {
            seed(note(7).copy(archived = true))
            val viewModel = open(7)

            assertTrue(viewModel.state.value.archived)

            viewModel.onArchiveToggle()
            advanceUntilIdle()

            assertEquals(listOf(7L), repository.observeActive().first().map { it.id })
        }

    @Test
    fun movingToTheTrashClosesTheScreenAfterTheNoteIsTrashed() =
        runTest {
            seed(note(7))
            val viewModel = open(7)

            viewModel.onTrash()
            advanceUntilIdle()

            assertTrue(viewModel.closed())
            assertEquals(listOf(7L), repository.observeTrashed().first().map { it.id })
        }

    @Test
    fun aFailedSaveKeepsTheScreenOpenWithTheTextAndSaysSo() =
        runTest {
            seed(note(7, "Seven"))
            val viewModel = open(7)
            fixture.dao.delete(7)
            viewModel.onTitleChange("Seven v2")

            viewModel.onSave()
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals(EditorMessage.SaveFailed, state.message)
            assertEquals("Seven v2", state.draft.title)
            assertFalse(state.isSaving)

            viewModel.onMessageShown()
            assertNull(viewModel.state.value.message)
        }

    @Test
    fun aFailedMoveToTheTrashKeepsTheScreenOpenAndSaysSo() =
        runTest {
            seed(note(7))
            val viewModel = open(7)
            fixture.dao.delete(7)

            viewModel.onTrash()
            advanceUntilIdle()

            assertEquals(EditorMessage.TrashFailed, viewModel.state.value.message)
            assertFalse(viewModel.state.value.isSaving)
        }

    // ---------------------------- tags ----------------------------

    @Test
    fun aCommaEndsATagAndTheRestStaysInTheField() =
        runTest {
            val viewModel = newNote()

            viewModel.onTagInputChange("work, ")

            assertEquals(listOf("work"), viewModel.state.value.draft.tags)
            assertEquals("", viewModel.state.value.tagInput)
        }

    @Test
    fun theDoneKeyAddsTheTypedTag() =
        runTest {
            val viewModel = newNote()
            viewModel.onTagInputChange("work")

            viewModel.onTagCommit()

            assertEquals(listOf("work"), viewModel.state.value.draft.tags)
        }

    @Test
    fun aNoteCanHaveAsManyTagsAsWanted() =
        runTest {
            val viewModel = newNote()
            repeat(30) { viewModel.onTagInputChange("t$it,") }
            repeat(10) { viewModel.onTagToggle("u$it") }

            assertEquals(40, viewModel.state.value.draft.tags.size)
            assertEquals("", viewModel.state.value.tagInput)
        }

    @Test
    fun tickingATagInThePickerAddsItAndTickingItAgainTakesItOff() =
        runTest {
            val viewModel = newNote()
            viewModel.onTagInputChange("ho")

            viewModel.onTagToggle("Home")
            assertEquals(listOf("Home"), viewModel.state.value.draft.tags)
            // The search stays, so several tags can be ticked from one search.
            assertEquals("ho", viewModel.state.value.tagInput)

            viewModel.onTagToggle("home")
            assertEquals(emptyList<String>(), viewModel.state.value.draft.tags)
        }

    @Test
    fun aTagMadeInThePickerStaysListedWhenUnticked() =
        runTest {
            val viewModel = newNote()
            viewModel.onTagPickerOpened()
            viewModel.onTagInputChange("garden")
            viewModel.onTagCommit()
            viewModel.onTagInputChange("home")
            viewModel.onTagCommit()

            viewModel.onTagToggle("garden")

            val state = viewModel.state.value
            assertEquals(listOf("home"), state.draft.tags)
            assertTrue("garden" in state.tagChoices)
            assertEquals(listOf("garden", "home"), state.pickerTags)
            // Typing it again finds the row instead of offering to make it a second time.
            viewModel.onTagInputChange("garden")
            assertEquals(listOf("garden"), viewModel.state.value.tagChoices)
            assertNull(viewModel.state.value.creatableTag)
        }

    @Test
    fun aNewNotesOwnTagsStayListedWhenThePickerIsOpenedAgain() =
        runTest {
            val viewModel = newNote()
            viewModel.onTagPickerOpened()
            viewModel.onTagInputChange("home")
            viewModel.onTagCommit()
            viewModel.onTagPickerClosed()

            viewModel.onTagPickerOpened()
            viewModel.onTagToggle("home")

            assertEquals(emptyList<String>(), viewModel.state.value.draft.tags)
            assertEquals(listOf("home"), viewModel.state.value.tagChoices)
        }

    @Test
    fun tagsOfSavedNotesAreNotKeptByThePicker() =
        runTest {
            seed(note(1, tags = listOf("Home")))
            val viewModel = newNote()
            advanceUntilIdle()
            viewModel.onTagToggle("Home")

            viewModel.onTagPickerOpened()

            assertEquals(emptyList<String>(), viewModel.state.value.pickerTags)
        }

    @Test
    fun closingThePickerForgetsItsUnsavedTags() =
        runTest {
            val viewModel = newNote()
            viewModel.onTagPickerOpened()
            viewModel.onTagInputChange("garden")
            viewModel.onTagCommit()
            viewModel.onTagToggle("garden")

            viewModel.onTagPickerClosed()

            assertEquals(emptyList<String>(), viewModel.state.value.pickerTags)
            assertEquals(emptyList<String>(), viewModel.state.value.tagChoices)
        }

    @Test
    fun closingThePickerDropsItsSearch() =
        runTest {
            val viewModel = newNote()
            viewModel.onTagInputChange("garden")

            viewModel.onTagPickerClosed()

            assertEquals("", viewModel.state.value.tagInput)
            assertEquals(emptyList<String>(), viewModel.state.value.draft.tags)
            assertFalse(viewModel.state.value.hasUnsavedChanges)
        }

    @Test
    fun thePickerOffersTheTagsOfExistingNotes() =
        runTest {
            seed(note(1, tags = listOf("Home", "Work")))
            val viewModel = newNote()
            advanceUntilIdle()

            viewModel.onTagInputChange("ho")

            assertEquals(listOf("Home"), viewModel.state.value.tagChoices)
            assertEquals("ho", viewModel.state.value.creatableTag)
        }

    // ---------------------------- surviving recreation ----------------------------

    @Test
    fun aNewNotesDraftSurvivesTheScreenBeingRecreated() =
        runTest {
            val saved = route(EditorRoute.NEW_NOTE)
            newNote(saved).apply {
                onTitleChange("Draft")
                onContentChange("text")
                onTagInputChange("tag,")
                onPinToggle()
            }

            val restored = newNote(saved).state.value

            assertEquals(NoteDraft("Draft", "text", listOf("tag"), true), restored.draft)
        }

    @Test
    fun anExistingNotesDraftIsNotReplacedByTheSavedNoteWhenItLoads() =
        runTest {
            seed(note(7, "Seven"))
            val saved = route(7)
            open(7, saved).onTitleChange("Seven, edited")

            val restored = open(7, saved).state.value

            assertEquals("Seven, edited", restored.draft.title)
            assertTrue(restored.hasUnsavedChanges)
        }

    @Test
    fun theCursorAndThePreviewPageSurviveTheScreenBeingRecreated() =
        runTest {
            val saved = route(EditorRoute.NEW_NOTE)
            newNote(saved).apply {
                onContentChange("milk and eggs")
                onContentSelectionChange(TextRange(5, 8))
                onModeChange(EditorMode.Preview)
            }

            val restored = newNote(saved).state.value

            assertEquals(TextRange(5, 8), restored.contentSelection)
            assertEquals(EditorMode.Preview, restored.mode)
        }

    @Test
    fun movingTheCursorOrSwitchingPagesIsNotAnEdit() =
        runTest {
            seed(note(7, "Seven", "body"))
            val saved = route(7)
            open(7, saved).apply {
                onContentSelectionChange(TextRange(2))
                onModeChange(EditorMode.Preview)
                assertFalse(state.value.hasUnsavedChanges)
            }

            // Without an edit, a recreated screen loads the stored note instead of a kept draft.
            seed(note(7, "Seven", "changed elsewhere"))
            val restored = open(7, saved).state.value

            assertEquals("changed elsewhere", restored.draft.content)
            assertEquals(TextRange(2), restored.contentSelection)
        }

    @Test
    fun aNoteWithTextOpensInPreviewAndANewOrEmptyOneInWrite() =
        runTest {
            seed(note(7, "Seven", "body"))
            seed(note(8, "Eight", null))
            seed(note(9, "Nine", "   "))

            assertEquals(EditorMode.Preview, open(7).state.value.mode)
            assertEquals(EditorMode.Write, open(8).state.value.mode)
            assertEquals(EditorMode.Write, open(9).state.value.mode)
            assertEquals(EditorMode.Write, newNote().state.value.mode)
        }

    @Test
    fun theViewChosenBeforeTheScreenWasRecreatedComesBack() =
        runTest {
            seed(note(7, "Seven", "body"))
            val saved = route(7)
            open(7, saved).onModeChange(EditorMode.Write)

            assertEquals(EditorMode.Write, open(7, saved).state.value.mode)
        }
}

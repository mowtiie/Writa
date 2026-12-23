package com.mowtiie.writa.feature.notes.list

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.mowtiie.writa.core.ui.theme.WritaTheme
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.RefreshFailure
import com.mowtiie.writa.feature.notes.Sort
import com.mowtiie.writa.feature.notes.SyncState
import com.mowtiie.writa.feature.notes.ui.TagCount
import com.mowtiie.writa.feature.notes.ui.TagFilterActions
import com.mowtiie.writa.feature.notes.ui.TagFilterState
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.drawer_open
import com.mowtiie.writa.shared.generated.resources.navigate_up
import com.mowtiie.writa.shared.generated.resources.notebook_move
import com.mowtiie.writa.shared.generated.resources.notes_action_archive
import com.mowtiie.writa.shared.generated.resources.notes_action_copy
import com.mowtiie.writa.shared.generated.resources.notes_action_discard
import com.mowtiie.writa.shared.generated.resources.notes_action_failed
import com.mowtiie.writa.shared.generated.resources.notes_action_pin
import com.mowtiie.writa.shared.generated.resources.notes_action_retry
import com.mowtiie.writa.shared.generated.resources.notes_action_share
import com.mowtiie.writa.shared.generated.resources.notes_action_tags
import com.mowtiie.writa.shared.generated.resources.notes_action_trash
import com.mowtiie.writa.shared.generated.resources.notes_action_unpin
import com.mowtiie.writa.shared.generated.resources.notes_add_note
import com.mowtiie.writa.shared.generated.resources.notes_added_to_account
import com.mowtiie.writa.shared.generated.resources.notes_banner_offline
import com.mowtiie.writa.shared.generated.resources.notes_banner_other
import com.mowtiie.writa.shared.generated.resources.notes_banner_secure
import com.mowtiie.writa.shared.generated.resources.notes_banner_server
import com.mowtiie.writa.shared.generated.resources.notes_banner_unavailable
import com.mowtiie.writa.shared.generated.resources.notes_banner_unsent
import com.mowtiie.writa.shared.generated.resources.notes_discard_confirm_many
import com.mowtiie.writa.shared.generated.resources.notes_discard_confirm_title
import com.mowtiie.writa.shared.generated.resources.notes_edited
import com.mowtiie.writa.shared.generated.resources.notes_empty
import com.mowtiie.writa.shared.generated.resources.notes_empty_offline
import com.mowtiie.writa.shared.generated.resources.notes_empty_search
import com.mowtiie.writa.shared.generated.resources.notes_empty_tag
import com.mowtiie.writa.shared.generated.resources.notes_loading
import com.mowtiie.writa.shared.generated.resources.notes_menu_more
import com.mowtiie.writa.shared.generated.resources.notes_menu_sort
import com.mowtiie.writa.shared.generated.resources.notes_more_tags
import com.mowtiie.writa.shared.generated.resources.notes_new_checklist_item
import com.mowtiie.writa.shared.generated.resources.notes_new_note_item
import com.mowtiie.writa.shared.generated.resources.notes_new_notebook_item
import com.mowtiie.writa.shared.generated.resources.notes_pinned
import com.mowtiie.writa.shared.generated.resources.notes_retry
import com.mowtiie.writa.shared.generated.resources.notes_search_close
import com.mowtiie.writa.shared.generated.resources.notes_search_hint
import com.mowtiie.writa.shared.generated.resources.notes_section_pinned
import com.mowtiie.writa.shared.generated.resources.notes_section_unpinned
import com.mowtiie.writa.shared.generated.resources.notes_select
import com.mowtiie.writa.shared.generated.resources.notes_select_all
import com.mowtiie.writa.shared.generated.resources.notes_selected
import com.mowtiie.writa.shared.generated.resources.notes_selection_close
import com.mowtiie.writa.shared.generated.resources.notes_sort_newest
import com.mowtiie.writa.shared.generated.resources.notes_sort_oldest
import com.mowtiie.writa.shared.generated.resources.notes_sort_title_za
import com.mowtiie.writa.shared.generated.resources.notes_sync_failed
import com.mowtiie.writa.shared.generated.resources.notes_sync_pending
import com.mowtiie.writa.shared.generated.resources.notes_tag_title
import com.mowtiie.writa.shared.generated.resources.notes_title
import com.mowtiie.writa.shared.generated.resources.notes_trash_confirm_title
import com.mowtiie.writa.shared.generated.resources.notes_trashed
import com.mowtiie.writa.shared.generated.resources.notes_undo
import com.mowtiie.writa.shared.generated.resources.settings_sign_out
import com.mowtiie.writa.shared.generated.resources.settings_sync_now
import com.mowtiie.writa.shared.generated.resources.tag_filter_clear
import com.mowtiie.writa.shared.generated.resources.tag_filter_match_any
import com.mowtiie.writa.shared.generated.resources.tags_dialog_done
import com.mowtiie.writa.text
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NotesScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private var state by mutableStateOf(NoteListUiState(isLoaded = true))
    private val calls = mutableListOf<String>()

    private val actions =
        NotesActions(
            onRefresh = { calls += "refresh" },
            onSearchOpen = { calls += "searchOpen" },
            onSearchChange = { calls += "search:$it" },
            onSearchClose = { calls += "searchClose" },
            onSortSelected = { calls += "sort:$it" },
            onSwipeDelete = { calls += "swipe:$it" },
            onUndo = { calls += "undo" },
            onSetPinned = { id, pinned -> calls += "pin:$id:$pinned" },
            onArchive = { calls += "archive:$it" },
            onRetryFailed = { calls += "retry:$it" },
            onDiscardFailed = { calls += "discard:$it" },
            onMessageShown = {
                calls += "messageShown"
                state = state.copy(message = null)
            },
            onToggleSelected = { key ->
                calls += "toggle:$key"
                state = state.copy(selected = if (key in state.selected) state.selected - key else state.selected + key)
            },
            onSelectAll = { calls += "selectAll" },
            onClearSelection = {
                calls += "clearSelection"
                state = state.copy(selected = emptySet())
            },
            onPinSelected = { calls += "pinSelected" },
            onArchiveSelected = { calls += "archiveSelected" },
            onTrashSelected = { calls += "trashSelected" },
            onRetrySelected = { calls += "retrySelected" },
            onDiscardSelected = { calls += "discardSelected" },
            tagFilter =
                TagFilterActions(
                    onToggle = { calls += "tag:$it" },
                    onMatchAllChange = { calls += "matchAll:$it" },
                    onClear = { calls += "clearTags" },
                ),
        )

    private val navigation =
        NotesNavigation(
            onOpenNote = { calls += "open:$it" },
            onCreateNote = { calls += "create" },
            onCreateChecklist = { calls += "checklist" },
            onNewNotebook = { calls += "notebook" },
            onOpenDrawer = { calls += "drawer" },
            onBack = { calls += "back" },
        )

    // Most of these tests are about a signed-in user; the ones without an account say so.
    @Test
    fun theTagFilterRowPicksTagsAndOffersAllOrAnyOnceTwoArePicked() {
        val filter =
            TagFilterState(
                tags = listOf(TagCount("work", 3), TagCount("home", 2)),
                selected = setOf("work", "home"),
            )
        show(NoteListUiState(isLoaded = true, isSyncing = true, tagFilter = filter))

        rule.onNodeWithText("#home").performClick()
        rule.onNodeWithContentDescription(text(Res.string.tag_filter_match_any)).performClick()
        rule.onNodeWithText(text(Res.string.tag_filter_clear)).performClick()

        assertEquals(listOf("tag:home", "matchAll:false", "clearTags"), calls)
    }

    @Test
    fun aListWithoutTagsHasNoFilterRow() {
        show()

        rule.onAllNodesWithText(text(Res.string.tag_filter_clear)).assertCountEquals(0)
    }

    private fun show(initial: NoteListUiState = NoteListUiState(isLoaded = true, isSyncing = true)) {
        state = initial
        rule.setContent {
            backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            WritaTheme { NotesScreen(state, actions, navigation) }
        }
    }

    private var backDispatcher: OnBackPressedDispatcher? = null

    private fun pressBack() {
        rule.runOnUiThread { checkNotNull(backDispatcher).onBackPressed() }
        rule.waitForIdle()
    }

    private fun note(
        id: Long,
        title: String = "Note $id",
        content: String? = "Body of $id",
        tags: List<String> = emptyList(),
        pinned: Boolean = false,
        updatedAt: String? = null,
        syncState: SyncState = SyncState.Synced,
    ) = Note(id, title, content, tags, pinned, false, "2026-11-01T10:00:00+00:00", updatedAt, null, syncState)

    private fun items(vararg notes: Note) = notes.map { NoteListItem(it.id, it) }

    private fun stateWith(
        vararg notes: Note,
        change: (NoteListUiState) -> NoteListUiState = { it },
    ) = change(NoteListUiState(items = items(*notes), isLoaded = true, isSyncing = true))

    // ---------------------------- the rows ----------------------------

    @Test
    fun aRowShowsTheTitleAPreviewTheTagsAndTheDate() {
        show(stateWith(note(1, title = "Shopping", content = "milk and eggs", tags = listOf("home", "weekly"))))

        rule.onNodeWithText("Shopping").assertIsDisplayed()
        rule.onNodeWithText("milk and eggs").assertIsDisplayed()
        rule.onNodeWithText("#home  #weekly").assertIsDisplayed()
        rule.onNodeWithText("2026", substring = true).assertIsDisplayed()
    }

    @Test
    fun anEditedNoteSaysWhenItWasEdited() {
        show(stateWith(note(1, updatedAt = "2026-11-05T10:00:00+00:00")))

        rule.onNodeWithText(text(Res.string.notes_edited, "").trim(), substring = true).assertIsDisplayed()
    }

    // ---------------------------- pinned and unpinned ----------------------------

    private fun top(text: String) = rule.onNodeWithText(text).getUnclippedBoundsInRoot().top

    @Test
    fun pinnedNotesGoUnderAPinnedHeadingAndTheRestUnderUnpinned() {
        show(stateWith(note(1, title = "Pinned one", pinned = true), note(2, title = "Plain one")))
        val pinned = text(Res.string.notes_section_pinned)
        val unpinned = text(Res.string.notes_section_unpinned)

        rule.onNodeWithText(pinned).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        rule.onNodeWithText(unpinned).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        assertTrue(top(pinned) < top("Pinned one"))
        assertTrue(top("Pinned one") < top(unpinned))
        assertTrue(top(unpinned) < top("Plain one"))
    }

    @Test
    fun theHeadingTakesThePlaceOfThePinIcon() {
        show(stateWith(note(1, pinned = true), note(2)))

        rule.onAllNodesWithContentDescription(text(Res.string.notes_pinned)).assertCountEquals(0)
    }

    @Test
    fun withNothingPinnedThereAreNoHeadings() {
        show(stateWith(note(1), note(2)))

        rule.onAllNodesWithText(text(Res.string.notes_section_pinned)).assertCountEquals(0)
        rule.onAllNodesWithText(text(Res.string.notes_section_unpinned)).assertCountEquals(0)
    }

    @Test
    fun withEverythingPinnedThereIsOnlyThePinnedHeading() {
        show(stateWith(note(1, pinned = true), note(2, pinned = true)))

        rule.onNodeWithText(text(Res.string.notes_section_pinned)).assertIsDisplayed()
        rule.onAllNodesWithText(text(Res.string.notes_section_unpinned)).assertCountEquals(0)
    }

    @Test
    fun unsentAndFailedNotesSaySoToo() {
        show(stateWith(note(1, syncState = SyncState.Pending), note(2, syncState = SyncState.Failed), note(3)))

        rule.onNodeWithText(text(Res.string.notes_sync_pending), substring = true).assertIsDisplayed()
        rule.onNodeWithText(text(Res.string.notes_sync_failed), substring = true).assertIsDisplayed()
    }

    @Test
    fun aNoteWithoutContentShowsJustItsTitle() {
        show(stateWith(note(1, title = "Only a title", content = null)))

        rule.onNodeWithText("Only a title").assertIsDisplayed()
    }

    @Test
    fun tappingARowOpensThatNote() {
        show(stateWith(note(1), note(2)))

        rule.onNodeWithText("Note 2").performClick()

        assertEquals(listOf("open:2"), calls)
    }

    @Test
    fun theAddButtonsMenuCreatesANoteAChecklistOrANotebook() {
        show()

        for (item in listOf(
            Res.string.notes_new_note_item,
            Res.string.notes_new_checklist_item,
            Res.string.notes_new_notebook_item,
        )) {
            rule.onNodeWithContentDescription(text(Res.string.notes_add_note)).performClick()
            rule.onNodeWithText(text(item)).performClick()
            rule.waitForIdle()
        }

        assertEquals(listOf("create", "checklist", "notebook"), calls)
    }

    @Test
    fun backClosesTheAddMenu() {
        show()
        rule.onNodeWithContentDescription(text(Res.string.notes_add_note)).performClick()
        rule.onNodeWithText(text(Res.string.notes_new_checklist_item)).assertIsDisplayed()

        pressBack()

        rule.onNodeWithContentDescription(text(Res.string.notes_add_note)).assertIsDisplayed()
        rule.onAllNodesWithText(text(Res.string.notes_new_checklist_item)).assertCountEquals(0)
        assertEquals(emptyList<String>(), calls)
    }

    // ---------------------------- empty and loading ----------------------------

    @Test
    fun anEmptyListSaysWhy() {
        val expected =
            mapOf(
                EmptyReason.NoNotes to text(Res.string.notes_empty),
                EmptyReason.NoMatchForSearch("milk") to text(Res.string.notes_empty_search, "milk"),
                EmptyReason.NoMatchForTag("home") to text(Res.string.notes_empty_tag, "home"),
                EmptyReason.LoadFailed to text(Res.string.notes_empty_offline),
            )
        show()

        for ((reason, message) in expected) {
            rule.runOnUiThread { state = NoteListUiState(isLoaded = true, emptyReason = reason) }
            rule.onNodeWithText(message).assertIsDisplayed()
        }
    }

    @Test
    fun nothingIsSaidAboutAnEmptyListWhileTheNotesAreStillLoading() {
        show(NoteListUiState(isLoaded = false, emptyReason = null))

        rule.onAllNodesWithText(text(Res.string.notes_empty)).assertCountEquals(0)
    }

    @Test
    fun theLoadingStateShowsWhileTheNotesAreRead() {
        show(NoteListUiState(isLoaded = false))

        rule.onNodeWithText(text(Res.string.notes_loading)).assertIsDisplayed()
    }

    @Test
    fun loadingIsNotShownOnceTheNotesAreRead() {
        show(NoteListUiState(isLoaded = true, emptyReason = EmptyReason.NoNotes))

        rule.onAllNodesWithText(text(Res.string.notes_loading)).assertCountEquals(0)
    }

    @Test
    fun whenNothingCouldBeLoadedTheEmptyStateOffersToTryAgain() {
        show(NoteListUiState(isLoaded = true, emptyReason = EmptyReason.LoadFailed))

        rule.onNodeWithText(text(Res.string.notes_retry)).performClick()

        assertEquals(listOf("refresh"), calls)
    }

    @Test
    fun otherEmptyStatesHaveNoRetryButton() {
        show(NoteListUiState(isLoaded = true, emptyReason = EmptyReason.NoNotes))

        rule.onAllNodesWithText(text(Res.string.notes_retry)).assertCountEquals(0)
    }

    // ---------------------------- the toolbar ----------------------------

    @Test
    fun theToolbarHasTheDrawerSearchAndSortAndNoMenu() {
        show()

        rule.onNodeWithContentDescription(text(Res.string.drawer_open)).assertIsDisplayed()
        rule.onNodeWithText(text(Res.string.notes_search_hint)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(Res.string.notes_menu_sort)).assertIsDisplayed()
        rule.onAllNodesWithContentDescription(text(Res.string.notes_menu_more)).assertCountEquals(0)
    }

    @Test
    fun theMenuButtonOpensTheDrawer() {
        show()

        rule.onNodeWithContentDescription(text(Res.string.drawer_open)).performClick()

        assertEquals(listOf("drawer"), calls)
    }

    @Test
    fun aCardShowsAtMostThreeTagsAndHowManyMoreThereAre() {
        show(stateWith(note(1, tags = listOf("a", "b", "c", "d", "e"))))

        rule.onNodeWithText("#a  #b  #c  " + text(Res.string.notes_more_tags, 2)).assertIsDisplayed()
    }

    // ---------------------------- the banner ----------------------------

    @Test
    fun noBannerWhenEverythingIsFine() {
        show(stateWith(note(1)))

        rule.onAllNodes(hasText("Showing saved notes", substring = true)).assertCountEquals(0)
    }

    @Test
    fun everyFailureHasItsOwnBanner() {
        val expected =
            mapOf(
                RefreshFailure.Offline to Res.string.notes_banner_offline,
                RefreshFailure.Server to Res.string.notes_banner_server,
                RefreshFailure.SecureConnection to Res.string.notes_banner_secure,
                RefreshFailure.Unavailable to Res.string.notes_banner_unavailable,
                RefreshFailure.Other to Res.string.notes_banner_other,
            )
        show()

        for ((reason, message) in expected) {
            rule.runOnUiThread { state = NoteListUiState(isLoaded = true, banner = NotesBanner.RefreshFailed(reason)) }
            rule.onNodeWithText(text(message)).assertIsDisplayed()
        }
    }

    @Test
    fun theBannerCountsTheChangesWaitingToUpload() {
        show(NoteListUiState(isLoaded = true, banner = NotesBanner.UnsentChanges(1)))
        rule
            .onNodeWithText(
                text(Res.plurals.notes_banner_unsent, 1, 1),
            ).assertIsDisplayed()

        rule.runOnUiThread { state = NoteListUiState(isLoaded = true, banner = NotesBanner.UnsentChanges(3)) }

        rule
            .onNodeWithText(
                text(Res.plurals.notes_banner_unsent, 3, 3),
            ).assertIsDisplayed()
    }

    @Test
    fun tappingTheBannerTriesAgain() {
        show(NoteListUiState(isLoaded = true, banner = NotesBanner.RefreshFailed(RefreshFailure.Offline)))

        rule.onNodeWithText(text(Res.string.notes_banner_offline)).performClick()

        assertEquals(listOf("refresh"), calls)
    }

    // ---------------------------- a tag view ----------------------------

    @Test
    fun aTagViewIsTitledWithTheTag() {
        show(stateWith(note(1, tags = listOf("home"))).copy(tag = "home"))

        // The note's own tags read "#home" too; the title is the heading.
        val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        rule
            .onNode(
                hasText(text(Res.string.notes_tag_title, "home"), substring = false) and heading,
            ).assertIsDisplayed()
        rule.onAllNodesWithText(text(Res.string.notes_title)).assertCountEquals(0)
    }

    @Test
    fun aTagViewLeadsBackInsteadOfOpeningTheDrawer() {
        show(stateWith(note(1, tags = listOf("home"))).copy(tag = "home"))

        rule.onAllNodesWithContentDescription(text(Res.string.drawer_open)).assertCountEquals(0)
        rule.onNodeWithContentDescription(text(Res.string.navigate_up)).performClick()

        assertEquals(listOf("back"), calls)
    }

    @Test
    fun anEmptyTagViewSaysWhichTag() {
        show(NoteListUiState(isLoaded = true, tag = "home", emptyReason = EmptyReason.NoMatchForTag("home")))

        rule.onNodeWithText(text(Res.string.notes_empty_tag, "home")).assertIsDisplayed()
    }

    private val isSelected = SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)

    // ---------------------------- search ----------------------------

    @Test
    fun tappingTheSearchFieldOpensTheSearch() {
        show()

        rule.onNodeWithText(text(Res.string.notes_search_hint)).performClick()

        assertEquals(listOf("searchOpen"), calls)
    }

    @Test
    fun anOpenSearchShowsTheTextAndTypingChangesIt() {
        show(NoteListUiState(isLoaded = true, isSearchOpen = true, search = "mil"))

        rule.onNode(hasSetTextAction()).assert(hasText("mil", substring = true))
        rule.onNode(hasSetTextAction()).performTextInput("k")

        assertEquals(listOf("search:milk"), calls.filter { it.startsWith("search:") })
    }

    @Test
    fun anOpenSearchReplacesTheTitleAndCanBeClosed() {
        show(NoteListUiState(isLoaded = true, isSearchOpen = true))

        rule.onAllNodesWithText(text(Res.string.notes_title)).assertCountEquals(0)
        rule.onNodeWithContentDescription(text(Res.string.notes_search_close)).performClick()

        assertEquals(listOf("searchClose"), calls)
    }

    @Test
    fun anOpenSearchHasAHint() {
        show(NoteListUiState(isLoaded = true, isSearchOpen = true))

        rule.onNodeWithText(text(Res.string.notes_search_hint)).assertIsDisplayed()
    }

    // ---------------------------- menus ----------------------------

    @Test
    fun theSearchBarCarriesTheNotesHeading() {
        show()

        rule
            .onNodeWithContentDescription(text(Res.string.notes_title))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun aTagViewsTitleIsAHeading() {
        show(NoteListUiState(isLoaded = true, tag = "work"))

        rule.onNodeWithText("#work").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun sortOpensAMenuWithTheCurrentChoiceSelectedAndChoosingApplies() {
        show(NoteListUiState(isLoaded = true, sort = Sort.OLDEST))

        rule.onNodeWithContentDescription(text(Res.string.notes_menu_sort)).performClick()

        rule.onNodeWithText(text(Res.string.notes_sort_oldest)).assertIsSelected()
        rule.onNodeWithText(text(Res.string.notes_sort_newest)).assert(!isSelected)

        rule.onNodeWithText(text(Res.string.notes_sort_title_za)).performClick()

        assertEquals(listOf("sort:TITLE_ZA"), calls)
        rule.onAllNodesWithText(text(Res.string.notes_sort_newest)).assertCountEquals(0)
    }

    // ---------------------------- gestures ----------------------------

    @Test
    fun signingOutIsInTheSettingsNotTheList() {
        show(NoteListUiState(isLoaded = true, isSyncing = true))

        rule.onAllNodesWithText(text(Res.string.settings_sign_out)).assertCountEquals(0)
    }

    @Test
    fun withoutAnAccountPullingDownDoesNothingAndThereIsNoSyncAction() {
        show(stateWith(note(1), note(2)) { it.copy(isSyncing = false) })

        rule.onNode(hasSetTextAction()).assert(SemanticsMatcher.keyNotDefined(SemanticsActions.CustomActions))
        rule.onRoot().performTouchInput { swipeDown(startY = height * 0.25f, endY = height * 0.85f) }
        rule.waitForIdle()

        assertTrue(calls.none { it == "refresh" })
    }

    @Test
    fun withAnAccountPullingDownSyncs() {
        show(stateWith(note(1), note(2)))

        rule.onRoot().performTouchInput { swipeDown(startY = height * 0.25f, endY = height * 0.85f) }
        rule.waitForIdle()

        assertTrue(calls.contains("refresh"))
    }

    @Test
    fun aScreenReaderCanSyncFromTheSearchField() {
        show(stateWith(note(1), note(2)))

        val action =
            rule
                .onNode(hasSetTextAction())
                .fetchSemanticsNode()
                .config[SemanticsActions.CustomActions]
                .single()
        rule.runOnUiThread { action.action() }

        assertEquals(text(Res.string.settings_sync_now), action.label)
        assertTrue(calls.contains("refresh"))
    }

    @Test
    fun newNoteLeavesWhileScrollingDownAndComesBackScrollingUp() {
        show(stateWith(*(1L..30L).map { note(it) }.toTypedArray()))
        val label = text(Res.string.notes_add_note)
        rule.onNodeWithContentDescription(label).assertIsDisplayed()

        // With the finger, as a user scrolls: a jump to an item is not a scroll in either direction.
        rule.onNode(hasScrollToIndexAction()).performTouchInput { repeat(3) { swipeUp() } }
        rule.waitForIdle()
        rule.waitUntil(5_000) { rule.onAllNodesWithContentDescription(label).fetchSemanticsNodes().isEmpty() }

        rule.onNode(hasScrollToIndexAction()).performTouchInput { swipeDown() }
        rule.waitUntil(5_000) { rule.onAllNodesWithContentDescription(label).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Drags a note a short way towards its start, slowly, so it stops open instead of going all the way. */
    private fun swipeOpen(title: String) {
        rule.onNodeWithText(title).performTouchInput {
            val distance = with(density) { SHORT_SWIPE.toPx() }
            swipeLeft(startX = right - 1f, endX = right - 1f - distance, durationMillis = 800)
        }
        rule.waitForIdle()
    }

    @Test
    fun aFullSwipeTowardsTheStartMovesTheNoteToTheTrashWithUndo() {
        show(stateWith(note(1), note(2)))

        rule.onNodeWithText("Note 1").performTouchInput { swipeLeft() }
        rule.waitForIdle()

        assertEquals(listOf("swipe:1"), calls)
    }

    @Test
    fun swipingTowardsTheEndDoesNothing() {
        show(stateWith(note(1)))

        rule.onNodeWithText("Note 1").performTouchInput { swipeRight() }
        rule.waitForIdle()

        assertTrue(calls.isEmpty())
        rule.onAllNodesWithContentDescription(text(Res.string.notes_action_archive)).assertCountEquals(0)
    }

    @Test
    fun tagsInTheSelectionBarOpensTheTagsOfTheSelectedNotes() {
        show(
            stateWith(note(1, tags = listOf("work")), note(2)) {
                it.copy(selected = setOf(1L, 2L), knownTags = listOf("work"))
            },
        )

        rule.onNodeWithContentDescription(text(Res.string.notes_action_tags)).performClick()

        rule.onNodeWithText(text(Res.string.tags_dialog_done)).assertIsDisplayed()
        // The dialog's row for the tag (the note's row shows it too).
        rule.onNode(hasText("#work") and isToggleable()).assertIsDisplayed()
        assertTrue("clearSelection" in calls)
    }

    @Test
    fun aShortSwipeRevealsPinArchiveAndTrash() {
        show(stateWith(note(1)))

        swipeOpen("Note 1")

        rule.onNodeWithContentDescription(text(Res.string.notes_action_pin)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(Res.string.notes_action_archive)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(Res.string.notes_action_trash)).assertIsDisplayed()
        assertTrue(calls.isEmpty())
    }

    @Test
    fun eachRevealedButtonDoesItsAction() {
        show(stateWith(note(1), note(2), note(3)))

        swipeOpen("Note 1")
        rule.onNodeWithContentDescription(text(Res.string.notes_action_pin)).performClick()
        rule.waitForIdle()
        swipeOpen("Note 2")
        rule.onNodeWithContentDescription(text(Res.string.notes_action_archive)).performClick()
        rule.waitForIdle()
        swipeOpen("Note 3")
        rule.onNodeWithContentDescription(text(Res.string.notes_action_trash)).performClick()

        assertEquals(listOf("pin:1:true", "archive:2", "swipe:3"), calls)
    }

    @Test
    fun aButtonClosesTheNoteAgain() {
        show(stateWith(note(1)))
        swipeOpen("Note 1")

        rule.onNodeWithContentDescription(text(Res.string.notes_action_pin)).performClick()
        rule.waitForIdle()

        rule.onAllNodesWithContentDescription(text(Res.string.notes_action_archive)).assertCountEquals(0)
    }

    @Test
    fun tappingAnOpenNoteClosesItInsteadOfOpeningIt() {
        show(stateWith(note(1)))
        swipeOpen("Note 1")

        rule.onNodeWithText("Note 1").performClick()
        rule.waitForIdle()

        assertTrue(calls.isEmpty())
        rule.onAllNodesWithContentDescription(text(Res.string.notes_action_archive)).assertCountEquals(0)
    }

    @Test
    fun openingAnotherNoteClosesTheFirst() {
        show(stateWith(note(1), note(2)))
        swipeOpen("Note 1")

        swipeOpen("Note 2")

        rule.onAllNodesWithContentDescription(text(Res.string.notes_action_archive)).assertCountEquals(1)
    }

    // ---------------------------- selecting notes ----------------------------

    private fun selected(count: Int) = text(Res.plurals.notes_selected, count, count)

    private fun openMore() = rule.onNodeWithContentDescription(text(Res.string.notes_menu_more)).performClick()

    @Test
    fun aLongPressSelectsTheNoteAndShowsTheSelectionBar() {
        show(stateWith(note(1), note(2)))

        rule.onNodeWithText("Note 2").performTouchInput { longClick() }

        assertEquals(listOf("toggle:2"), calls)
        rule.onNodeWithText(selected(1)).assertIsDisplayed()
        // One note: Pin and Share in the bar, the rest in ⋮.
        rule.onNodeWithContentDescription(text(Res.string.notes_action_pin)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(Res.string.notes_action_share)).assertIsDisplayed()
        rule.onAllNodesWithContentDescription(text(Res.string.notes_action_archive)).assertCountEquals(0)
        rule.onAllNodesWithContentDescription(text(Res.string.notes_add_note)).assertCountEquals(0)
        rule.onAllNodesWithText(text(Res.string.notes_search_hint)).assertCountEquals(0)
        rule.onNodeWithText("Note 2").assertIsOn()
        rule.onNodeWithText("Note 1").assertIsOff()
    }

    @Test
    fun aLongPressIsAnnouncedAsSelecting() {
        show(stateWith(note(1)))

        val label =
            rule
                .onNodeWithText("Note 1")
                .fetchSemanticsNode()
                .config[SemanticsActions.OnLongClick]
                .label

        assertEquals(text(Res.string.notes_select), label)
    }

    @Test
    fun whileSelectingATapSelectsInsteadOfOpening() {
        show(stateWith(note(1), note(2)) { it.copy(selected = setOf(1L)) })

        rule.onNodeWithText("Note 2").performClick()

        assertEquals(listOf("toggle:2"), calls)
        rule.onNodeWithText(selected(2)).assertIsDisplayed()
    }

    @Test
    fun whileSelectingANoteCannotBeSwipedOpen() {
        show(stateWith(note(1), note(2)) { it.copy(selected = setOf(1L)) })

        swipeOpen("Note 2")

        // No revealed button (Archive is in the selection bar's ⋮). With nothing dragging, the gesture may count as a
        // tap or a long press on the note (selecting it), but never as one of the swipe's actions.
        rule.onAllNodesWithContentDescription(text(Res.string.notes_action_archive)).assertCountEquals(0)
        assertTrue(calls.toString(), calls.all { it.startsWith("toggle:") })
    }

    @Test
    fun closeAndBackEndTheSelection() {
        show(stateWith(note(1)) { it.copy(selected = setOf(1L)) })

        rule.onNodeWithContentDescription(text(Res.string.notes_selection_close)).performClick()
        assertEquals(listOf("clearSelection"), calls)

        rule.runOnUiThread { state = state.copy(selected = setOf(1L)) }
        rule.waitForIdle()
        pressBack()
        assertEquals(listOf("clearSelection", "clearSelection"), calls)
        rule.onNodeWithContentDescription(text(Res.string.notes_add_note)).assertIsDisplayed()
    }

    @Test
    fun theBarActsOnTheSelection() {
        show(stateWith(note(1), note(2)) { it.copy(selected = setOf(1L, 2L)) })

        rule.onNodeWithContentDescription(text(Res.string.notes_action_pin)).performClick()
        openMore()
        rule.onNodeWithText(text(Res.string.notes_action_archive)).performClick()
        openMore()
        rule.onNodeWithText(text(Res.string.notes_action_trash)).performClick()

        assertEquals(listOf("pinSelected", "archiveSelected", "trashSelected"), calls)
        rule.onAllNodesWithText(text(Res.string.notes_trash_confirm_title)).assertCountEquals(0)
    }

    @Test
    fun theBarUnpinsOnlyWhenEverySelectedNoteIsPinned() {
        show(stateWith(note(1, pinned = true), note(2)) { it.copy(selected = setOf(1L, 2L)) })
        rule.onNodeWithContentDescription(text(Res.string.notes_action_pin)).assertIsDisplayed()

        rule.runOnUiThread { state = state.copy(selected = setOf(1L)) }
        rule.waitForIdle()

        rule.onNodeWithContentDescription(text(Res.string.notes_action_unpin)).assertIsDisplayed()
    }

    @Test
    fun shareAndCopyAreOnlyOfferedForOneNote() {
        show(stateWith(note(1), note(2)) { it.copy(selected = setOf(1L)) })
        rule.onNodeWithContentDescription(text(Res.string.notes_action_share)).assertIsDisplayed()
        openMore()
        rule.onNodeWithText(text(Res.string.notes_action_copy)).assertIsDisplayed()
        rule.onNodeWithText(text(Res.string.notes_select_all)).performClick()
        assertEquals(listOf("selectAll"), calls)

        rule.runOnUiThread { state = state.copy(selected = setOf(1L, 2L)) }
        rule.waitForIdle()

        // Several: no Share in the bar (Tags instead), and no Copy in ⋮.
        rule.onAllNodesWithContentDescription(text(Res.string.notes_action_share)).assertCountEquals(0)
        rule.onNodeWithContentDescription(text(Res.string.notes_action_tags)).assertIsDisplayed()
    }

    @Test
    fun copyingPutsTheNoteOnTheClipboardAndEndsTheSelection() {
        show(stateWith(note(1, title = "Shopping", content = "milk")) { it.copy(selected = setOf(1L)) })
        openMore()

        rule.onNodeWithText(text(Res.string.notes_action_copy)).performClick()
        rule.waitForIdle()

        assertEquals(listOf("clearSelection"), calls)
        val clip =
            rule.runOnUiThread {
                context.getSystemService(ClipboardManager::class.java).primaryClip
            }
        assertEquals("Shopping\n\nmilk", clip?.getItemAt(0)?.text.toString())
    }

    @Test
    fun retryAndDiscardAreOfferedOnlyWhenEverySelectedNoteFailed() {
        val failed = SyncState.Failed
        show(stateWith(note(1, syncState = failed), note(2)) { it.copy(selected = setOf(1L, 2L)) })

        rule.runOnUiThread {
            state =
                stateWith(
                    note(1, syncState = failed),
                    note(2, syncState = failed),
                ) { it.copy(selected = setOf(1L, 2L)) }
        }
        rule.waitForIdle()
        openMore()
        rule.onNodeWithText(text(Res.string.notes_action_retry)).performClick()
        assertEquals(listOf("retrySelected"), calls)
    }

    @Test
    fun discardingTheSelectionAsksFirstAndSaysHowMany() {
        val failed = SyncState.Failed
        show(stateWith(note(1, syncState = failed), note(2, syncState = failed)) { it.copy(selected = setOf(1L, 2L)) })
        openMore()

        rule.onNodeWithText(text(Res.string.notes_action_discard)).performClick()

        val message = text(Res.plurals.notes_discard_confirm_many, 2, 2)
        rule.onNodeWithText(message).assertIsDisplayed()
        assertTrue(calls.isEmpty())
        rule.onNodeWithText(text(Res.string.notes_action_discard)).performClick()
        assertEquals(listOf("discardSelected"), calls)
    }

    // ---------------------------- screen reader actions ----------------------------

    private fun customActionLabels(title: String) =
        rule
            .onNodeWithText(title)
            .fetchSemanticsNode()
            .config
            .getOrNull(SemanticsActions.CustomActions)
            .orEmpty()
            .map { it.label }

    private fun runCustomAction(
        title: String,
        label: String,
    ) {
        val action =
            rule
                .onNodeWithText(title)
                .fetchSemanticsNode()
                .config[SemanticsActions.CustomActions]
                .single { it.label == label }
        rule.runOnUiThread { action.action() }
        rule.waitForIdle()
    }

    @Test
    fun everyGestureHasAScreenReaderAction() {
        show(stateWith(note(1), note(2, syncState = SyncState.Failed)))

        assertEquals(
            listOf(
                text(Res.string.notes_action_trash),
                text(Res.string.notes_action_pin),
                text(Res.string.notes_action_archive),
                text(Res.string.notebook_move),
            ),
            customActionLabels("Note 1"),
        )
        assertEquals(
            listOf(
                text(Res.string.notes_action_trash),
                text(Res.string.notes_action_pin),
                text(Res.string.notes_action_archive),
                text(Res.string.notebook_move),
                text(Res.string.notes_action_retry),
                text(Res.string.notes_action_discard),
            ),
            customActionLabels("Note 2"),
        )
    }

    @Test
    fun theScreenReaderActionsDoWhatTheGesturesDo() {
        show(stateWith(note(1), note(2, pinned = true, syncState = SyncState.Failed)))

        runCustomAction("Note 1", text(Res.string.notes_action_trash))
        runCustomAction("Note 1", text(Res.string.notes_action_pin))
        runCustomAction("Note 1", text(Res.string.notes_action_archive))
        runCustomAction("Note 2", text(Res.string.notes_action_unpin))
        runCustomAction("Note 2", text(Res.string.notes_action_retry))

        assertEquals(listOf("swipe:1", "pin:1:true", "archive:1", "pin:2:false", "retry:2"), calls)
    }

    @Test
    fun discardingFromTheScreenReaderAlsoAsksFirst() {
        show(stateWith(note(1, syncState = SyncState.Failed)))

        runCustomAction("Note 1", text(Res.string.notes_action_discard))

        rule.onNodeWithText(text(Res.string.notes_discard_confirm_title)).assertIsDisplayed()
        assertTrue(calls.isEmpty())
    }

    // ---------------------------- snackbars ----------------------------

    private fun trashedOne() = text(Res.plurals.notes_trashed, 1, 1)

    @Test
    fun trashingSeveralNotesSaysHowMany() {
        show(stateWith(note(3)) { it.copy(pendingDelete = PendingDelete(setOf(1L, 2L))) })

        rule.onNodeWithText(text(Res.plurals.notes_trashed, 2, 2)).assertIsDisplayed()
    }

    @Test
    fun aSwipedNoteOffersUndoUntilTheViewModelEndsThePeriod() {
        show(stateWith(note(2)) { it.copy(pendingDelete = PendingDelete(setOf(1L))) })

        rule.onNodeWithText(trashedOne()).assertIsDisplayed()
        rule.onNodeWithText(text(Res.string.notes_undo)).performClick()

        assertEquals(listOf("undo"), calls)
    }

    @Test
    fun theUndoSnackbarDisappearsWhenThePeriodIsOver() {
        show(stateWith(note(2)) { it.copy(pendingDelete = PendingDelete(setOf(1L))) })
        rule.onNodeWithText(trashedOne()).assertIsDisplayed()

        rule.runOnUiThread { state = state.copy(pendingDelete = null) }
        rule.waitForIdle()

        rule.onAllNodesWithText(trashedOne()).assertCountEquals(0)
    }

    @Test
    fun aFailedActionIsExplainedOnceAndThenReportedAsShown() {
        show(stateWith(note(1)) { it.copy(message = NoteListMessage.ActionFailed) })

        rule.onNodeWithText(text(Res.string.notes_action_failed)).assertIsDisplayed()
        rule.waitUntil(WAIT_MS) { calls.contains("messageShown") }

        assertEquals(1, calls.count { it == "messageShown" })
    }

    @Test
    fun afterASignInTheListSaysHowManyNotesWereAddedToTheAccount() {
        show(stateWith(note(1)) { it.copy(message = NoteListMessage.AddedToAccount(3), isSyncing = true) })

        val added = text(Res.plurals.notes_added_to_account, 3, 3)
        rule.onNodeWithText(added).assertIsDisplayed()
        rule.waitUntil(WAIT_MS) { calls.contains("messageShown") }

        assertEquals(1, calls.count { it == "messageShown" })
    }

    // ---------------------------- the top of the list ----------------------------

    private fun manyNotes(
        count: Int,
        firstId: Long = 1,
    ) = (0 until count).map { note(firstId + it) }.toTypedArray()

    @Test
    fun aNewNoteAtTheTopIsShownWhenTheUserWasAlreadyAtTheTop() {
        show(stateWith(*manyNotes(30, firstId = 10)))
        rule.onNodeWithText("Note 10").assertIsDisplayed()

        rule.runOnUiThread { state = stateWith(note(1), *manyNotes(30, firstId = 10)) }
        rule.waitForIdle()

        rule.onNodeWithText("Note 1").assertIsDisplayed()
    }

    @Test
    fun aUserWhoScrolledDownIsNotPulledBackToTheTop() {
        show(stateWith(*manyNotes(30, firstId = 10)))
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex)).performScrollToIndex(15)
        rule.waitForIdle()
        rule.onAllNodesWithText("Note 10").assertCountEquals(0)

        rule.runOnUiThread { state = stateWith(note(1), *manyNotes(30, firstId = 10)) }
        rule.waitForIdle()

        rule.onAllNodesWithText("Note 1").assertCountEquals(0)
        rule.onAllNodesWithText("Note 10").assertCountEquals(0)
    }

    // ---------------------------- large text ----------------------------

    @Test
    fun theScreenWorksAtDoubleTheFontSize() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                WritaTheme {
                    NotesScreen(
                        stateWith(
                            note(
                                1,
                                title = "A fairly long note title that has to wrap or be cut",
                                tags = listOf("one", "two"),
                            ),
                        ),
                        actions,
                        navigation,
                    )
                }
            }
        }

        rule.onNodeWithText(text(Res.string.notes_search_hint)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(Res.string.notes_add_note)).assertIsDisplayed().performClick()
        rule.onNodeWithText(text(Res.string.notes_new_note_item)).performClick()
        rule.onNodeWithText("A fairly long note title", substring = true).performClick()

        assertEquals(listOf("create", "open:1"), calls)
    }

    @Test
    fun theIconsHaveDescriptions() {
        show()

        rule.onAllNodesWithContentDescription(text(Res.string.notes_menu_sort)).onFirst().assertIsDisplayed()
        rule.onAllNodesWithContentDescription(text(Res.string.drawer_open)).onFirst().assertIsDisplayed()
        rule.onAllNodesWithContentDescription(text(Res.string.notes_add_note)).onFirst().assertIsDisplayed()
    }

    private companion object {
        val SHORT_SWIPE = 150.dp
        const val WAIT_MS = 10_000L
    }
}

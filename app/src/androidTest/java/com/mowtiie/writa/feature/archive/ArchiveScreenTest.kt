package com.mowtiie.writa.feature.archive

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.platform.app.InstrumentationRegistry
import com.mowtiie.writa.core.ui.theme.WritaTheme
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.Sort
import com.mowtiie.writa.feature.notes.ui.NoteSearchActions
import com.mowtiie.writa.feature.notes.ui.NoteSearchState
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.archive_empty
import com.mowtiie.writa.shared.generated.resources.archive_title
import com.mowtiie.writa.shared.generated.resources.archive_unarchive
import com.mowtiie.writa.shared.generated.resources.drawer_open
import com.mowtiie.writa.shared.generated.resources.notes_action_copy
import com.mowtiie.writa.shared.generated.resources.notes_action_failed
import com.mowtiie.writa.shared.generated.resources.notes_action_share
import com.mowtiie.writa.shared.generated.resources.notes_action_trash
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.notes_empty_search
import com.mowtiie.writa.shared.generated.resources.notes_menu_more
import com.mowtiie.writa.shared.generated.resources.notes_menu_search
import com.mowtiie.writa.shared.generated.resources.notes_menu_sort
import com.mowtiie.writa.shared.generated.resources.notes_select_all
import com.mowtiie.writa.shared.generated.resources.notes_selected
import com.mowtiie.writa.shared.generated.resources.notes_selection_close
import com.mowtiie.writa.shared.generated.resources.notes_sort_title_az
import com.mowtiie.writa.shared.generated.resources.notes_trash_confirm_title_many
import com.mowtiie.writa.text
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ArchiveScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private var state by mutableStateOf(ArchiveUiState(isLoaded = true))
    private val calls = mutableListOf<String>()

    private val actions =
        ArchiveActions(
            onUnarchive = { calls += "unarchive:$it" },
            onMoveToTrash = { calls += "trash:$it" },
            onMessageShown = {
                calls += "shown"
                state = state.copy(actionFailed = false)
            },
        )

    private fun note(id: Long) =
        Note(id, "Note $id", "body $id", listOf("tag"), false, true, "2026-11-01T10:00:00+00:00", null, null)

    private fun show(initial: ArchiveUiState) {
        state = initial
        rule.setContent {
            WritaTheme {
                ArchiveScreen(
                    state,
                    actions,
                    onOpenNote = { calls += "open:$it" },
                    onOpenDrawer = { calls += "drawer" },
                    searchActions =
                        NoteSearchActions(
                            onOpen = { calls += "searchOpen" },
                            onSortSelected = { calls += "sort:$it" },
                        ),
                )
            }
        }
    }

    private fun withNotes() = ArchiveUiState(listOf(note(1), note(2)), isLoaded = true, total = 2)

    @Test
    fun searchAndSortAreInTheBarAsOnTheNotesList() {
        show(withNotes())

        rule.onNodeWithContentDescription(text(Res.string.notes_menu_search)).performClick()
        rule.onNodeWithContentDescription(text(Res.string.notes_menu_sort)).performClick()
        rule.onNodeWithText(text(Res.string.notes_sort_title_az)).performClick()

        assertEquals(listOf("searchOpen", "sort:${Sort.TITLE_AZ}"), calls)
    }

    @Test
    fun aSearchThatFindsNothingSaysSo() {
        show(ArchiveUiState(isLoaded = true, search = NoteSearchState("zebra", isSearchOpen = true), total = 2))

        rule.onNodeWithText(text(Res.string.notes_empty_search, "zebra")).assertIsDisplayed()
    }

    @Test
    fun theArchivedNotesAreListedUnderTheirTitle() {
        show(withNotes())

        rule.onNodeWithText(text(Res.string.archive_title)).assertIsDisplayed()
        rule.onNodeWithText("Note 1").assertIsDisplayed()
        rule.onNodeWithText("Note 2").assertIsDisplayed()
        rule.onAllNodesWithText(text(Res.string.archive_empty)).assertCountEquals(0)
    }

    @Test
    fun theTitleIsMarkedAsAHeading() {
        show(withNotes())

        rule
            .onNodeWithText(text(Res.string.archive_title))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun withoutArchivedNotesTheScreenSaysSo() {
        show(ArchiveUiState(isLoaded = true))

        rule.onNodeWithText(text(Res.string.archive_empty)).assertIsDisplayed()
    }

    @Test
    fun beforeTheNotesAreReadNothingIsSaidAboutBeingEmpty() {
        show(ArchiveUiState(isLoaded = false))

        rule.onAllNodesWithText(text(Res.string.archive_empty)).assertCountEquals(0)
    }

    @Test
    fun tappingANoteOpensIt() {
        show(withNotes())

        rule.onNodeWithText("Note 2").performClick()

        assertEquals(listOf("open:2"), calls)
    }

    @Test
    fun theMenuButtonOpensTheDrawer() {
        show(withNotes())

        rule.onNodeWithContentDescription(text(Res.string.drawer_open)).performClick()

        assertEquals(listOf("drawer"), calls)
    }

    private fun selected(count: Int) = text(Res.plurals.notes_selected, count, count)

    private fun longPress(title: String) = rule.onNodeWithText(title).performTouchInput { longClick() }

    @Test
    fun aLongPressSelectsAndTheBarUnarchives() {
        show(withNotes())

        longPress("Note 1")
        rule.onNodeWithText(selected(1)).assertIsDisplayed()
        rule.onNodeWithText("Note 1").assertIsOn()
        rule.onNodeWithContentDescription(text(Res.string.archive_unarchive)).performClick()

        assertEquals(listOf("unarchive:[1]"), calls)
        rule.onNodeWithText(text(Res.string.archive_title)).assertIsDisplayed()
    }

    @Test
    fun whileSelectingATapSelectsInsteadOfOpening() {
        show(withNotes())
        longPress("Note 1")

        rule.onNodeWithText("Note 2").performClick()

        assertTrue(calls.isEmpty())
        rule.onNodeWithText(selected(2)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(Res.string.archive_unarchive)).performClick()
        assertEquals(listOf("unarchive:[1, 2]"), calls)
    }

    @Test
    fun movingSeveralToTheTrashAsksFirstWithTheirNumber() {
        show(withNotes())
        longPress("Note 1")
        rule.onNodeWithText("Note 2").performClick()

        rule.onNodeWithContentDescription(text(Res.string.notes_action_trash)).performClick()
        val title = text(Res.plurals.notes_trash_confirm_title_many, 2, 2)
        rule.onNodeWithText(title).assertIsDisplayed()
        assertTrue(calls.isEmpty())

        rule.onNodeWithText(text(Res.string.notes_action_trash)).performClick()

        assertEquals(listOf("trash:[1, 2]"), calls)
        rule.onAllNodesWithText(selected(2)).assertCountEquals(0)
    }

    @Test
    fun cancellingTheConfirmationKeepsTheSelection() {
        show(withNotes())
        longPress("Note 1")

        rule.onNodeWithContentDescription(text(Res.string.notes_action_trash)).performClick()
        rule.onNodeWithText(text(Res.string.notes_confirm_cancel)).performClick()

        assertTrue(calls.isEmpty())
        rule.onNodeWithText(selected(1)).assertIsDisplayed()
    }

    @Test
    fun oneSelectedNoteCanBeSharedOrCopiedAndAllCanBeSelected() {
        show(withNotes())
        longPress("Note 1")

        rule.onNodeWithContentDescription(text(Res.string.notes_menu_more)).performClick()
        rule.onNodeWithText(text(Res.string.notes_action_share)).assertIsDisplayed()
        rule.onNodeWithText(text(Res.string.notes_action_copy)).assertIsDisplayed()
        rule.onNodeWithText(text(Res.string.notes_select_all)).performClick()

        rule.onNodeWithText(selected(2)).assertIsDisplayed()
        // Two selected, both of them: no Share, Copy or Select all, so no ⋮.
        rule.onAllNodesWithContentDescription(text(Res.string.notes_menu_more)).assertCountEquals(0)
    }

    @Test
    fun closingTheBarEndsTheSelection() {
        show(withNotes())
        longPress("Note 1")

        rule.onNodeWithContentDescription(text(Res.string.notes_selection_close)).performClick()

        rule.onNodeWithText(text(Res.string.archive_title)).assertIsDisplayed()
        rule.onNodeWithText("Note 1").performClick()
        assertEquals(listOf("open:1"), calls)
    }

    @Test
    fun screenReadersGetTheSameActionsOnTheNote() {
        show(withNotes())

        val labels =
            rule
                .onNodeWithText("Note 1")
                .fetchSemanticsNode()
                .config[SemanticsActions.CustomActions]
                .map { it.label }

        assertEquals(listOf(text(Res.string.archive_unarchive), text(Res.string.notes_action_trash)), labels)
    }

    @Test
    fun aFailedChangeIsAnnouncedOnceAndThenCleared() {
        show(withNotes().copy(actionFailed = true))

        rule.onNodeWithText(text(Res.string.notes_action_failed)).assertIsDisplayed()
        rule.waitUntil(timeoutMillis = SNACKBAR_WAIT_MS) { calls == listOf("shown") }
    }

    private companion object {
        const val SNACKBAR_WAIT_MS = 10_000L
    }
}

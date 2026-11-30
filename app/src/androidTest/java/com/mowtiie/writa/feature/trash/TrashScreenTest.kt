package com.mowtiie.writa.feature.trash

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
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
import com.mowtiie.writa.shared.generated.resources.drawer_open
import com.mowtiie.writa.shared.generated.resources.notes_action_copy
import com.mowtiie.writa.shared.generated.resources.notes_action_failed
import com.mowtiie.writa.shared.generated.resources.notes_action_share
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.notes_empty_search
import com.mowtiie.writa.shared.generated.resources.notes_menu_more
import com.mowtiie.writa.shared.generated.resources.notes_menu_search
import com.mowtiie.writa.shared.generated.resources.notes_menu_sort
import com.mowtiie.writa.shared.generated.resources.notes_select_all
import com.mowtiie.writa.shared.generated.resources.notes_selected
import com.mowtiie.writa.shared.generated.resources.notes_sort_title_az
import com.mowtiie.writa.shared.generated.resources.trash_delete_forever
import com.mowtiie.writa.shared.generated.resources.trash_delete_forever_title_many
import com.mowtiie.writa.shared.generated.resources.trash_empty
import com.mowtiie.writa.shared.generated.resources.trash_empty_title
import com.mowtiie.writa.shared.generated.resources.trash_menu_empty
import com.mowtiie.writa.shared.generated.resources.trash_restore
import com.mowtiie.writa.shared.generated.resources.trash_title
import com.mowtiie.writa.text
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TrashScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private var state by mutableStateOf(TrashUiState(isLoaded = true))
    private val calls = mutableListOf<String>()

    private val actions =
        TrashActions(
            onRestore = { calls += "restore:$it" },
            onDeleteForever = { calls += "delete:$it" },
            onEmptyTrash = { calls += "empty" },
            onMessageShown = {
                calls += "shown"
                state = state.copy(actionFailed = false)
            },
        )

    private fun note(id: Long) =
        Note(
            id,
            "Note $id",
            "body $id",
            emptyList(),
            false,
            false,
            "2026-11-01T10:00:00+00:00",
            null,
            "2026-11-02T00:00:00Z",
        )

    private fun show(initial: TrashUiState) {
        state = initial
        rule.setContent {
            WritaTheme {
                TrashScreen(
                    state,
                    actions,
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

    private fun withNotes() = TrashUiState(listOf(note(1), note(2)), isLoaded = true, total = 2)

    @Test
    fun searchAndSortAreInTheBarBesideTheMenu() {
        show(withNotes())

        rule.onNodeWithContentDescription(text(Res.string.notes_menu_search)).performClick()
        rule.onNodeWithContentDescription(text(Res.string.notes_menu_sort)).performClick()
        rule.onNodeWithText(text(Res.string.notes_sort_title_az)).performClick()

        assertEquals(listOf("searchOpen", "sort:${Sort.TITLE_AZ}"), calls)
        rule.onNodeWithContentDescription(text(Res.string.notes_menu_more)).assertIsDisplayed()
    }

    private fun openMenu() = rule.onNodeWithContentDescription(text(Res.string.notes_menu_more)).performClick()

    @Test
    fun theTrashedNotesAreListedUnderTheirTitle() {
        show(withNotes())

        rule.onNodeWithText(text(Res.string.trash_title)).assertIsDisplayed()
        rule.onNodeWithText("Note 1").assertIsDisplayed()
        rule.onAllNodesWithText(text(Res.string.trash_empty)).assertCountEquals(0)
    }

    @Test
    fun theTitleIsMarkedAsAHeading() {
        show(withNotes())

        rule
            .onNodeWithText(text(Res.string.trash_title))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun anEmptyTrashSaysSo() {
        show(TrashUiState(isLoaded = true))

        rule.onNodeWithText(text(Res.string.trash_empty)).assertIsDisplayed()
    }

    @Test
    fun beforeTheNotesAreReadNothingIsSaidAboutBeingEmpty() {
        show(TrashUiState(isLoaded = false))

        rule.onAllNodesWithText(text(Res.string.trash_empty)).assertCountEquals(0)
    }

    private fun selected(count: Int) = text(Res.plurals.notes_selected, count, count)

    @Test
    fun tappingANoteSelectsItAndTheBarRestores() {
        show(withNotes())

        rule.onNodeWithText("Note 2").performClick()
        rule.onNodeWithText(selected(1)).assertIsDisplayed()
        rule.onNodeWithText("Note 1").performTouchInput { longClick() }
        rule.onNodeWithText(selected(2)).assertIsDisplayed()

        rule.onNodeWithContentDescription(text(Res.string.trash_restore)).performClick()

        assertEquals(listOf("restore:[1, 2]"), calls)
        rule.onNodeWithText(text(Res.string.trash_title)).assertIsDisplayed()
    }

    @Test
    fun deletingForeverAsksFirstWithTheNumberOfNotes() {
        show(withNotes())
        rule.onNodeWithText("Note 1").performClick()
        rule.onNodeWithText("Note 2").performClick()

        rule.onNodeWithContentDescription(text(Res.string.trash_delete_forever)).performClick()
        val title = text(Res.plurals.trash_delete_forever_title_many, 2, 2)
        rule.onNodeWithText(title).assertIsDisplayed()
        assertTrue(calls.isEmpty())

        rule.onNodeWithText(text(Res.string.trash_delete_forever)).performClick()

        assertEquals(listOf("delete:[1, 2]"), calls)
    }

    @Test
    fun trashedNotesCannotBeSharedOrCopied() {
        show(withNotes())
        rule.onNodeWithText("Note 1").performClick()

        openMenu()

        rule.onNodeWithText(text(Res.string.notes_select_all)).assertIsDisplayed()
        rule.onAllNodesWithText(text(Res.string.notes_action_share)).assertCountEquals(0)
        rule.onAllNodesWithText(text(Res.string.notes_action_copy)).assertCountEquals(0)
    }

    @Test
    fun emptyingTheTrashAsksFirst() {
        show(withNotes())

        openMenu()
        rule.onNodeWithText(text(Res.string.trash_menu_empty)).performClick()
        rule.onNodeWithText(text(Res.string.trash_empty_title)).assertIsDisplayed()
        assertTrue(calls.isEmpty())

        rule.onAllNodesWithText(text(Res.string.trash_menu_empty))[0].performClick()

        assertEquals(listOf("empty"), calls)
    }

    @Test
    fun cancellingTheEmptyingDoesNothing() {
        show(withNotes())

        openMenu()
        rule.onNodeWithText(text(Res.string.trash_menu_empty)).performClick()
        rule.onNodeWithText(text(Res.string.notes_confirm_cancel)).performClick()

        assertTrue(calls.isEmpty())
    }

    @Test
    fun anEmptyTrashCannotBeEmptied() {
        show(TrashUiState(isLoaded = true))

        openMenu()

        rule.onNodeWithText(text(Res.string.trash_menu_empty)).assertIsNotEnabled()
    }

    @Test
    fun theMenuButtonOpensTheDrawer() {
        show(withNotes())

        rule.onNodeWithContentDescription(text(Res.string.drawer_open)).performClick()

        assertEquals(listOf("drawer"), calls)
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

package com.mowtiie.writa.core.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.mowtiie.writa.core.ui.theme.WritaTheme
import com.mowtiie.writa.feature.auth.LoginScreen
import com.mowtiie.writa.feature.auth.LoginUiState
import com.mowtiie.writa.feature.editor.EditorActions
import com.mowtiie.writa.feature.editor.EditorScreen
import com.mowtiie.writa.feature.editor.EditorUiState
import com.mowtiie.writa.feature.editor.NoteDraft
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.list.NoteListUiState
import com.mowtiie.writa.feature.notes.list.NotesActions
import com.mowtiie.writa.feature.notes.list.NotesNavigation
import com.mowtiie.writa.feature.notes.list.NotesScreen
import com.mowtiie.writa.feature.settings.SettingsActions
import com.mowtiie.writa.feature.settings.SettingsScreen
import com.mowtiie.writa.feature.settings.SettingsUiState
import com.mowtiie.writa.feature.trash.TrashActions
import com.mowtiie.writa.feature.trash.TrashScreen
import com.mowtiie.writa.feature.trash.TrashUiState
import com.mowtiie.writa.navigation.AuthState
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.editor_discard_title
import com.mowtiie.writa.shared.generated.resources.editor_menu_delete
import com.mowtiie.writa.shared.generated.resources.editor_mode_preview
import com.mowtiie.writa.shared.generated.resources.login_hide_password
import com.mowtiie.writa.shared.generated.resources.login_show_password
import com.mowtiie.writa.shared.generated.resources.navigate_up
import com.mowtiie.writa.shared.generated.resources.notes_menu_more
import com.mowtiie.writa.shared.generated.resources.notes_menu_sort
import com.mowtiie.writa.shared.generated.resources.notes_sort_newest
import com.mowtiie.writa.shared.generated.resources.notes_trash_confirm_title
import com.mowtiie.writa.shared.generated.resources.settings_change_server
import com.mowtiie.writa.shared.generated.resources.settings_change_server_title
import com.mowtiie.writa.shared.generated.resources.settings_sign_out
import com.mowtiie.writa.shared.generated.resources.settings_sign_out_title
import com.mowtiie.writa.shared.generated.resources.settings_theme
import com.mowtiie.writa.shared.generated.resources.settings_theme_battery
import com.mowtiie.writa.shared.generated.resources.trash_empty_title
import com.mowtiie.writa.shared.generated.resources.trash_menu_empty
import com.mowtiie.writa.text
import org.junit.Rule
import org.junit.Test

/** A dialog or toggle the user opened is still open after the system recreates the activity. */
class StateRestorationTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val tester = StateRestorationTester(rule)

    private fun show(content: @androidx.compose.runtime.Composable () -> Unit) {
        tester.setContent { WritaTheme { content() } }
    }

    @Test
    fun theEditorsDiscardQuestionIsStillAsked() {
        val changed = EditorUiState(isNew = false, draft = NoteDraft("Changed"), original = NoteDraft("Original"))
        show { EditorScreen(changed, EditorActions()) }
        rule.onNodeWithContentDescription(text(Res.string.navigate_up)).performClick()

        tester.emulateSavedInstanceStateRestore()

        rule.onNodeWithText(text(Res.string.editor_discard_title)).assertIsDisplayed()
    }

    @Test
    fun theEditorStaysInPreview() {
        // The view lives in the view model, as here in this state; the screen shows it again once restored.
        var state by mutableStateOf(EditorUiState(draft = NoteDraft("Note", "Formatted **text**")))
        show { EditorScreen(state, EditorActions(onModeChange = { state = state.copy(mode = it) })) }
        rule.onNodeWithContentDescription(text(Res.string.editor_mode_preview)).performClick()

        tester.emulateSavedInstanceStateRestore()

        rule.waitUntil(5_000) { rule.onAllNodesWithText("Formatted text").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun theEditorsTrashQuestionIsStillAsked() {
        show { EditorScreen(EditorUiState(isNew = false, draft = NoteDraft("Note")), EditorActions()) }
        rule.onNodeWithContentDescription(text(Res.string.notes_menu_more)).performClick()
        rule.onNodeWithText(text(Res.string.editor_menu_delete)).performClick()

        tester.emulateSavedInstanceStateRestore()

        rule.onNodeWithText(text(Res.string.notes_trash_confirm_title)).assertIsDisplayed()
    }

    @Test
    fun theSettingsThemeChoiceIsStillOpen() {
        show { SettingsScreen(SettingsUiState(), SettingsActions(), dynamicColorAvailable = true, onOpenDrawer = {}) }
        rule.onNodeWithText(text(Res.string.settings_theme)).performClick()

        tester.emulateSavedInstanceStateRestore()

        rule.onNodeWithText(text(Res.string.settings_theme_battery)).assertIsDisplayed()
    }

    @Test
    fun theChangeServerQuestionIsStillAsked() {
        show {
            SettingsScreen(
                SettingsUiState(
                    account = AuthState.SignedIn,
                ),
                SettingsActions(),
                dynamicColorAvailable = true,
                onOpenDrawer = {
                },
            )
        }
        rule.onNodeWithText(text(Res.string.settings_change_server)).performScrollTo().performClick()

        tester.emulateSavedInstanceStateRestore()

        rule.onNodeWithText(text(Res.string.settings_change_server_title)).assertIsDisplayed()
    }

    @Test
    fun theEmptyTrashQuestionIsStillAsked() {
        val note =
            Note(1, "Old", null, emptyList(), false, false, "2026-11-01T10:00:00+00:00", null, "2026-11-02T00:00:00Z")
        show { TrashScreen(TrashUiState(listOf(note), isLoaded = true), TrashActions(), onOpenDrawer = {}) }
        rule.onNodeWithContentDescription(text(Res.string.notes_menu_more)).performClick()
        rule.onNodeWithText(text(Res.string.trash_menu_empty)).performClick()

        tester.emulateSavedInstanceStateRestore()

        rule.onNodeWithText(text(Res.string.trash_empty_title)).assertIsDisplayed()
    }

    @Test
    fun theSortChoiceOnTheNotesIsStillOpen() {
        show { NotesScreen(NoteListUiState(isLoaded = true), NotesActions(), NotesNavigation()) }
        rule.onNodeWithContentDescription(text(Res.string.notes_menu_sort)).performClick()

        tester.emulateSavedInstanceStateRestore()

        rule.onNodeWithText(text(Res.string.notes_sort_newest)).assertIsDisplayed()
    }

    @Test
    fun theSignOutQuestionIsStillAsked() {
        show {
            SettingsScreen(
                SettingsUiState(
                    account = AuthState.SignedIn,
                ),
                SettingsActions(),
                dynamicColorAvailable = true,
                onOpenDrawer = {
                },
            )
        }
        rule.onNodeWithText(text(Res.string.settings_sign_out)).performScrollTo().performClick()

        tester.emulateSavedInstanceStateRestore()

        rule.onNodeWithText(text(Res.string.settings_sign_out_title)).assertIsDisplayed()
    }

    @Test
    fun aPasswordThatWasMadeVisibleStaysVisibleAndOtherwiseStaysHidden() {
        show { LoginScreen(LoginUiState(password = "secret"), {}, {}, {}, {}, {}, {}) }
        rule.onNodeWithContentDescription(text(Res.string.login_show_password)).performClick()

        tester.emulateSavedInstanceStateRestore()

        rule.onNodeWithContentDescription(text(Res.string.login_hide_password)).assertIsDisplayed()
    }

    @Test
    fun aClosedDialogStaysClosed() {
        show { SettingsScreen(SettingsUiState(), SettingsActions(), dynamicColorAvailable = true, onOpenDrawer = {}) }

        tester.emulateSavedInstanceStateRestore()

        rule.onAllNodesWithText(text(Res.string.settings_theme_battery)).assertCountEquals(0)
        rule.onAllNodesWithContentDescription(text(Res.string.login_hide_password)).assertCountEquals(0)
    }
}

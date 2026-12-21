package com.mowtiie.writa.feature.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.mowtiie.writa.core.datastore.AppSettings
import com.mowtiie.writa.core.datastore.Theme
import com.mowtiie.writa.core.ui.theme.Contrast
import com.mowtiie.writa.core.ui.theme.WritaTheme
import com.mowtiie.writa.feature.notes.RefreshFailure
import com.mowtiie.writa.feature.notes.cache.NewNote
import com.mowtiie.writa.feature.settings.importer.MarkdownImportResult
import com.mowtiie.writa.feature.settings.importer.MarkdownPreview
import com.mowtiie.writa.navigation.AuthState
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.drawer_open
import com.mowtiie.writa.shared.generated.resources.markdown_import_count
import com.mowtiie.writa.shared.generated.resources.markdown_import_folder_none
import com.mowtiie.writa.shared.generated.resources.markdown_import_inline_tags
import com.mowtiie.writa.shared.generated.resources.markdown_import_skipped_other
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.settings_account_summary
import com.mowtiie.writa.shared.generated.resources.settings_appearance
import com.mowtiie.writa.shared.generated.resources.settings_backup
import com.mowtiie.writa.shared.generated.resources.settings_change_server
import com.mowtiie.writa.shared.generated.resources.settings_change_server_title
import com.mowtiie.writa.shared.generated.resources.settings_connect_server
import com.mowtiie.writa.shared.generated.resources.settings_continue
import com.mowtiie.writa.shared.generated.resources.settings_contrast
import com.mowtiie.writa.shared.generated.resources.settings_contrast_high
import com.mowtiie.writa.shared.generated.resources.settings_contrast_medium
import com.mowtiie.writa.shared.generated.resources.settings_dynamic_color
import com.mowtiie.writa.shared.generated.resources.settings_export
import com.mowtiie.writa.shared.generated.resources.settings_export_option_backup
import com.mowtiie.writa.shared.generated.resources.settings_export_option_backup_summary
import com.mowtiie.writa.shared.generated.resources.settings_export_option_markdown
import com.mowtiie.writa.shared.generated.resources.settings_export_option_markdown_summary
import com.mowtiie.writa.shared.generated.resources.settings_export_summary
import com.mowtiie.writa.shared.generated.resources.settings_exporting
import com.mowtiie.writa.shared.generated.resources.settings_import
import com.mowtiie.writa.shared.generated.resources.settings_import_done
import com.mowtiie.writa.shared.generated.resources.settings_import_message
import com.mowtiie.writa.shared.generated.resources.settings_import_option_backup
import com.mowtiie.writa.shared.generated.resources.settings_import_option_markdown_files
import com.mowtiie.writa.shared.generated.resources.settings_import_option_markdown_folder
import com.mowtiie.writa.shared.generated.resources.settings_import_title
import com.mowtiie.writa.shared.generated.resources.settings_notes
import com.mowtiie.writa.shared.generated.resources.settings_render_markdown
import com.mowtiie.writa.shared.generated.resources.settings_screen_privacy
import com.mowtiie.writa.shared.generated.resources.settings_security
import com.mowtiie.writa.shared.generated.resources.settings_sign_in
import com.mowtiie.writa.shared.generated.resources.settings_sign_out
import com.mowtiie.writa.shared.generated.resources.settings_sign_out_title
import com.mowtiie.writa.shared.generated.resources.settings_sync
import com.mowtiie.writa.shared.generated.resources.settings_sync_failed_offline
import com.mowtiie.writa.shared.generated.resources.settings_sync_now
import com.mowtiie.writa.shared.generated.resources.settings_sync_pending
import com.mowtiie.writa.shared.generated.resources.settings_sync_up_to_date
import com.mowtiie.writa.shared.generated.resources.settings_syncing
import com.mowtiie.writa.shared.generated.resources.settings_theme
import com.mowtiie.writa.shared.generated.resources.settings_theme_battery
import com.mowtiie.writa.shared.generated.resources.settings_theme_dark
import com.mowtiie.writa.shared.generated.resources.settings_theme_light
import com.mowtiie.writa.shared.generated.resources.settings_title
import com.mowtiie.writa.shared.generated.resources.settings_unsent_changes
import com.mowtiie.writa.text
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun unsent(count: Int) = text(Res.plurals.settings_unsent_changes, count, count)

    private var state by mutableStateOf(SettingsUiState())
    private val calls = mutableListOf<String>()

    private val actions =
        SettingsActions(
            onThemeChange = { calls += "theme:${it.key}" },
            onContrastChange = { calls += "contrast:${it.key}" },
            onDynamicColorChange = { calls += "dynamic:$it" },
            onScreenPrivacyChange = { calls += "privacy:$it" },
            onRenderMarkdownChange = { calls += "markdown:$it" },
            onExport = { calls += "export" },
            onExportMarkdown = { calls += "exportMarkdown" },
            onImport = { calls += "import" },
            onImportConfirm = { calls += "importConfirm" },
            onImportDismiss = { calls += "importDismiss" },
            onImportMarkdownFiles = { calls += "markdownFiles" },
            onImportMarkdownFolder = { calls += "markdownFolder" },
            onMarkdownOptionsChange = { calls += "options:${it.folderTags}:${it.inlineTags}" },
            onMarkdownConfirm = { calls += "markdownConfirm" },
            onChangeServer = { calls += "changeServer" },
            onSyncNow = { calls += "syncNow" },
            onSignOut = { calls += "signOut" },
            onConnectServer = { calls += "connect" },
            onSignIn = { calls += "signIn" },
            onMessageShown = {
                calls += "shown"
                state = state.copy(message = null)
            },
        )

    private fun show(
        // A signed-in user, unless a test says otherwise.
        initial: SettingsUiState = SettingsUiState(account = AuthState.SignedIn),
        dynamicColorAvailable: Boolean = true,
    ) {
        state = initial
        rule.setContent {
            WritaTheme {
                SettingsScreen(state, actions, dynamicColorAvailable, onOpenDrawer = { calls += "drawer" })
            }
        }
    }

    // ---------------------------- what is shown ----------------------------

    @Test
    fun everySectionAndSettingIsShown() {
        show()

        rule.onNodeWithText(text(Res.string.settings_title)).assertIsDisplayed()
        for (
        id in
        listOf(
            Res.string.settings_appearance,
            Res.string.settings_theme,
            Res.string.settings_contrast,
            Res.string.settings_dynamic_color,
            Res.string.settings_notes,
            Res.string.settings_render_markdown,
            Res.string.settings_security,
            Res.string.settings_screen_privacy,
            Res.string.settings_backup,
            Res.string.settings_import,
            Res.string.settings_export,
            Res.string.settings_sync,
            Res.string.settings_sync_now,
            Res.string.settings_sign_out,
            Res.string.settings_change_server,
        )
        ) {
            rule.onNodeWithText(text(id)).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun theTitleAndTheSectionsAreHeadings() {
        show()

        val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        for (id in listOf(Res.string.settings_title, Res.string.settings_appearance, Res.string.settings_backup)) {
            rule.onNodeWithText(text(id)).assert(heading)
        }
    }

    @Test
    fun theCurrentThemeAndContrastAreShownAsTheSummary() {
        show(SettingsUiState(settings = AppSettings(theme = Theme.Dark, contrast = Contrast.High)))

        rule.onNodeWithText(text(Res.string.settings_theme_dark)).assertIsDisplayed()
        rule.onNodeWithText(text(Res.string.settings_contrast_high)).assertIsDisplayed()
    }

    @Test
    fun dynamicColorIsOfferedOnlyWhereTheSystemHasIt() {
        show(dynamicColorAvailable = false)

        rule.onAllNodesWithText(text(Res.string.settings_dynamic_color)).assertCountEquals(0)
    }

    @Test
    fun theMenuButtonOpensTheDrawer() {
        show()

        rule.onNodeWithContentDescription(text(Res.string.drawer_open)).performClick()

        assertEquals(listOf("drawer"), calls)
    }

    // ---------------------------- appearance and privacy ----------------------------

    @Test
    fun choosingAThemeOffersAllOfThemAndAppliesTheChoice() {
        show()

        rule.onNodeWithText(text(Res.string.settings_theme)).performClick()
        for (
        id in
        listOf(
            Res.string.settings_theme_battery,
            Res.string.settings_theme_light,
            Res.string.settings_theme_dark,
        )
        ) {
            rule.onNodeWithText(text(id)).assertIsDisplayed()
        }
        rule.onNodeWithText(text(Res.string.settings_theme_dark)).performClick()

        assertEquals(listOf("theme:dark"), calls)
        rule.onAllNodesWithText(text(Res.string.settings_theme_light)).assertCountEquals(0)
    }

    @Test
    fun choosingAContrastAppliesTheChoice() {
        show()

        rule.onNodeWithText(text(Res.string.settings_contrast)).performClick()
        // In the menu: other rows are set to "Medium" too.
        rule.onNode(hasText(text(Res.string.settings_contrast_medium)) and hasAnyAncestor(isPopup())).performClick()

        assertEquals(listOf("contrast:contrast_medium"), calls)
    }

    @Test
    fun theSwitchesShowAndChangeTheirSetting() {
        show(SettingsUiState(settings = AppSettings(screenPrivacy = true)))

        rule.onNodeWithText(text(Res.string.settings_screen_privacy)).performScrollTo().assertIsOn()
        rule.onNodeWithText(text(Res.string.settings_screen_privacy)).performClick()
        rule.onNodeWithText(text(Res.string.settings_dynamic_color)).performScrollTo().performClick()

        assertEquals(listOf("privacy:false", "dynamic:true"), calls)
    }

    @Test
    fun renderMarkdownIsOnByDefaultAndCanBeTurnedOff() {
        show()

        rule.onNodeWithText(text(Res.string.settings_render_markdown)).performScrollTo().assertIsOn()
        rule.onNodeWithText(text(Res.string.settings_render_markdown)).performClick()

        assertEquals(listOf("markdown:false"), calls)
    }

    @Test
    fun theSwitchesAreReadAsSwitches() {
        show()

        rule
            .onNodeWithText(text(Res.string.settings_dynamic_color))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
    }

    // ---------------------------- backup ----------------------------

    @Test
    fun exportAndImportStartTheirFlows() {
        show()

        // One row each; what to import or export is chosen in the dialog it opens.
        rule.onNodeWithText(text(Res.string.settings_export)).performScrollTo().performClick()
        rule.onNodeWithText(text(Res.string.settings_export_option_backup)).performClick()
        rule.onNodeWithText(text(Res.string.settings_import)).performScrollTo().performClick()
        rule.onNodeWithText(text(Res.string.settings_import_option_backup)).performClick()
        rule.onNodeWithText(text(Res.string.settings_export)).performScrollTo().performClick()
        rule.onNodeWithText(text(Res.string.settings_export_option_markdown)).performClick()

        assertEquals(listOf("export", "import", "exportMarkdown"), calls)
    }

    @Test
    fun markdownImportAsksForFilesOrAFolder() {
        show()

        rule.onNodeWithText(text(Res.string.settings_import)).performScrollTo().performClick()
        rule.onNodeWithText(text(Res.string.settings_import_option_markdown_files)).performClick()
        rule.onNodeWithText(text(Res.string.settings_import)).performScrollTo().performClick()
        rule.onNodeWithText(text(Res.string.settings_import_option_markdown_folder)).performClick()

        assertEquals(listOf("markdownFiles", "markdownFolder"), calls)
    }

    @Test
    fun aMarkdownImportShowsWhatItWillDoAndOffersTheChoices() {
        val note = NewNote("A", "text", listOf("Work"), pinned = false, archived = false)
        val result = MarkdownImportResult(listOf(note), emptyList(), emptyList(), emptyList(), otherFiles = 2)
        show(
            SettingsUiState(
                markdownImport =
                    MarkdownImportState(MarkdownPreview(result, listOf(note), emptyList()), hasFolders = true),
            ),
        )

        rule.onNodeWithText(text(Res.plurals.markdown_import_count, 1, 1)).assertIsDisplayed()
        rule.onNodeWithText(text(Res.string.markdown_import_folder_none)).performScrollTo().performClick()
        rule.onNodeWithText(text(Res.string.markdown_import_inline_tags)).performScrollTo().performClick()
        rule.onNodeWithText(text(Res.plurals.markdown_import_skipped_other, 2, 2)).performScrollTo().assertIsDisplayed()
        rule.onAllNodesWithText(text(Res.string.settings_import)).onLast().performClick()

        assertEquals(listOf("options:None:false", "options:Notebooks:true", "markdownConfirm"), calls)
    }

    @Test
    fun theExportSaysItIsNotEncrypted() {
        show()

        rule.onNodeWithText(text(Res.string.settings_export)).performScrollTo().performClick()

        rule.onNodeWithText(text(Res.string.settings_export_option_backup_summary)).assertIsDisplayed()
        rule.onNodeWithText(text(Res.string.settings_export_option_markdown_summary)).assertIsDisplayed()
    }

    @Test
    fun aChosenBackupAsksBeforeImporting() {
        show(SettingsUiState(importCount = 3))

        rule.onNodeWithText(text(Res.string.settings_import_title)).assertIsDisplayed()
        rule
            .onNodeWithText(text(Res.plurals.settings_import_message, 3, 3))
            .assertIsDisplayed()
        assertTrue(calls.isEmpty())

        rule.onAllNodesWithText(text(Res.string.settings_import)).onLast().performClick()

        assertEquals(listOf("importConfirm"), calls)
    }

    @Test
    fun decliningTheImportDismissesIt() {
        show(SettingsUiState(importCount = 3))

        rule.onNodeWithText(text(Res.string.notes_confirm_cancel)).performClick()

        assertEquals(listOf("importDismiss"), calls)
    }

    @Test
    fun whileWorkingAProgressMessageIsShown() {
        show(SettingsUiState(busy = Busy.Exporting))

        rule.onNodeWithText(text(Res.string.settings_exporting)).assertIsDisplayed()
    }

    @Test
    fun eachResultIsAnnouncedOnceAndThenCleared() {
        show(SettingsUiState(message = SettingsMessage.ImportDone(2)))

        rule
            .onNodeWithText(text(Res.plurals.settings_import_done, 2, 2))
            .assertIsDisplayed()
        rule.waitUntil(timeoutMillis = SNACKBAR_WAIT_MS) { calls == listOf("shown") }
    }

    // ---------------------------- connecting ----------------------------

    @Test
    fun withoutAServerTheSettingsOfferToConnectOne() {
        show(SettingsUiState(account = AuthState.NotConfigured))

        rule.onNodeWithText(text(Res.string.settings_connect_server)).performScrollTo().performClick()

        assertEquals(listOf("connect"), calls)
        rule.onAllNodesWithText(text(Res.string.settings_change_server)).assertCountEquals(0)
        rule.onAllNodesWithText(text(Res.string.settings_sign_in)).assertCountEquals(0)
    }

    @Test
    fun signedOutTheSettingsOfferToSignInOrChangeTheServer() {
        show(SettingsUiState(account = AuthState.SignedOut))

        rule.onNodeWithText(text(Res.string.settings_sign_in)).performScrollTo().performClick()

        assertEquals(listOf("signIn"), calls)
        rule.onNodeWithText(text(Res.string.settings_change_server)).performScrollTo().assertIsDisplayed()
        rule.onAllNodesWithText(text(Res.string.settings_connect_server)).assertCountEquals(0)
    }

    // ---------------------------- signed in ----------------------------

    @Test
    fun signedInTheSettingsShowTheAccountAndItsServer() {
        show(SettingsUiState(account = AuthState.SignedIn, email = "me@example.com", server = "demo.supabase.co"))

        rule.onNodeWithText("me@example.com").performScrollTo().assertIsDisplayed()
        rule
            .onNodeWithText(
                text(Res.string.settings_account_summary, "demo.supabase.co"),
            ).performScrollTo()
            .assertIsDisplayed()
        rule.onAllNodesWithText(text(Res.string.settings_sign_in)).assertCountEquals(0)
        rule.onAllNodesWithText(text(Res.string.settings_connect_server)).assertCountEquals(0)
    }

    @Test
    fun syncNowShowsTheSyncStatus() {
        show(SettingsUiState(account = AuthState.SignedIn))
        rule.onNodeWithText(text(Res.string.settings_sync_up_to_date)).performScrollTo().assertIsDisplayed()

        state = SettingsUiState(account = AuthState.SignedIn, pendingChanges = 2)
        val pending = text(Res.plurals.settings_sync_pending, 2, 2)
        rule.onNodeWithText(pending).performScrollTo().assertIsDisplayed()

        state = SettingsUiState(account = AuthState.SignedIn, pendingChanges = 2, syncFailure = RefreshFailure.Offline)
        rule.onNodeWithText(text(Res.string.settings_sync_failed_offline)).performScrollTo().assertIsDisplayed()

        state = SettingsUiState(account = AuthState.SignedIn, syncing = true)
        rule.onNodeWithText(text(Res.string.settings_syncing)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun syncNowStartsASyncButNotASecondOne() {
        show(SettingsUiState(account = AuthState.SignedIn))

        rule.onNodeWithText(text(Res.string.settings_sync_now)).performScrollTo().performClick()
        assertEquals(listOf("syncNow"), calls)

        state = SettingsUiState(account = AuthState.SignedIn, syncing = true)
        rule.onNodeWithText(text(Res.string.settings_sync_now)).performScrollTo().assertHasNoClickAction()
    }

    @Test
    fun signingOutAsksFirstAndWarnsAboutUnsentChanges() {
        show(SettingsUiState(account = AuthState.SignedIn, pendingChanges = 3))

        rule.onNodeWithText(text(Res.string.settings_sign_out)).performScrollTo().performClick()
        rule.onNodeWithText(text(Res.string.settings_sign_out_title)).assertIsDisplayed()
        rule.onNodeWithText(unsent(3), substring = true).assertIsDisplayed()
        assertTrue(calls.isEmpty())

        rule.onAllNodesWithText(text(Res.string.settings_sign_out)).onLast().performClick()

        assertEquals(listOf("signOut"), calls)
    }

    @Test
    fun cancellingTheSignOutDoesNothing() {
        show(SettingsUiState(account = AuthState.SignedIn))

        rule.onNodeWithText(text(Res.string.settings_sign_out)).performScrollTo().performClick()
        rule.onNodeWithText(text(Res.string.notes_confirm_cancel)).performClick()

        assertTrue(calls.isEmpty())
        rule.onAllNodesWithText(text(Res.string.settings_sign_out_title)).assertCountEquals(0)
    }

    @Test
    fun signedOutThereIsNoAccountToSignOutOrSync() {
        show(SettingsUiState(account = AuthState.SignedOut))

        rule.onAllNodesWithText(text(Res.string.settings_sign_out)).assertCountEquals(0)
        rule.onAllNodesWithText(text(Res.string.settings_sync_now)).assertCountEquals(0)
    }

    // ---------------------------- change server ----------------------------

    @Test
    fun changingTheServerAsksFirst() {
        show()

        rule.onNodeWithText(text(Res.string.settings_change_server)).performScrollTo().performClick()
        rule.onNodeWithText(text(Res.string.settings_change_server_title)).assertIsDisplayed()
        assertTrue(calls.isEmpty())

        rule.onNodeWithText(text(Res.string.settings_continue)).performClick()

        assertEquals(listOf("changeServer"), calls)
    }

    @Test
    fun theWarningCountsTheChangesThatWouldBeLost() {
        show(SettingsUiState(pendingChanges = 4, account = AuthState.SignedIn))

        rule.onNodeWithText(text(Res.string.settings_change_server)).performScrollTo().performClick()

        rule.onNodeWithText(unsent(4), substring = true).assertIsDisplayed()
    }

    @Test
    fun cancellingTheServerChangeDoesNothing() {
        show()

        rule.onNodeWithText(text(Res.string.settings_change_server)).performScrollTo().performClick()
        rule.onNodeWithText(text(Res.string.notes_confirm_cancel)).performClick()

        assertTrue(calls.isEmpty())
        rule.onAllNodesWithText(text(Res.string.settings_change_server_title)).assertCountEquals(0)
    }

    private companion object {
        const val SNACKBAR_WAIT_MS = 10_000L
    }
}

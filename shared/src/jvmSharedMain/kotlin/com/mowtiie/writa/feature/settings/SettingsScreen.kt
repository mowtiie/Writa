package com.mowtiie.writa.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mowtiie.writa.core.datastore.AppSettings
import com.mowtiie.writa.core.datastore.Theme
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.core.ui.Accent
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.CardDensity
import com.mowtiie.writa.core.ui.CardStyle
import com.mowtiie.writa.core.ui.ChoiceRow
import com.mowtiie.writa.core.ui.CollectEvents
import com.mowtiie.writa.core.ui.Corners
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.core.ui.DisplayPrefs
import com.mowtiie.writa.core.ui.DrawerButton
import com.mowtiie.writa.core.ui.EditorOpenMode
import com.mowtiie.writa.core.ui.HeadingsFont
import com.mowtiie.writa.core.ui.InterfaceSize
import com.mowtiie.writa.core.ui.LineSpacing
import com.mowtiie.writa.core.ui.ListDetailPanes
import com.mowtiie.writa.core.ui.LocalShortcuts
import com.mowtiie.writa.core.ui.LocalShowGroupTitles
import com.mowtiie.writa.core.ui.NoteFont
import com.mowtiie.writa.core.ui.Preference
import com.mowtiie.writa.core.ui.PreferenceGroup
import com.mowtiie.writa.core.ui.PreviewLines
import com.mowtiie.writa.core.ui.ReadableColumn
import com.mowtiie.writa.core.ui.StartScreen
import com.mowtiie.writa.core.ui.TextSize
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.TopBarTitle
import com.mowtiie.writa.core.ui.TwoPaneMinWidth
import com.mowtiie.writa.core.ui.WritingColumn
import com.mowtiie.writa.core.ui.batterySaverAvailable
import com.mowtiie.writa.core.ui.columnTopBarColors
import com.mowtiie.writa.core.ui.dynamicColorAvailable
import com.mowtiie.writa.core.ui.paneColor
import com.mowtiie.writa.core.ui.rememberBackupFilePickers
import com.mowtiie.writa.core.ui.rememberMarkdownPickers
import com.mowtiie.writa.core.ui.theme.Contrast
import com.mowtiie.writa.feature.about.AboutSection
import com.mowtiie.writa.feature.notebooks.NotebookTree
import com.mowtiie.writa.feature.notes.RefreshFailure
import com.mowtiie.writa.feature.settings.importer.MarkdownImportOptions
import com.mowtiie.writa.feature.setup.SetupDialog
import com.mowtiie.writa.feature.setup.SetupSheet
import com.mowtiie.writa.navigation.AuthState
import com.mowtiie.writa.navigation.SettingsNavigation
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.about_title
import com.mowtiie.writa.shared.generated.resources.drawer_notebooks
import com.mowtiie.writa.shared.generated.resources.drawer_notes
import com.mowtiie.writa.shared.generated.resources.drawer_tags
import com.mowtiie.writa.shared.generated.resources.editor_mode_preview
import com.mowtiie.writa.shared.generated.resources.ic_align_center
import com.mowtiie.writa.shared.generated.resources.ic_arrow_back
import com.mowtiie.writa.shared.generated.resources.ic_auto_awesome
import com.mowtiie.writa.shared.generated.resources.ic_cloud_upload
import com.mowtiie.writa.shared.generated.resources.ic_contrast
import com.mowtiie.writa.shared.generated.resources.ic_database
import com.mowtiie.writa.shared.generated.resources.ic_edit
import com.mowtiie.writa.shared.generated.resources.ic_file_download
import com.mowtiie.writa.shared.generated.resources.ic_file_upload
import com.mowtiie.writa.shared.generated.resources.ic_format_bold
import com.mowtiie.writa.shared.generated.resources.ic_format_h1
import com.mowtiie.writa.shared.generated.resources.ic_format_heading
import com.mowtiie.writa.shared.generated.resources.ic_format_list
import com.mowtiie.writa.shared.generated.resources.ic_format_list_numbered
import com.mowtiie.writa.shared.generated.resources.ic_format_paragraph
import com.mowtiie.writa.shared.generated.resources.ic_info
import com.mowtiie.writa.shared.generated.resources.ic_label
import com.mowtiie.writa.shared.generated.resources.ic_lock
import com.mowtiie.writa.shared.generated.resources.ic_login
import com.mowtiie.writa.shared.generated.resources.ic_logout
import com.mowtiie.writa.shared.generated.resources.ic_mail
import com.mowtiie.writa.shared.generated.resources.ic_menu_open
import com.mowtiie.writa.shared.generated.resources.ic_notebook
import com.mowtiie.writa.shared.generated.resources.ic_notes
import com.mowtiie.writa.shared.generated.resources.ic_palette
import com.mowtiie.writa.shared.generated.resources.ic_pin_outline
import com.mowtiie.writa.shared.generated.resources.ic_power
import com.mowtiie.writa.shared.generated.resources.ic_search
import com.mowtiie.writa.shared.generated.resources.ic_sort
import com.mowtiie.writa.shared.generated.resources.ic_sync
import com.mowtiie.writa.shared.generated.resources.ic_table
import com.mowtiie.writa.shared.generated.resources.ic_tray
import com.mowtiie.writa.shared.generated.resources.ic_visibility
import com.mowtiie.writa.shared.generated.resources.ic_visibility_off
import com.mowtiie.writa.shared.generated.resources.markdown_import_failed
import com.mowtiie.writa.shared.generated.resources.markdown_import_nothing
import com.mowtiie.writa.shared.generated.resources.markdown_import_reading
import com.mowtiie.writa.shared.generated.resources.markdown_import_too_large
import com.mowtiie.writa.shared.generated.resources.navigate_up
import com.mowtiie.writa.shared.generated.resources.notebook_none
import com.mowtiie.writa.shared.generated.resources.notebook_path_separator
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.settings_accent
import com.mowtiie.writa.shared.generated.resources.settings_accent_amber
import com.mowtiie.writa.shared.generated.resources.settings_accent_blue
import com.mowtiie.writa.shared.generated.resources.settings_accent_green
import com.mowtiie.writa.shared.generated.resources.settings_accent_purple
import com.mowtiie.writa.shared.generated.resources.settings_accent_red
import com.mowtiie.writa.shared.generated.resources.settings_account_summary
import com.mowtiie.writa.shared.generated.resources.settings_appearance
import com.mowtiie.writa.shared.generated.resources.settings_backup
import com.mowtiie.writa.shared.generated.resources.settings_card_date
import com.mowtiie.writa.shared.generated.resources.settings_card_date_summary
import com.mowtiie.writa.shared.generated.resources.settings_card_filled
import com.mowtiie.writa.shared.generated.resources.settings_card_flat
import com.mowtiie.writa.shared.generated.resources.settings_card_meta
import com.mowtiie.writa.shared.generated.resources.settings_card_meta_summary
import com.mowtiie.writa.shared.generated.resources.settings_card_outlined
import com.mowtiie.writa.shared.generated.resources.settings_card_style
import com.mowtiie.writa.shared.generated.resources.settings_change_server
import com.mowtiie.writa.shared.generated.resources.settings_change_server_message
import com.mowtiie.writa.shared.generated.resources.settings_change_server_summary
import com.mowtiie.writa.shared.generated.resources.settings_change_server_title
import com.mowtiie.writa.shared.generated.resources.settings_connect_server
import com.mowtiie.writa.shared.generated.resources.settings_connect_server_summary
import com.mowtiie.writa.shared.generated.resources.settings_continue
import com.mowtiie.writa.shared.generated.resources.settings_contrast
import com.mowtiie.writa.shared.generated.resources.settings_contrast_high
import com.mowtiie.writa.shared.generated.resources.settings_contrast_low
import com.mowtiie.writa.shared.generated.resources.settings_contrast_medium
import com.mowtiie.writa.shared.generated.resources.settings_corners
import com.mowtiie.writa.shared.generated.resources.settings_corners_rounded
import com.mowtiie.writa.shared.generated.resources.settings_corners_slight
import com.mowtiie.writa.shared.generated.resources.settings_corners_square
import com.mowtiie.writa.shared.generated.resources.settings_counts
import com.mowtiie.writa.shared.generated.resources.settings_counts_summary
import com.mowtiie.writa.shared.generated.resources.settings_default_notebook
import com.mowtiie.writa.shared.generated.resources.settings_density
import com.mowtiie.writa.shared.generated.resources.settings_density_comfortable
import com.mowtiie.writa.shared.generated.resources.settings_density_compact
import com.mowtiie.writa.shared.generated.resources.settings_desktop
import com.mowtiie.writa.shared.generated.resources.settings_dynamic_color
import com.mowtiie.writa.shared.generated.resources.settings_dynamic_color_summary
import com.mowtiie.writa.shared.generated.resources.settings_export
import com.mowtiie.writa.shared.generated.resources.settings_export_done
import com.mowtiie.writa.shared.generated.resources.settings_export_failed
import com.mowtiie.writa.shared.generated.resources.settings_export_option_backup
import com.mowtiie.writa.shared.generated.resources.settings_export_option_backup_summary
import com.mowtiie.writa.shared.generated.resources.settings_export_option_markdown
import com.mowtiie.writa.shared.generated.resources.settings_export_option_markdown_summary
import com.mowtiie.writa.shared.generated.resources.settings_export_summary
import com.mowtiie.writa.shared.generated.resources.settings_exporting
import com.mowtiie.writa.shared.generated.resources.settings_font_mono
import com.mowtiie.writa.shared.generated.resources.settings_font_sans
import com.mowtiie.writa.shared.generated.resources.settings_font_serif
import com.mowtiie.writa.shared.generated.resources.settings_headings
import com.mowtiie.writa.shared.generated.resources.settings_headings_font
import com.mowtiie.writa.shared.generated.resources.settings_headings_summary
import com.mowtiie.writa.shared.generated.resources.settings_import
import com.mowtiie.writa.shared.generated.resources.settings_import_done
import com.mowtiie.writa.shared.generated.resources.settings_import_failed
import com.mowtiie.writa.shared.generated.resources.settings_import_invalid
import com.mowtiie.writa.shared.generated.resources.settings_import_message
import com.mowtiie.writa.shared.generated.resources.settings_import_option_backup
import com.mowtiie.writa.shared.generated.resources.settings_import_option_backup_summary
import com.mowtiie.writa.shared.generated.resources.settings_import_option_markdown_files
import com.mowtiie.writa.shared.generated.resources.settings_import_option_markdown_files_summary
import com.mowtiie.writa.shared.generated.resources.settings_import_option_markdown_folder
import com.mowtiie.writa.shared.generated.resources.settings_import_option_markdown_folder_summary
import com.mowtiie.writa.shared.generated.resources.settings_import_summary
import com.mowtiie.writa.shared.generated.resources.settings_import_title
import com.mowtiie.writa.shared.generated.resources.settings_import_unsupported
import com.mowtiie.writa.shared.generated.resources.settings_importing
import com.mowtiie.writa.shared.generated.resources.settings_interface_size
import com.mowtiie.writa.shared.generated.resources.settings_keep_in_tray
import com.mowtiie.writa.shared.generated.resources.settings_keep_in_tray_summary
import com.mowtiie.writa.shared.generated.resources.settings_line_spacing
import com.mowtiie.writa.shared.generated.resources.settings_lists
import com.mowtiie.writa.shared.generated.resources.settings_note_font
import com.mowtiie.writa.shared.generated.resources.settings_notes
import com.mowtiie.writa.shared.generated.resources.settings_nothing_to_export
import com.mowtiie.writa.shared.generated.resources.settings_open_last
import com.mowtiie.writa.shared.generated.resources.settings_open_mode
import com.mowtiie.writa.shared.generated.resources.settings_open_write
import com.mowtiie.writa.shared.generated.resources.settings_preview
import com.mowtiie.writa.shared.generated.resources.settings_preview_none
import com.mowtiie.writa.shared.generated.resources.settings_preview_one
import com.mowtiie.writa.shared.generated.resources.settings_preview_three
import com.mowtiie.writa.shared.generated.resources.settings_preview_two
import com.mowtiie.writa.shared.generated.resources.settings_pure_black
import com.mowtiie.writa.shared.generated.resources.settings_pure_black_summary
import com.mowtiie.writa.shared.generated.resources.settings_render_markdown
import com.mowtiie.writa.shared.generated.resources.settings_render_markdown_summary
import com.mowtiie.writa.shared.generated.resources.settings_screen_privacy
import com.mowtiie.writa.shared.generated.resources.settings_screen_privacy_summary
import com.mowtiie.writa.shared.generated.resources.settings_security
import com.mowtiie.writa.shared.generated.resources.settings_sign_in
import com.mowtiie.writa.shared.generated.resources.settings_sign_in_summary
import com.mowtiie.writa.shared.generated.resources.settings_sign_out
import com.mowtiie.writa.shared.generated.resources.settings_sign_out_message
import com.mowtiie.writa.shared.generated.resources.settings_sign_out_summary
import com.mowtiie.writa.shared.generated.resources.settings_sign_out_title
import com.mowtiie.writa.shared.generated.resources.settings_signed_in
import com.mowtiie.writa.shared.generated.resources.settings_size_default
import com.mowtiie.writa.shared.generated.resources.settings_size_large
import com.mowtiie.writa.shared.generated.resources.settings_size_medium
import com.mowtiie.writa.shared.generated.resources.settings_size_small
import com.mowtiie.writa.shared.generated.resources.settings_spacing_normal
import com.mowtiie.writa.shared.generated.resources.settings_spacing_relaxed
import com.mowtiie.writa.shared.generated.resources.settings_start
import com.mowtiie.writa.shared.generated.resources.settings_start_failed
import com.mowtiie.writa.shared.generated.resources.settings_start_installed_only
import com.mowtiie.writa.shared.generated.resources.settings_start_with_windows
import com.mowtiie.writa.shared.generated.resources.settings_start_with_windows_minimized
import com.mowtiie.writa.shared.generated.resources.settings_start_with_windows_tray
import com.mowtiie.writa.shared.generated.resources.settings_status_about
import com.mowtiie.writa.shared.generated.resources.settings_status_appearance
import com.mowtiie.writa.shared.generated.resources.settings_status_backup
import com.mowtiie.writa.shared.generated.resources.settings_status_counts_off
import com.mowtiie.writa.shared.generated.resources.settings_status_counts_on
import com.mowtiie.writa.shared.generated.resources.settings_status_lists
import com.mowtiie.writa.shared.generated.resources.settings_status_markdown_off
import com.mowtiie.writa.shared.generated.resources.settings_status_markdown_on
import com.mowtiie.writa.shared.generated.resources.settings_status_open_last
import com.mowtiie.writa.shared.generated.resources.settings_status_open_preview
import com.mowtiie.writa.shared.generated.resources.settings_status_open_write
import com.mowtiie.writa.shared.generated.resources.settings_status_preview
import com.mowtiie.writa.shared.generated.resources.settings_status_preview_none
import com.mowtiie.writa.shared.generated.resources.settings_status_privacy_off
import com.mowtiie.writa.shared.generated.resources.settings_status_privacy_on
import com.mowtiie.writa.shared.generated.resources.settings_status_sync_off
import com.mowtiie.writa.shared.generated.resources.settings_status_sync_signed_out
import com.mowtiie.writa.shared.generated.resources.settings_status_tray_off
import com.mowtiie.writa.shared.generated.resources.settings_status_tray_on
import com.mowtiie.writa.shared.generated.resources.settings_sync
import com.mowtiie.writa.shared.generated.resources.settings_sync_failed_offline
import com.mowtiie.writa.shared.generated.resources.settings_sync_failed_other
import com.mowtiie.writa.shared.generated.resources.settings_sync_failed_schema
import com.mowtiie.writa.shared.generated.resources.settings_sync_failed_secure
import com.mowtiie.writa.shared.generated.resources.settings_sync_failed_server
import com.mowtiie.writa.shared.generated.resources.settings_sync_failed_unavailable
import com.mowtiie.writa.shared.generated.resources.settings_sync_now
import com.mowtiie.writa.shared.generated.resources.settings_sync_pending
import com.mowtiie.writa.shared.generated.resources.settings_sync_up_to_date
import com.mowtiie.writa.shared.generated.resources.settings_syncing
import com.mowtiie.writa.shared.generated.resources.settings_tag_filter
import com.mowtiie.writa.shared.generated.resources.settings_tag_filter_summary
import com.mowtiie.writa.shared.generated.resources.settings_text_size
import com.mowtiie.writa.shared.generated.resources.settings_theme
import com.mowtiie.writa.shared.generated.resources.settings_theme_battery
import com.mowtiie.writa.shared.generated.resources.settings_theme_dark
import com.mowtiie.writa.shared.generated.resources.settings_theme_light
import com.mowtiie.writa.shared.generated.resources.settings_theme_system
import com.mowtiie.writa.shared.generated.resources.settings_title
import com.mowtiie.writa.shared.generated.resources.settings_unsent_changes
import com.mowtiie.writa.shared.generated.resources.settings_width_narrow
import com.mowtiie.writa.shared.generated.resources.settings_width_wide
import com.mowtiie.writa.shared.generated.resources.settings_word_count
import com.mowtiie.writa.shared.generated.resources.settings_word_count_summary
import com.mowtiie.writa.shared.generated.resources.settings_writing_width
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What the user can do on the settings screen. */
class SettingsActions(
    val onThemeChange: (Theme) -> Unit = {},
    val onContrastChange: (Contrast) -> Unit = {},
    val onDynamicColorChange: (Boolean) -> Unit = {},
    val onScreenPrivacyChange: (Boolean) -> Unit = {},
    val onKeepInTrayChange: (Boolean) -> Unit = {},
    val onStartAtLoginChange: (Boolean) -> Unit = {},
    val onRenderMarkdownChange: (Boolean) -> Unit = {},
    val onDisplayChange: (DisplayPrefs) -> Unit = {},
    val onExport: () -> Unit = {},
    val onExportMarkdown: () -> Unit = {},
    val onImport: () -> Unit = {},
    val onImportConfirm: () -> Unit = {},
    val onImportDismiss: () -> Unit = {},
    val onImportMarkdownFiles: () -> Unit = {},
    val onImportMarkdownFolder: () -> Unit = {},
    val onMarkdownOptionsChange: (MarkdownImportOptions) -> Unit = {},
    val onAddDuplicatesChange: (Boolean) -> Unit = {},
    val onMarkdownConfirm: () -> Unit = {},
    val onMarkdownDismiss: () -> Unit = {},
    val onChangeServer: () -> Unit = {},
    val onSyncNow: () -> Unit = {},
    val onSignOut: () -> Unit = {},
    val onConnectServer: () -> Unit = {},
    val onSignIn: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

@Composable
fun SettingsDestination(
    navigation: SettingsNavigation,
    viewModel: SettingsViewModel =
        appViewModel { app ->
            SettingsViewModel(
                app.settingsStore,
                app.noteRepository,
                app.backupService,
                app.markdownImportService,
                app.documents,
                app.authRepository,
                app.connectionStore,
                app.sessionStore,
                app.applicationScope,
                app.startAtLogin,
                app.ioDispatcher,
                app.notebookRepository,
            )
        },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val files =
        rememberBackupFilePickers(
            onExportFileChosen = viewModel::onExportFileChosen,
            onMarkdownExportFileChosen = viewModel::onMarkdownExportFileChosen,
            onImportFileChosen = viewModel::onImportFileChosen,
        )
    val markdownFiles = rememberMarkdownPickers(viewModel::onMarkdownChosen)
    CollectEvents(viewModel.events) { event ->
        when (event) {
            is SettingsEvent.ChooseExportFile -> files.chooseExportFile(event.fileName)
            is SettingsEvent.ChooseMarkdownExportFile -> files.chooseMarkdownExportFile(event.fileName)
        }
    }
    // Connecting a server is a sheet over the settings. Once the server is saved, signing in is next.
    var setupOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(navigation.setupRequested) {
        if (navigation.setupRequested) {
            setupOpen = true
            navigation.onSetupRequestHandled()
        }
    }
    LaunchedEffect(setupOpen, state.account) {
        if (setupOpen && state.account != AuthState.NotConfigured) {
            setupOpen = false
            navigation.onSignIn()
        }
    }
    val actions =
        remember(viewModel, files, markdownFiles, navigation) {
            SettingsActions(
                onThemeChange = viewModel::onThemeChange,
                onContrastChange = viewModel::onContrastChange,
                onDynamicColorChange = viewModel::onDynamicColorChange,
                onScreenPrivacyChange = viewModel::onScreenPrivacyChange,
                onKeepInTrayChange = viewModel::onKeepInTrayChange,
                onStartAtLoginChange = viewModel::onStartAtLoginChange,
                onRenderMarkdownChange = viewModel::onRenderMarkdownChange,
                onDisplayChange = viewModel::onDisplayChange,
                onExport = viewModel::onExport,
                onExportMarkdown = viewModel::onExportMarkdown,
                onImport = files::chooseImportFile,
                onImportConfirm = viewModel::onImportConfirm,
                onImportDismiss = viewModel::onImportDismiss,
                onImportMarkdownFiles = markdownFiles::chooseFiles,
                onImportMarkdownFolder = markdownFiles::chooseFolder,
                onMarkdownOptionsChange = viewModel::onMarkdownOptionsChange,
                onAddDuplicatesChange = viewModel::onAddDuplicatesChange,
                onMarkdownConfirm = viewModel::onMarkdownConfirm,
                onMarkdownDismiss = viewModel::onMarkdownDismiss,
                onChangeServer = viewModel::onChangeServer,
                onSyncNow = viewModel::onSyncNow,
                onSignOut = viewModel::onSignOut,
                onConnectServer = { setupOpen = true },
                onSignIn = navigation.onSignIn,
                onMessageShown = viewModel::onMessageShown,
            )
        }
    SettingsScreen(
        state = state,
        actions = actions,
        dynamicColorAvailable = dynamicColorAvailable,
        onOpenDrawer = navigation.onOpenDrawer,
        about = { host -> AboutSection(host) },
    )
    if (setupOpen) {
        // The desktop's is a centred dialog (frame 04); the phone's a sheet above its keyboard.
        if (LocalShortcuts.current != null) {
            SetupDialog(onDismiss = { setupOpen = false })
        } else {
            SetupSheet(onDismiss = { setupOpen = false })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    actions: SettingsActions,
    dynamicColorAvailable: Boolean,
    onOpenDrawer: () -> Unit,
    /** The last group, About (it used to be a page of its own), given the settings' snackbar for its easter egg. */
    about: @Composable (SnackbarHostState) -> Unit = {},
) {
    val snackbarHost = remember { SnackbarHostState() }
    val message = state.message?.let { messageText(it) }
    LaunchedEffect(message) {
        if (message != null) {
            snackbarHost.showSnackbar(message)
            actions.onMessageShown()
        }
    }

    var dialog by rememberSaveable { mutableStateOf<SettingsDialog?>(null) }
    // "Battery saver" only where there is one to follow.
    val themes = Theme.entries.filter { it != Theme.Battery || batterySaverAvailable }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val desktop = LocalShortcuts.current != null
    val onDialog: (SettingsDialog) -> Unit = { dialog = it }
    if (desktop) {
        SettingsPanes(state, actions, dynamicColorAvailable, themes, snackbarHost, onOpenDrawer, onDialog, about)
    } else {
        ReadableColumn {
            Scaffold(
                modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                topBar = {
                    TopAppBar(
                        colors = columnTopBarColors(),
                        title = { TopBarTitle(stringResource(Res.string.settings_title)) },
                        navigationIcon = { DrawerButton(onOpenDrawer) },
                        scrollBehavior = scrollBehavior,
                    )
                },
                snackbarHost = { SnackbarHost(snackbarHost) },
                containerColor = MaterialTheme.colorScheme.background,
            ) { padding ->
                Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
                    SettingsGroups(null, state, actions, dynamicColorAvailable, themes, snackbarHost, onDialog, about)
                    Spacer(Modifier.height(BottomSpace))
                }
            }
        }
    }

    when (dialog) {
        SettingsDialog.ChangeServer -> {
            ChangeServerDialog(
                // Only a signed-in account has changes waiting for it.
                unsentChanges = if (state.account == AuthState.SignedIn) state.pendingChanges else 0,
                onConfirm = {
                    dialog = null
                    actions.onChangeServer()
                },
                onDismiss = { dialog = null },
            )
        }

        SettingsDialog.SignOut -> {
            SignOutDialog(
                unsentChanges = state.pendingChanges,
                onConfirm = {
                    dialog = null
                    actions.onSignOut()
                },
                onDismiss = { dialog = null },
            )
        }

        SettingsDialog.Import -> {
            val choose = { action: () -> Unit ->
                dialog = null
                action()
            }
            BackupChoiceDialog(
                title = stringResource(Res.string.settings_import),
                choices =
                    listOf(
                        BackupChoice(
                            title = stringResource(Res.string.settings_import_option_backup),
                            summary = stringResource(Res.string.settings_import_option_backup_summary),
                            onClick = { choose(actions.onImport) },
                        ),
                        BackupChoice(
                            title = stringResource(Res.string.settings_import_option_markdown_files),
                            summary = stringResource(Res.string.settings_import_option_markdown_files_summary),
                            onClick = { choose(actions.onImportMarkdownFiles) },
                        ),
                        BackupChoice(
                            title = stringResource(Res.string.settings_import_option_markdown_folder),
                            summary = stringResource(Res.string.settings_import_option_markdown_folder_summary),
                            onClick = { choose(actions.onImportMarkdownFolder) },
                        ),
                    ),
                icon = Res.drawable.ic_file_download,
                onDismiss = { dialog = null },
            )
        }

        SettingsDialog.Export -> {
            val choose = { action: () -> Unit ->
                dialog = null
                action()
            }
            BackupChoiceDialog(
                title = stringResource(Res.string.settings_export),
                choices =
                    listOf(
                        BackupChoice(
                            title = stringResource(Res.string.settings_export_option_backup),
                            summary = stringResource(Res.string.settings_export_option_backup_summary),
                            onClick = { choose(actions.onExport) },
                        ),
                        BackupChoice(
                            title = stringResource(Res.string.settings_export_option_markdown),
                            summary = stringResource(Res.string.settings_export_option_markdown_summary),
                            onClick = { choose(actions.onExportMarkdown) },
                        ),
                    ),
                icon = Res.drawable.ic_file_upload,
                onDismiss = { dialog = null },
            )
        }

        null -> {
            Unit
        }
    }
    state.importCount?.let { count ->
        ImportDialog(count, onConfirm = actions.onImportConfirm, onDismiss = actions.onImportDismiss)
    }
    state.markdownImport?.let { MarkdownImportDialog(it, actions) }
    state.busy?.let { ProgressDialog(it) }
}

/** What the desktop's settings are sorted into: a list of these beside the page of the one chosen. */
private enum class SettingsSection(
    val title: StringResource,
    val icon: DrawableResource,
) {
    Appearance(Res.string.settings_appearance, Res.drawable.ic_palette),
    Lists(Res.string.settings_lists, Res.drawable.ic_format_list),
    Notes(Res.string.settings_notes, Res.drawable.ic_edit),
    Security(Res.string.settings_security, Res.drawable.ic_lock),
    Desktop(Res.string.settings_desktop, Res.drawable.ic_power),
    Backup(Res.string.settings_backup, Res.drawable.ic_file_upload),
    Sync(Res.string.settings_sync, Res.drawable.ic_sync),
    About(Res.string.about_title, Res.drawable.ic_info),
}

/**
 * The groups of [section] (every section's, in order, when it is null: the phone's one page). The desktop's groups
 * come under the page's own title, so they hold their own out of the way ([LocalShowGroupTitles]).
 */
@Composable
private fun SettingsGroups(
    section: SettingsSection?,
    state: SettingsUiState,
    actions: SettingsActions,
    dynamicColorAvailable: Boolean,
    themes: List<Theme>,
    snackbarHost: SnackbarHostState,
    onDialog: (SettingsDialog) -> Unit,
    about: @Composable (SnackbarHostState) -> Unit,
) {
    if (section == null || section == SettingsSection.Appearance) {
        PreferenceGroup(
            Res.string.settings_appearance,
            listOfNotNull(
                Preference.Choice(
                    title = stringResource(Res.string.settings_theme),
                    options = themes.map { stringResource(themeLabel(it)) },
                    selected = themes.indexOf(state.settings.theme),
                    onSelect = { actions.onThemeChange(themes[it]) },
                    icon = Res.drawable.ic_palette,
                ),
                Preference.Choice(
                    title = stringResource(Res.string.settings_contrast),
                    options = Contrast.entries.map { stringResource(contrastLabel(it)) },
                    selected = state.settings.contrast.ordinal,
                    onSelect = { actions.onContrastChange(Contrast.entries[it]) },
                    icon = Res.drawable.ic_contrast,
                ),
                if (dynamicColorAvailable) {
                    Preference.Toggle(
                        title = stringResource(Res.string.settings_dynamic_color),
                        summary = stringResource(Res.string.settings_dynamic_color_summary),
                        checked = state.settings.dynamicColor,
                        onCheckedChange = actions.onDynamicColorChange,
                        icon = Res.drawable.ic_auto_awesome,
                    )
                } else {
                    null
                },
                *appearanceRows(state.settings, actions.onDisplayChange).toTypedArray(),
            ),
        )
    }
    if (section == null || section == SettingsSection.Lists) {
        ListsGroup(state.settings.display, actions.onDisplayChange)
    }
    if (section == null || section == SettingsSection.Notes) {
        PreferenceGroup(
            Res.string.settings_notes,
            listOf(
                Preference.Toggle(
                    title = stringResource(Res.string.settings_render_markdown),
                    summary = stringResource(Res.string.settings_render_markdown_summary),
                    checked = state.settings.renderMarkdown,
                    onCheckedChange = actions.onRenderMarkdownChange,
                    icon = Res.drawable.ic_format_heading,
                ),
                *editorRows(state, actions.onDisplayChange).toTypedArray(),
            ),
        )
    }
    if (section == null || section == SettingsSection.Security) {
        PreferenceGroup(
            Res.string.settings_security,
            listOf(
                Preference.Toggle(
                    title = stringResource(Res.string.settings_screen_privacy),
                    summary = stringResource(Res.string.settings_screen_privacy_summary),
                    checked = state.settings.screenPrivacy,
                    onCheckedChange = actions.onScreenPrivacyChange,
                    icon = Res.drawable.ic_visibility_off,
                ),
            ),
        )
    }
    if (section == null || section == SettingsSection.Desktop) {
        // The desktop's own: how Writa sits in Windows.
        if (LocalShortcuts.current != null) {
            PreferenceGroup(
                Res.string.settings_desktop,
                listOf(
                    Preference.Toggle(
                        title = stringResource(Res.string.settings_keep_in_tray),
                        summary = stringResource(Res.string.settings_keep_in_tray_summary),
                        checked = state.settings.keepInTray,
                        onCheckedChange = actions.onKeepInTrayChange,
                        icon = Res.drawable.ic_tray,
                    ),
                    Preference.Toggle(
                        title = stringResource(Res.string.settings_start_with_windows),
                        summary =
                            stringResource(
                                when {
                                    !state.startAtLoginAvailable -> Res.string.settings_start_installed_only
                                    state.settings.keepInTray -> Res.string.settings_start_with_windows_tray
                                    else -> Res.string.settings_start_with_windows_minimized
                                },
                            ),
                        checked = state.startAtLogin,
                        onCheckedChange = actions.onStartAtLoginChange,
                        icon = Res.drawable.ic_power,
                        enabled = state.startAtLoginAvailable,
                    ),
                ),
            )
        }
    }
    if (section == null || section == SettingsSection.Backup) {
        PreferenceGroup(
            Res.string.settings_backup,
            listOf(
                Preference.Action(
                    title = stringResource(Res.string.settings_import),
                    summary = stringResource(Res.string.settings_import_summary),
                    onClick = { onDialog(SettingsDialog.Import) },
                    icon = Res.drawable.ic_file_download,
                ),
                Preference.Action(
                    title = stringResource(Res.string.settings_export),
                    summary = stringResource(Res.string.settings_export_summary),
                    onClick = { onDialog(SettingsDialog.Export) },
                    icon = Res.drawable.ic_file_upload,
                ),
            ),
        )
    }
    if (section == null || section == SettingsSection.Sync) {
        SyncSection(
            state = state,
            actions = actions,
            onSignOut = { onDialog(SettingsDialog.SignOut) },
            onChangeServer = { onDialog(SettingsDialog.ChangeServer) },
        )
    }
    if (section == null || section == SettingsSection.About) about(snackbarHost)
}

/** How lists are shown, on this device: what a note's card holds, the counts, and where the app opens. */
@Composable
private fun ListsGroup(
    display: DisplayPrefs,
    onChange: (DisplayPrefs) -> Unit,
) {
    val previews = PreviewLines.entries
    val densities = CardDensity.entries
    val starts = StartScreen.entries
    PreferenceGroup(
        Res.string.settings_lists,
        listOf(
            Preference.Choice(
                title = stringResource(Res.string.settings_preview),
                options = previews.map { stringResource(previewLabel(it)) },
                selected = display.previewLines.ordinal,
                onSelect = { onChange(display.copy(previewLines = previews[it])) },
                icon = Res.drawable.ic_notes,
            ),
            Preference.Choice(
                title = stringResource(Res.string.settings_density),
                options = densities.map { stringResource(densityLabel(it)) },
                selected = display.density.ordinal,
                onSelect = { onChange(display.copy(density = densities[it])) },
                icon = Res.drawable.ic_sort,
            ),
            Preference.Toggle(
                title = stringResource(Res.string.settings_card_date),
                summary = stringResource(Res.string.settings_card_date_summary),
                checked = display.cardDate,
                onCheckedChange = { onChange(display.copy(cardDate = it)) },
                icon = Res.drawable.ic_info,
            ),
            Preference.Toggle(
                title = stringResource(Res.string.settings_card_meta),
                summary = stringResource(Res.string.settings_card_meta_summary),
                checked = display.cardMeta,
                onCheckedChange = { onChange(display.copy(cardMeta = it)) },
                icon = Res.drawable.ic_label,
            ),
            Preference.Toggle(
                title = stringResource(Res.string.settings_counts),
                summary = stringResource(Res.string.settings_counts_summary),
                checked = display.counts,
                onCheckedChange = { onChange(display.copy(counts = it)) },
                icon = Res.drawable.ic_format_list_numbered,
            ),
            Preference.Toggle(
                title = stringResource(Res.string.settings_headings),
                summary = stringResource(Res.string.settings_headings_summary),
                checked = display.sectionHeadings,
                onCheckedChange = { onChange(display.copy(sectionHeadings = it)) },
                icon = Res.drawable.ic_pin_outline,
            ),
            Preference.Toggle(
                title = stringResource(Res.string.settings_tag_filter),
                summary = stringResource(Res.string.settings_tag_filter_summary),
                checked = display.tagFilter,
                onCheckedChange = { onChange(display.copy(tagFilter = it)) },
                icon = Res.drawable.ic_search,
            ),
            Preference.Choice(
                title = stringResource(Res.string.settings_start),
                options = starts.map { stringResource(startLabel(it)) },
                selected = display.startScreen.ordinal,
                onSelect = { onChange(display.copy(startScreen = starts[it])) },
                icon = Res.drawable.ic_menu_open,
            ),
        ),
    )
}

/** The looks chosen on this device: the accent, headings, sizes, corners and cards. */
@Composable
private fun appearanceRows(
    settings: AppSettings,
    onChange: (DisplayPrefs) -> Unit,
): List<Preference> {
    val display = settings.display
    return listOfNotNull(
        // The system's colours leave no accent to choose.
        if (settings.dynamicColor) {
            null
        } else {
            choice(Res.string.settings_accent, Res.drawable.ic_palette, display.accent, ::accentLabel) {
                onChange(display.copy(accent = it))
            }
        },
        Preference.Toggle(
            title = stringResource(Res.string.settings_pure_black),
            summary = stringResource(Res.string.settings_pure_black_summary),
            checked = display.pureBlack,
            onCheckedChange = { onChange(display.copy(pureBlack = it)) },
            icon = Res.drawable.ic_visibility,
        ),
        choice(Res.string.settings_headings_font, Res.drawable.ic_format_heading, display.headingsFont, ::fontLabel) {
            onChange(display.copy(headingsFont = it))
        },
        choice(Res.string.settings_interface_size, Res.drawable.ic_format_bold, display.interfaceSize, ::sizeLabel) {
            onChange(display.copy(interfaceSize = it))
        },
        choice(Res.string.settings_corners, Res.drawable.ic_table, display.corners, ::cornersLabel) {
            onChange(display.copy(corners = it))
        },
        choice(Res.string.settings_card_style, Res.drawable.ic_notes, display.cardStyle, ::cardStyleLabel) {
            onChange(display.copy(cardStyle = it))
        },
    )
}

/** How notes open and how their text is set. */
@Composable
private fun editorRows(
    state: SettingsUiState,
    onChange: (DisplayPrefs) -> Unit,
): List<Preference> {
    val display = state.settings.display
    val separator = stringResource(Res.string.notebook_path_separator)
    val notebooks =
        state.notebooks
            .map { it.id to (NotebookTree.pathText(state.notebooks, it.id, separator) ?: it.name) }
            .sortedBy { it.second.lowercase() }
    // A notebook since deleted reads as none, as it does for a note.
    val chosen = notebooks.indexOfFirst { it.first == display.defaultNotebook }
    return listOfNotNull(
        choice(Res.string.settings_open_mode, Res.drawable.ic_edit, display.openMode, ::openModeLabel) {
            onChange(display.copy(openMode = it))
        },
        Preference.Choice(
            title = stringResource(Res.string.settings_default_notebook),
            options = listOf(stringResource(Res.string.notebook_none)) + notebooks.map { it.second },
            selected = chosen + 1,
            onSelect = { onChange(display.copy(defaultNotebook = notebooks.getOrNull(it - 1)?.first)) },
            icon = Res.drawable.ic_notebook,
        ),
        choice(Res.string.settings_note_font, Res.drawable.ic_format_paragraph, display.noteFont, ::noteFontLabel) {
            onChange(display.copy(noteFont = it))
        },
        choice(Res.string.settings_text_size, Res.drawable.ic_format_h1, display.textSize, ::textSizeLabel) {
            onChange(display.copy(textSize = it))
        },
        choice(Res.string.settings_line_spacing, Res.drawable.ic_format_list, display.lineSpacing, ::spacingLabel) {
            onChange(display.copy(lineSpacing = it))
        },
        choice(Res.string.settings_writing_width, Res.drawable.ic_align_center, display.writingColumn, ::widthLabel) {
            onChange(display.copy(writingColumn = it))
        },
        // The counts are under the desktop's editor only.
        if (LocalShortcuts.current != null) {
            Preference.Toggle(
                title = stringResource(Res.string.settings_word_count),
                summary = stringResource(Res.string.settings_word_count_summary),
                checked = display.wordCount,
                onCheckedChange = { onChange(display.copy(wordCount = it)) },
                icon = Res.drawable.ic_info,
            )
        } else {
            null
        },
    )
}

/** A setting that is one of an enum's values, each named by [label]. */
@Composable
private inline fun <reified T : Enum<T>> choice(
    title: StringResource,
    icon: DrawableResource,
    selected: T,
    label: (T) -> StringResource,
    crossinline onSelect: (T) -> Unit,
): Preference.Choice {
    val values = enumValues<T>()
    return Preference.Choice(
        title = stringResource(title),
        options = values.map { stringResource(label(it)) },
        selected = selected.ordinal,
        onSelect = { onSelect(values[it]) },
        icon = icon,
    )
}

private fun accentLabel(accent: Accent): StringResource =
    when (accent) {
        Accent.Blue -> Res.string.settings_accent_blue
        Accent.Green -> Res.string.settings_accent_green
        Accent.Purple -> Res.string.settings_accent_purple
        Accent.Red -> Res.string.settings_accent_red
        Accent.Amber -> Res.string.settings_accent_amber
    }

private fun fontLabel(font: HeadingsFont): StringResource =
    when (font) {
        HeadingsFont.Serif -> Res.string.settings_font_serif
        HeadingsFont.Sans -> Res.string.settings_font_sans
    }

private fun noteFontLabel(font: NoteFont): StringResource =
    when (font) {
        NoteFont.Sans -> Res.string.settings_font_sans
        NoteFont.Serif -> Res.string.settings_font_serif
        NoteFont.Mono -> Res.string.settings_font_mono
    }

private fun sizeLabel(size: InterfaceSize): StringResource =
    when (size) {
        InterfaceSize.Small -> Res.string.settings_size_small
        InterfaceSize.Default -> Res.string.settings_size_default
        InterfaceSize.Large -> Res.string.settings_size_large
    }

private fun textSizeLabel(size: TextSize): StringResource =
    when (size) {
        TextSize.Small -> Res.string.settings_size_small
        TextSize.Medium -> Res.string.settings_size_medium
        TextSize.Large -> Res.string.settings_size_large
    }

private fun cornersLabel(corners: Corners): StringResource =
    when (corners) {
        Corners.Rounded -> Res.string.settings_corners_rounded
        Corners.Slight -> Res.string.settings_corners_slight
        Corners.Square -> Res.string.settings_corners_square
    }

private fun cardStyleLabel(style: CardStyle): StringResource =
    when (style) {
        CardStyle.Filled -> Res.string.settings_card_filled
        CardStyle.Outlined -> Res.string.settings_card_outlined
        CardStyle.Flat -> Res.string.settings_card_flat
    }

private fun openModeLabel(mode: EditorOpenMode): StringResource =
    when (mode) {
        EditorOpenMode.Preview -> Res.string.editor_mode_preview
        EditorOpenMode.Write -> Res.string.settings_open_write
        EditorOpenMode.LastUsed -> Res.string.settings_open_last
    }

private fun openModeStatus(mode: EditorOpenMode): StringResource =
    when (mode) {
        EditorOpenMode.Preview -> Res.string.settings_status_open_preview
        EditorOpenMode.Write -> Res.string.settings_status_open_write
        EditorOpenMode.LastUsed -> Res.string.settings_status_open_last
    }

private fun spacingLabel(spacing: LineSpacing): StringResource =
    when (spacing) {
        LineSpacing.Compact -> Res.string.settings_density_compact
        LineSpacing.Normal -> Res.string.settings_spacing_normal
        LineSpacing.Relaxed -> Res.string.settings_spacing_relaxed
    }

private fun widthLabel(column: WritingColumn): StringResource =
    when (column) {
        WritingColumn.Narrow -> Res.string.settings_width_narrow
        WritingColumn.Medium -> Res.string.settings_size_medium
        WritingColumn.Wide -> Res.string.settings_width_wide
    }

private fun previewLabel(lines: PreviewLines): StringResource =
    when (lines) {
        PreviewLines.None -> Res.string.settings_preview_none
        PreviewLines.One -> Res.string.settings_preview_one
        PreviewLines.Two -> Res.string.settings_preview_two
        PreviewLines.Three -> Res.string.settings_preview_three
    }

private fun densityLabel(density: CardDensity): StringResource =
    when (density) {
        CardDensity.Comfortable -> Res.string.settings_density_comfortable
        CardDensity.Compact -> Res.string.settings_density_compact
    }

private fun startLabel(start: StartScreen): StringResource =
    when (start) {
        StartScreen.Notes -> Res.string.drawer_notes
        StartScreen.Notebooks -> Res.string.drawer_notebooks
        StartScreen.Tags -> Res.string.drawer_tags
    }

/**
 * The desktop's settings: the categories in the list pane, each with its state as a second line, and the page of the
 * chosen one beside them, as Notes and Trash have their list and detail. Side by side, a page is always open (the
 * first, until another is chosen); in a window too narrow for two panes the list shows until a category is chosen,
 * and its page has a back arrow.
 */
@Composable
private fun SettingsPanes(
    state: SettingsUiState,
    actions: SettingsActions,
    dynamicColorAvailable: Boolean,
    themes: List<Theme>,
    snackbarHost: SnackbarHostState,
    onOpenDrawer: () -> Unit,
    onDialog: (SettingsDialog) -> Unit,
    about: @Composable (SnackbarHostState) -> Unit,
) {
    var chosen by rememberSaveable { mutableStateOf<SettingsSection?>(null) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val twoPane = maxWidth >= TwoPaneMinWidth
        val shown = chosen ?: if (twoPane) SettingsSection.Appearance else null
        ListDetailPanes(
            detailOpen = shown != null,
            list = { SettingsList(shown, state, onChoose = { chosen = it }, onOpenDrawer = onOpenDrawer) },
            detail = {
                if (shown != null) {
                    SettingsPage(
                        section = shown,
                        twoPane = twoPane,
                        onBack = { chosen = null },
                        state = state,
                        actions = actions,
                        dynamicColorAvailable = dynamicColorAvailable,
                        themes = themes,
                        snackbarHost = snackbarHost,
                        onDialog = onDialog,
                        about = about,
                    )
                }
            },
            empty = {},
        )
    }
}

/** The list pane: the title, then a row for each category with what it is set to. */
@Composable
private fun SettingsList(
    selected: SettingsSection?,
    state: SettingsUiState,
    onChoose: (SettingsSection) -> Unit,
    onOpenDrawer: () -> Unit,
) {
    Surface(
        color = paneColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 4.dp),
            ) {
                DrawerButton(onOpenDrawer)
                TopBarTitle(stringResource(Res.string.settings_title), Modifier.padding(start = 12.dp))
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            ) {
                for (section in SettingsSection.entries) {
                    SettingsCategoryRow(
                        section = section,
                        selected = section == selected,
                        status = sectionStatus(section, state),
                        onClick = { onChoose(section) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryRow(
    section: SettingsSection,
    selected: Boolean,
    status: String,
    onClick: () -> Unit,
) {
    ListItem(
        selected = selected,
        onClick = onClick,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = { Icon(painterResource(section.icon), contentDescription = null) },
        supportingContent = { Text(status, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    ) { Text(stringResource(section.title)) }
}

/** The second line of a category's row: what it is set to now, in a few words. */
@Composable
private fun sectionStatus(
    section: SettingsSection,
    state: SettingsUiState,
): String =
    when (section) {
        SettingsSection.Appearance -> {
            stringResource(
                Res.string.settings_status_appearance,
                stringResource(themeLabel(state.settings.theme)),
                stringResource(contrastLabel(state.settings.contrast)),
            )
        }

        SettingsSection.Lists -> {
            val display = state.settings.display
            val lines = display.previewLines.lines
            val preview =
                if (lines == 0) {
                    stringResource(Res.string.settings_status_preview_none)
                } else {
                    stringResource(Res.string.settings_status_preview, lines)
                }
            val counts =
                if (display.counts) {
                    Res.string.settings_status_counts_on
                } else {
                    Res.string.settings_status_counts_off
                }
            stringResource(Res.string.settings_status_lists, preview, stringResource(counts))
        }

        SettingsSection.Notes -> {
            val on = state.settings.renderMarkdown
            stringResource(
                Res.string.settings_status_lists,
                stringResource(
                    if (on) Res.string.settings_status_markdown_on else Res.string.settings_status_markdown_off,
                ),
                stringResource(openModeStatus(state.settings.display.openMode)),
            )
        }

        SettingsSection.Security -> {
            val on = state.settings.screenPrivacy
            stringResource(if (on) Res.string.settings_status_privacy_on else Res.string.settings_status_privacy_off)
        }

        SettingsSection.Desktop -> {
            val on = state.settings.keepInTray
            stringResource(if (on) Res.string.settings_status_tray_on else Res.string.settings_status_tray_off)
        }

        SettingsSection.Backup -> {
            stringResource(Res.string.settings_status_backup)
        }

        SettingsSection.Sync -> {
            when (state.account) {
                AuthState.NotConfigured -> stringResource(Res.string.settings_status_sync_off)
                AuthState.SignedOut -> stringResource(Res.string.settings_status_sync_signed_out)
                else -> syncSummary(state)
            }
        }

        SettingsSection.About -> {
            stringResource(Res.string.settings_status_about)
        }
    }

/** The page beside the list: the category's name as its title, then its groups in a column that stays readable. */
@Composable
private fun SettingsPage(
    section: SettingsSection,
    twoPane: Boolean,
    onBack: () -> Unit,
    state: SettingsUiState,
    actions: SettingsActions,
    dynamicColorAvailable: Boolean,
    themes: List<Theme>,
    snackbarHost: SnackbarHostState,
    onDialog: (SettingsDialog) -> Unit,
    about: @Composable (SnackbarHostState) -> Unit,
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            // Over the column below, so the two stay in line in a wide window.
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .widthIn(
                                max = PageWidth,
                            ).fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .padding(horizontal = 4.dp),
                ) {
                    if (twoPane) {
                        // In line with the text of the rows below.
                        Spacer(Modifier.width(28.dp))
                    } else {
                        val up = stringResource(Res.string.navigate_up)
                        TooltipIconButton(label = up, onClick = onBack) {
                            Icon(painterResource(Res.drawable.ic_arrow_back), contentDescription = up)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    TopBarTitle(stringResource(section.title))
                }
            }
        },
    ) { padding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()),
        ) {
            Column(Modifier.widthIn(max = PageWidth).fillMaxWidth()) {
                CompositionLocalProvider(LocalShowGroupTitles provides false) {
                    Spacer(Modifier.height(8.dp))
                    SettingsGroups(
                        section,
                        state,
                        actions,
                        dynamicColorAvailable,
                        themes,
                        snackbarHost,
                        onDialog,
                        about,
                    )
                }
                Spacer(Modifier.height(BottomSpace))
            }
        }
    }
}

/** The widest a category's page grows: its rows stay readable in a wide window. */
private val PageWidth = 680.dp

private enum class SettingsDialog { SignOut, ChangeServer, Import, Export }

/** One way to import or export: what it is called, what it makes or reads, and what happens when it is chosen. */
private class BackupChoice(
    val title: String,
    val summary: String,
    val onClick: () -> Unit,
)

/**
 * Import and Export each have a few ways to go about it, chosen here instead of a row in Settings for every one. A
 * choice closes the dialog and starts its file picker.
 */
@Composable
private fun BackupChoiceDialog(
    title: String,
    choices: List<BackupChoice>,
    icon: DrawableResource,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            DialogContent {
                for (choice in choices) {
                    ListItem(
                        onClick = choice.onClick,
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = { Icon(painterResource(icon), contentDescription = null) },
                        supportingContent = { Text(choice.summary) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) { Text(choice.title) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
}

/**
 * Backing up and syncing, step by step: connect a server, sign in, then the account with its sync status. The notes
 * work without any of it.
 */
@Composable
private fun SyncSection(
    state: SettingsUiState,
    actions: SettingsActions,
    onSignOut: () -> Unit,
    onChangeServer: () -> Unit,
) {
    val changeServer =
        Preference.Action(
            title = stringResource(Res.string.settings_change_server),
            summary = stringResource(Res.string.settings_change_server_summary),
            onClick = onChangeServer,
            icon = Res.drawable.ic_database,
        )
    val rows =
        when (state.account) {
            AuthState.NotConfigured -> {
                listOf(
                    Preference.Action(
                        title = stringResource(Res.string.settings_connect_server),
                        summary = stringResource(Res.string.settings_connect_server_summary),
                        onClick = actions.onConnectServer,
                        icon = Res.drawable.ic_cloud_upload,
                    ),
                )
            }

            AuthState.SignedOut -> {
                listOf(
                    Preference.Action(
                        title = stringResource(Res.string.settings_sign_in),
                        summary = stringResource(Res.string.settings_sign_in_summary),
                        onClick = actions.onSignIn,
                        icon = Res.drawable.ic_login,
                    ),
                    changeServer,
                )
            }

            AuthState.SignedIn -> {
                listOf(
                    Preference.Action(
                        title = state.email ?: stringResource(Res.string.settings_signed_in),
                        summary = state.server?.let { stringResource(Res.string.settings_account_summary, it) },
                        icon = Res.drawable.ic_mail,
                    ),
                    Preference.Action(
                        title = stringResource(Res.string.settings_sync_now),
                        summary = syncSummary(state),
                        // A second tap while a sync runs would only queue another one.
                        onClick = actions.onSyncNow.takeUnless { state.syncing },
                        icon = Res.drawable.ic_sync,
                    ),
                    Preference.Action(
                        title = stringResource(Res.string.settings_sign_out),
                        summary = stringResource(Res.string.settings_sign_out_summary),
                        onClick = onSignOut,
                        icon = Res.drawable.ic_logout,
                    ),
                    changeServer,
                )
            }
        }
    PreferenceGroup(Res.string.settings_sync, rows)
}

@Composable
private fun syncSummary(state: SettingsUiState): String {
    val failure = state.syncFailure
    return when {
        state.syncing -> {
            stringResource(Res.string.settings_syncing)
        }

        failure != null -> {
            stringResource(syncFailureText(failure))
        }

        state.pendingChanges > 0 -> {
            pluralStringResource(Res.plurals.settings_sync_pending, state.pendingChanges, state.pendingChanges)
        }

        else -> {
            stringResource(Res.string.settings_sync_up_to_date)
        }
    }
}

private fun syncFailureText(failure: RefreshFailure): StringResource =
    when (failure) {
        RefreshFailure.Offline -> Res.string.settings_sync_failed_offline
        RefreshFailure.SecureConnection -> Res.string.settings_sync_failed_secure
        RefreshFailure.Server -> Res.string.settings_sync_failed_server
        RefreshFailure.Unavailable -> Res.string.settings_sync_failed_unavailable
        RefreshFailure.SchemaOutdated -> Res.string.settings_sync_failed_schema
        RefreshFailure.Other -> Res.string.settings_sync_failed_other
    }

@Composable
private fun SignOutDialog(
    unsentChanges: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val message =
        buildString {
            append(stringResource(Res.string.settings_sign_out_message))
            if (unsentChanges > 0) {
                append("\n\n")
                append(pluralStringResource(Res.plurals.settings_unsent_changes, unsentChanges, unsentChanges))
            }
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.settings_sign_out_title)) },
        text = { DialogContent { Text(message) } },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.settings_sign_out)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
}

@Composable
private fun ChangeServerDialog(
    unsentChanges: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val message =
        buildString {
            append(stringResource(Res.string.settings_change_server_message))
            if (unsentChanges > 0) {
                append("\n\n")
                append(pluralStringResource(Res.plurals.settings_unsent_changes, unsentChanges, unsentChanges))
            }
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.settings_change_server_title)) },
        text = { DialogContent { Text(message) } },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.settings_continue)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
}

@Composable
private fun ImportDialog(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.settings_import_title)) },
        text = { DialogContent { Text(pluralStringResource(Res.plurals.settings_import_message, count, count)) } },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.settings_import)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
}

@Composable
private fun ProgressDialog(busy: Busy) {
    val message =
        stringResource(
            when (busy) {
                Busy.Exporting -> Res.string.settings_exporting
                Busy.Reading -> Res.string.markdown_import_reading
                Busy.Importing -> Res.string.settings_importing
            },
        )
    AlertDialog(
        onDismissRequest = {},
        confirmButton = {},
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator()
                Text(message, modifier = Modifier.padding(start = 24.dp))
            }
        },
    )
}

private fun themeLabel(theme: Theme): StringResource =
    when (theme) {
        Theme.System -> Res.string.settings_theme_system
        Theme.Battery -> Res.string.settings_theme_battery
        Theme.Light -> Res.string.settings_theme_light
        Theme.Dark -> Res.string.settings_theme_dark
    }

private fun contrastLabel(contrast: Contrast): StringResource =
    when (contrast) {
        Contrast.Low -> Res.string.settings_contrast_low
        Contrast.Medium -> Res.string.settings_contrast_medium
        Contrast.High -> Res.string.settings_contrast_high
    }

@Composable
private fun messageText(message: SettingsMessage): String =
    when (message) {
        SettingsMessage.StartAtLoginFailed -> {
            stringResource(Res.string.settings_start_failed)
        }

        SettingsMessage.ExportDone -> {
            stringResource(Res.string.settings_export_done)
        }

        SettingsMessage.ExportFailed -> {
            stringResource(Res.string.settings_export_failed)
        }

        SettingsMessage.NothingToExport -> {
            stringResource(Res.string.settings_nothing_to_export)
        }

        SettingsMessage.ImportInvalid -> {
            stringResource(Res.string.settings_import_invalid)
        }

        SettingsMessage.ImportUnsupportedVersion -> {
            stringResource(Res.string.settings_import_unsupported)
        }

        SettingsMessage.ImportFailed -> {
            stringResource(Res.string.settings_import_failed)
        }

        SettingsMessage.NoMarkdownFound -> {
            stringResource(Res.string.markdown_import_nothing)
        }

        SettingsMessage.ImportTooLarge -> {
            stringResource(Res.string.markdown_import_too_large)
        }

        SettingsMessage.MarkdownReadFailed -> {
            stringResource(Res.string.markdown_import_failed)
        }

        is SettingsMessage.ImportDone -> {
            pluralStringResource(Res.plurals.settings_import_done, message.count, message.count)
        }
    }

/** Room below the last group, so it does not end against the screen's edge. */
private val BottomSpace = 24.dp

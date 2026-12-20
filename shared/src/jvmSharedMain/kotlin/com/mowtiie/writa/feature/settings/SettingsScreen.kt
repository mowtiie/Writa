package com.mowtiie.writa.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mowtiie.writa.core.datastore.Theme
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.ChoiceRow
import com.mowtiie.writa.core.ui.CollectEvents
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.core.ui.DrawerButton
import com.mowtiie.writa.core.ui.LocalShortcuts
import com.mowtiie.writa.core.ui.Preference
import com.mowtiie.writa.core.ui.PreferenceGroup
import com.mowtiie.writa.core.ui.ReadableColumn
import com.mowtiie.writa.core.ui.TopBarTitle
import com.mowtiie.writa.core.ui.batterySaverAvailable
import com.mowtiie.writa.core.ui.dynamicColorAvailable
import com.mowtiie.writa.core.ui.rememberBackupFilePickers
import com.mowtiie.writa.core.ui.rememberMarkdownPickers
import com.mowtiie.writa.core.ui.theme.Contrast
import com.mowtiie.writa.feature.about.AboutSection
import com.mowtiie.writa.feature.notes.RefreshFailure
import com.mowtiie.writa.feature.settings.importer.MarkdownImportOptions
import com.mowtiie.writa.feature.setup.SetupDialog
import com.mowtiie.writa.feature.setup.SetupSheet
import com.mowtiie.writa.navigation.AuthState
import com.mowtiie.writa.navigation.SettingsNavigation
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_auto_awesome
import com.mowtiie.writa.shared.generated.resources.ic_cloud_upload
import com.mowtiie.writa.shared.generated.resources.ic_contrast
import com.mowtiie.writa.shared.generated.resources.ic_database
import com.mowtiie.writa.shared.generated.resources.ic_file_download
import com.mowtiie.writa.shared.generated.resources.ic_file_upload
import com.mowtiie.writa.shared.generated.resources.ic_format_heading
import com.mowtiie.writa.shared.generated.resources.ic_login
import com.mowtiie.writa.shared.generated.resources.ic_logout
import com.mowtiie.writa.shared.generated.resources.ic_mail
import com.mowtiie.writa.shared.generated.resources.ic_palette
import com.mowtiie.writa.shared.generated.resources.ic_power
import com.mowtiie.writa.shared.generated.resources.ic_sync
import com.mowtiie.writa.shared.generated.resources.ic_tray
import com.mowtiie.writa.shared.generated.resources.ic_visibility_off
import com.mowtiie.writa.shared.generated.resources.markdown_import_failed
import com.mowtiie.writa.shared.generated.resources.markdown_import_nothing
import com.mowtiie.writa.shared.generated.resources.markdown_import_reading
import com.mowtiie.writa.shared.generated.resources.markdown_import_too_large
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.settings_account_summary
import com.mowtiie.writa.shared.generated.resources.settings_appearance
import com.mowtiie.writa.shared.generated.resources.settings_backup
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
import com.mowtiie.writa.shared.generated.resources.settings_keep_in_tray
import com.mowtiie.writa.shared.generated.resources.settings_keep_in_tray_summary
import com.mowtiie.writa.shared.generated.resources.settings_notes
import com.mowtiie.writa.shared.generated.resources.settings_nothing_to_export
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
import com.mowtiie.writa.shared.generated.resources.settings_start_failed
import com.mowtiie.writa.shared.generated.resources.settings_start_installed_only
import com.mowtiie.writa.shared.generated.resources.settings_start_with_windows
import com.mowtiie.writa.shared.generated.resources.settings_start_with_windows_minimized
import com.mowtiie.writa.shared.generated.resources.settings_start_with_windows_tray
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
import com.mowtiie.writa.shared.generated.resources.settings_theme
import com.mowtiie.writa.shared.generated.resources.settings_theme_battery
import com.mowtiie.writa.shared.generated.resources.settings_theme_dark
import com.mowtiie.writa.shared.generated.resources.settings_theme_light
import com.mowtiie.writa.shared.generated.resources.settings_theme_system
import com.mowtiie.writa.shared.generated.resources.settings_title
import com.mowtiie.writa.shared.generated.resources.settings_unsent_changes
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
    ReadableColumn {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                TopAppBar(
                    title = { TopBarTitle(stringResource(Res.string.settings_title)) },
                    navigationIcon = { DrawerButton(onOpenDrawer) },
                    scrollBehavior = scrollBehavior,
                    // On the desktop the bar stays the page's colour when scrolled: in the readable column, a tint
                    // would be a box floating over the page.
                    colors =
                        if (LocalShortcuts.current != null) {
                            TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                scrolledContainerColor = MaterialTheme.colorScheme.background,
                            )
                        } else {
                            TopAppBarDefaults.topAppBarColors()
                        },
                )
            },
            snackbarHost = { SnackbarHost(snackbarHost) },
            containerColor = MaterialTheme.colorScheme.background,
        ) { padding ->
            Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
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
                    ),
                )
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
                    ),
                )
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
                PreferenceGroup(
                    Res.string.settings_backup,
                    listOf(
                        Preference.Action(
                            title = stringResource(Res.string.settings_import),
                            summary = stringResource(Res.string.settings_import_summary),
                            onClick = { dialog = SettingsDialog.Import },
                            icon = Res.drawable.ic_file_download,
                        ),
                        Preference.Action(
                            title = stringResource(Res.string.settings_export),
                            summary = stringResource(Res.string.settings_export_summary),
                            onClick = { dialog = SettingsDialog.Export },
                            icon = Res.drawable.ic_file_upload,
                        ),
                    ),
                )
                SyncSection(
                    state = state,
                    actions = actions,
                    onSignOut = { dialog = SettingsDialog.SignOut },
                    onChangeServer = { dialog = SettingsDialog.ChangeServer },
                )
                about(snackbarHost)
                Spacer(Modifier.height(BottomSpace))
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

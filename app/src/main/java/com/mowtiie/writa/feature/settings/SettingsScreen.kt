package com.mowtiie.writa.feature.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mowtiie.writa.R
import com.mowtiie.writa.core.datastore.Theme
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.ChoiceRow
import com.mowtiie.writa.core.ui.CollectEvents
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.core.ui.DrawerButton
import com.mowtiie.writa.core.ui.Preference
import com.mowtiie.writa.core.ui.PreferenceGroup
import com.mowtiie.writa.core.ui.TopBarTitle
import com.mowtiie.writa.core.ui.theme.Contrast
import com.mowtiie.writa.feature.notes.RefreshFailure
import com.mowtiie.writa.feature.setup.SetupSheet
import com.mowtiie.writa.navigation.AuthState
import com.mowtiie.writa.navigation.SettingsNavigation

/** What the user can do on the settings screen. */
class SettingsActions(
    val onThemeChange: (Theme) -> Unit = {},
    val onContrastChange: (Contrast) -> Unit = {},
    val onDynamicColorChange: (Boolean) -> Unit = {},
    val onScreenPrivacyChange: (Boolean) -> Unit = {},
    val onRenderMarkdownChange: (Boolean) -> Unit = {},
    val onExport: () -> Unit = {},
    val onImport: () -> Unit = {},
    val onImportConfirm: () -> Unit = {},
    val onImportDismiss: () -> Unit = {},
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
                app.documents,
                app.authRepository,
                app.connectionStore,
                app.sessionStore,
                app.applicationScope,
            )
        },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val exportFile =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE)) { uri ->
            uri?.let { viewModel.onExportFileChosen(it.toString()) }
        }
    val importFile =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { viewModel.onImportFileChosen(it.toString()) }
        }
    CollectEvents(viewModel.events) { event ->
        when (event) {
            is SettingsEvent.ChooseExportFile -> exportFile.launch(event.fileName)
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
        remember(viewModel, importFile, navigation) {
            SettingsActions(
                onThemeChange = viewModel::onThemeChange,
                onContrastChange = viewModel::onContrastChange,
                onDynamicColorChange = viewModel::onDynamicColorChange,
                onScreenPrivacyChange = viewModel::onScreenPrivacyChange,
                onRenderMarkdownChange = viewModel::onRenderMarkdownChange,
                onExport = viewModel::onExport,
                onImport = { importFile.launch(arrayOf(BACKUP_MIME_TYPE)) },
                onImportConfirm = viewModel::onImportConfirm,
                onImportDismiss = viewModel::onImportDismiss,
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
        dynamicColorAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        onOpenDrawer = navigation.onOpenDrawer,
    )
    if (setupOpen) SetupSheet(onDismiss = { setupOpen = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    actions: SettingsActions,
    dynamicColorAvailable: Boolean,
    onOpenDrawer: () -> Unit,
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
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { TopBarTitle(stringResource(R.string.settings_title)) },
                navigationIcon = { DrawerButton(onOpenDrawer) },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHost) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
            PreferenceGroup(
                R.string.settings_appearance,
                listOfNotNull(
                    Preference.Action(
                        title = stringResource(R.string.settings_theme),
                        summary = stringResource(themeLabel(state.settings.theme)),
                        onClick = { dialog = SettingsDialog.Theme },
                    ),
                    Preference.Action(
                        title = stringResource(R.string.settings_contrast),
                        summary = stringResource(contrastLabel(state.settings.contrast)),
                        onClick = { dialog = SettingsDialog.Contrast },
                    ),
                    if (dynamicColorAvailable) {
                        Preference.Toggle(
                            title = stringResource(R.string.settings_dynamic_color),
                            summary = stringResource(R.string.settings_dynamic_color_summary),
                            checked = state.settings.dynamicColor,
                            onCheckedChange = actions.onDynamicColorChange,
                        )
                    } else {
                        null
                    },
                ),
            )
            PreferenceGroup(
                R.string.settings_notes,
                listOf(
                    Preference.Toggle(
                        title = stringResource(R.string.settings_render_markdown),
                        summary = stringResource(R.string.settings_render_markdown_summary),
                        checked = state.settings.renderMarkdown,
                        onCheckedChange = actions.onRenderMarkdownChange,
                    ),
                ),
            )
            PreferenceGroup(
                R.string.settings_security,
                listOf(
                    Preference.Toggle(
                        title = stringResource(R.string.settings_screen_privacy),
                        summary = stringResource(R.string.settings_screen_privacy_summary),
                        checked = state.settings.screenPrivacy,
                        onCheckedChange = actions.onScreenPrivacyChange,
                    ),
                ),
            )
            PreferenceGroup(
                R.string.settings_backup,
                listOf(
                    Preference.Action(
                        title = stringResource(R.string.settings_import),
                        summary = stringResource(R.string.settings_import_summary),
                        onClick = actions.onImport,
                    ),
                    Preference.Action(
                        title = stringResource(R.string.settings_export),
                        summary = stringResource(R.string.settings_export_summary),
                        onClick = actions.onExport,
                    ),
                ),
            )
            SyncSection(
                state = state,
                actions = actions,
                onSignOut = { dialog = SettingsDialog.SignOut },
                onChangeServer = { dialog = SettingsDialog.ChangeServer },
            )
            Spacer(Modifier.height(BottomSpace))
        }
    }

    when (dialog) {
        SettingsDialog.Theme -> {
            ChoiceDialog(
                title = stringResource(R.string.settings_theme),
                options = Theme.entries.map { it to stringResource(themeLabel(it)) },
                selected = state.settings.theme,
                onSelect = actions.onThemeChange,
                onDismiss = { dialog = null },
            )
        }

        SettingsDialog.Contrast -> {
            ChoiceDialog(
                title = stringResource(R.string.settings_contrast),
                options = Contrast.entries.map { it to stringResource(contrastLabel(it)) },
                selected = state.settings.contrast,
                onSelect = actions.onContrastChange,
                onDismiss = { dialog = null },
            )
        }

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

        null -> {
            Unit
        }
    }
    state.importCount?.let { count ->
        ImportDialog(count, onConfirm = actions.onImportConfirm, onDismiss = actions.onImportDismiss)
    }
    state.busy?.let { ProgressDialog(it) }
}

private enum class SettingsDialog { Theme, Contrast, SignOut, ChangeServer }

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
            title = stringResource(R.string.settings_change_server),
            summary = stringResource(R.string.settings_change_server_summary),
            onClick = onChangeServer,
        )
    val rows =
        when (state.account) {
            AuthState.NotConfigured -> {
                listOf(
                    Preference.Action(
                        title = stringResource(R.string.settings_connect_server),
                        summary = stringResource(R.string.settings_connect_server_summary),
                        onClick = actions.onConnectServer,
                    ),
                )
            }

            AuthState.SignedOut -> {
                listOf(
                    Preference.Action(
                        title = stringResource(R.string.settings_sign_in),
                        summary = stringResource(R.string.settings_sign_in_summary),
                        onClick = actions.onSignIn,
                    ),
                    changeServer,
                )
            }

            AuthState.SignedIn -> {
                listOf(
                    Preference.Action(
                        title = state.email ?: stringResource(R.string.settings_signed_in),
                        summary = state.server?.let { stringResource(R.string.settings_account_summary, it) },
                    ),
                    Preference.Action(
                        title = stringResource(R.string.settings_sync_now),
                        summary = syncSummary(state),
                        // A second tap while a sync runs would only queue another one.
                        onClick = actions.onSyncNow.takeUnless { state.syncing },
                    ),
                    Preference.Action(
                        title = stringResource(R.string.settings_sign_out),
                        summary = stringResource(R.string.settings_sign_out_summary),
                        onClick = onSignOut,
                    ),
                    changeServer,
                )
            }
        }
    PreferenceGroup(R.string.settings_sync, rows)
}

@Composable
private fun syncSummary(state: SettingsUiState): String {
    val failure = state.syncFailure
    return when {
        state.syncing -> {
            stringResource(R.string.settings_syncing)
        }

        failure != null -> {
            stringResource(syncFailureText(failure))
        }

        state.pendingChanges > 0 -> {
            pluralStringResource(R.plurals.settings_sync_pending, state.pendingChanges, state.pendingChanges)
        }

        else -> {
            stringResource(R.string.settings_sync_up_to_date)
        }
    }
}

private fun syncFailureText(failure: RefreshFailure): Int =
    when (failure) {
        RefreshFailure.Offline -> R.string.settings_sync_failed_offline
        RefreshFailure.SecureConnection -> R.string.settings_sync_failed_secure
        RefreshFailure.Server -> R.string.settings_sync_failed_server
        RefreshFailure.Unavailable -> R.string.settings_sync_failed_unavailable
        RefreshFailure.SchemaOutdated -> R.string.settings_sync_failed_schema
        RefreshFailure.Other -> R.string.settings_sync_failed_other
    }

@Composable
private fun SignOutDialog(
    unsentChanges: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val message =
        buildString {
            append(stringResource(R.string.settings_sign_out_message))
            if (unsentChanges > 0) {
                append("\n\n")
                append(pluralStringResource(R.plurals.settings_unsent_changes, unsentChanges, unsentChanges))
            }
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_sign_out_title)) },
        text = { DialogContent { Text(message) } },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.settings_sign_out)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.notes_confirm_cancel)) } },
    )
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            DialogContent(Modifier.selectableGroup()) {
                for ((value, label) in options) {
                    ChoiceRow(
                        label = label,
                        selected = value == selected,
                        onClick = {
                            onSelect(value)
                            onDismiss()
                        },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.notes_confirm_cancel)) } },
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
            append(stringResource(R.string.settings_change_server_message))
            if (unsentChanges > 0) {
                append("\n\n")
                append(pluralStringResource(R.plurals.settings_unsent_changes, unsentChanges, unsentChanges))
            }
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_change_server_title)) },
        text = { DialogContent { Text(message) } },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.settings_continue)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.notes_confirm_cancel)) } },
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
        title = { Text(stringResource(R.string.settings_import_title)) },
        text = { DialogContent { Text(pluralStringResource(R.plurals.settings_import_message, count, count)) } },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.settings_import)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.notes_confirm_cancel)) } },
    )
}

@Composable
private fun ProgressDialog(busy: Busy) {
    val message =
        stringResource(if (busy == Busy.Exporting) R.string.settings_exporting else R.string.settings_importing)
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

private fun themeLabel(theme: Theme): Int =
    when (theme) {
        Theme.System -> R.string.settings_theme_system
        Theme.Battery -> R.string.settings_theme_battery
        Theme.Light -> R.string.settings_theme_light
        Theme.Dark -> R.string.settings_theme_dark
    }

private fun contrastLabel(contrast: Contrast): Int =
    when (contrast) {
        Contrast.Low -> R.string.settings_contrast_low
        Contrast.Medium -> R.string.settings_contrast_medium
        Contrast.High -> R.string.settings_contrast_high
    }

@Composable
private fun messageText(message: SettingsMessage): String =
    when (message) {
        SettingsMessage.ExportDone -> {
            stringResource(R.string.settings_export_done)
        }

        SettingsMessage.ExportFailed -> {
            stringResource(R.string.settings_export_failed)
        }

        SettingsMessage.NothingToExport -> {
            stringResource(R.string.settings_nothing_to_export)
        }

        SettingsMessage.ImportInvalid -> {
            stringResource(R.string.settings_import_invalid)
        }

        SettingsMessage.ImportUnsupportedVersion -> {
            stringResource(R.string.settings_import_unsupported)
        }

        SettingsMessage.ImportFailed -> {
            stringResource(R.string.settings_import_failed)
        }

        is SettingsMessage.ImportDone -> {
            pluralStringResource(R.plurals.settings_import_done, message.count, message.count)
        }
    }

private const val BACKUP_MIME_TYPE = "application/json"

/** Room below the last group, so it does not end against the screen's edge. */
private val BottomSpace = 24.dp

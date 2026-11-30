package com.mowtiie.writa.feature.setup

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.ClearTextButton
import com.mowtiie.writa.core.ui.CollectEvents
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.core.ui.FilterObscuredTouches
import com.mowtiie.writa.core.ui.FormProgress
import com.mowtiie.writa.core.ui.submitOnHardwareEnter
import com.mowtiie.writa.core.ui.theme.LocalSerifFont
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.error_field_required
import com.mowtiie.writa.shared.generated.resources.error_key_invalid
import com.mowtiie.writa.shared.generated.resources.error_key_rejected
import com.mowtiie.writa.shared.generated.resources.error_secure_connection
import com.mowtiie.writa.shared.generated.resources.error_server_not_reached
import com.mowtiie.writa.shared.generated.resources.error_server_unexpected_response
import com.mowtiie.writa.shared.generated.resources.error_server_url_invalid
import com.mowtiie.writa.shared.generated.resources.error_server_url_scheme_required
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.settings_connect_server
import com.mowtiie.writa.shared.generated.resources.setup_connect
import com.mowtiie.writa.shared.generated.resources.setup_connecting
import com.mowtiie.writa.shared.generated.resources.setup_dialog_hint
import com.mowtiie.writa.shared.generated.resources.setup_dialog_intro
import com.mowtiie.writa.shared.generated.resources.setup_key_label
import com.mowtiie.writa.shared.generated.resources.setup_title
import com.mowtiie.writa.shared.generated.resources.setup_url_helper
import com.mowtiie.writa.shared.generated.resources.setup_url_label
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.stringResource

/**
 * Connecting a server, as a sheet over the settings. It closes by itself once the server is saved (the settings then
 * move on to signing in), and cannot be dismissed while the server is being checked, so a check never finishes
 * unseen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupSheet(
    onDismiss: () -> Unit,
    viewModel: SetupViewModel =
        appViewModel { app ->
            SetupViewModel(createSavedStateHandle(), app.setupDefaults, app.serverProbe, app.connectionStore)
        },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isLoading by rememberUpdatedState(state.isLoading)
    // Reopened after an earlier attempt: start without its errors.
    LaunchedEffect(viewModel) { viewModel.onOpened() }
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            confirmValueChange = { it != SheetValue.Hidden || !isLoading },
        )
    ModalBottomSheet(
        onDismissRequest = { if (!isLoading) onDismiss() },
        sheetState = sheetState,
    ) {
        // A fixed height: errors and progress appear without the sheet changing size while the keyboard closes,
        // which could leave it off screen and blocking every tap (Material 3 1.4.0). The form scrolls instead.
        SetupForm(
            state = state,
            events = viewModel.events,
            onUrlChange = viewModel::onUrlChange,
            onKeyChange = viewModel::onKeyChange,
            onSubmit = viewModel::submit,
            modifier = Modifier.height(SHEET_HEIGHT),
        )
    }
}

/** The server address and key, checked and saved by [SetupViewModel]. */
@Composable
fun SetupForm(
    state: SetupUiState,
    onUrlChange: (String) -> Unit,
    onKeyChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    events: Flow<SetupEvent> = emptyFlow(),
) {
    FilterObscuredTouches()
    val urlFocus = remember { FocusRequester() }
    val keyFocus = remember { FocusRequester() }
    CollectEvents(events) { event ->
        when (event) {
            SetupEvent.FocusUrl -> urlFocus.requestFocus()
            SetupEvent.FocusKey -> keyFocus.requestFocus()
        }
    }

    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
    ) {
        // Just the heading and the fields.
        Text(
            text = stringResource(Res.string.setup_title),
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = LocalSerifFont.current,
            modifier = Modifier.padding(bottom = 24.dp).semantics { heading() },
        )
        SetupFields(state, onUrlChange, onKeyChange, onSubmit, urlFocus, keyFocus)
        Button(
            onClick = onSubmit,
            enabled = !state.isLoading,
            modifier = Modifier.padding(top = 16.dp).fillMaxWidth(),
        ) {
            Text(stringResource(Res.string.setup_connect))
        }
    }
}

/** The server address and key, then the progress while they are checked. */
@Composable
private fun SetupFields(
    state: SetupUiState,
    onUrlChange: (String) -> Unit,
    onKeyChange: (String) -> Unit,
    onSubmit: () -> Unit,
    urlFocus: FocusRequester,
    keyFocus: FocusRequester,
) {
    Column {
        val urlError = state.urlProblem?.let { urlMessage(it) }
        OutlinedTextField(
            value = state.url,
            onValueChange = onUrlChange,
            label = { Text(stringResource(Res.string.setup_url_label)) },
            isError = urlError != null,
            supportingText = { Text(urlError ?: stringResource(Res.string.setup_url_helper)) },
            trailingIcon = clearButtonFor(state.url, state.isLoading) { onUrlChange("") },
            singleLine = true,
            enabled = !state.isLoading,
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next,
                ),
            keyboardActions = KeyboardActions(onNext = { keyFocus.requestFocus() }),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .focusRequester(urlFocus)
                    .semantics { urlError?.let { error(it) } },
        )

        val keyError = state.keyProblem?.let { keyMessage(it) }
        OutlinedTextField(
            value = state.key,
            onValueChange = onKeyChange,
            label = { Text(stringResource(Res.string.setup_key_label)) },
            isError = keyError != null,
            supportingText = keyError?.let { { Text(it) } },
            trailingIcon = clearButtonFor(state.key, state.isLoading) { onKeyChange("") },
            singleLine = true,
            enabled = !state.isLoading,
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier =
                Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .focusRequester(keyFocus)
                    .submitOnHardwareEnter(onSubmit)
                    .semantics { keyError?.let { error(it) } },
        )

        FormProgress(state.isLoading, stringResource(Res.string.setup_connecting), Modifier.padding(top = 16.dp))
    }
}

/**
 * Connecting a server on the desktop (frame 04): a centred dialog rather than the phone's sheet, as there is no
 * on-screen keyboard to make room for. It says what connecting does, takes the same fields, and says where to find
 * them. Enter in the key confirms, Esc or Cancel closes it; neither can close it while the server is being checked.
 * Like the sheet, it closes by itself once the server is saved.
 */
@Composable
fun SetupDialog(
    onDismiss: () -> Unit,
    viewModel: SetupViewModel =
        appViewModel { app ->
            SetupViewModel(createSavedStateHandle(), app.setupDefaults, app.serverProbe, app.connectionStore)
        },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.onOpened() }
    val urlFocus = remember { FocusRequester() }
    val keyFocus = remember { FocusRequester() }
    CollectEvents(viewModel.events) { event ->
        when (event) {
            SetupEvent.FocusUrl -> urlFocus.requestFocus()
            SetupEvent.FocusKey -> keyFocus.requestFocus()
        }
    }
    LaunchedEffect(Unit) { urlFocus.requestFocus() }
    AlertDialog(
        onDismissRequest = { if (!state.isLoading) onDismiss() },
        title = { Text(stringResource(Res.string.settings_connect_server), fontFamily = LocalSerifFont.current) },
        text = {
            DialogContent(Modifier.widthIn(max = DialogFormWidth)) {
                Text(
                    stringResource(Res.string.setup_dialog_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
                SetupFields(
                    state,
                    viewModel::onUrlChange,
                    viewModel::onKeyChange,
                    viewModel::submit,
                    urlFocus,
                    keyFocus,
                )
                Text(
                    stringResource(Res.string.setup_dialog_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            Button(onClick = viewModel::submit, enabled = !state.isLoading) {
                Text(stringResource(Res.string.setup_connect))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isLoading) {
                Text(stringResource(Res.string.notes_confirm_cancel))
            }
        },
    )
}

/** The dialog's form, as wide as frame 04's. */
private val DialogFormWidth = 480.dp

private fun clearButtonFor(
    value: String,
    isLoading: Boolean,
    onClear: () -> Unit,
): (@Composable () -> Unit)? = if (value.isNotEmpty() && !isLoading) ({ ClearTextButton(onClear) }) else null

/**
 * The sheet's height, whatever errors or progress it shows: enough for the heading, both fields with an error under
 * each, the progress line and Connect. A shorter screen gives it what room there is, and the form scrolls.
 */
private val SHEET_HEIGHT = 400.dp

@Composable
private fun urlMessage(problem: UrlProblem): String =
    when (problem) {
        UrlProblem.Required -> stringResource(Res.string.error_field_required)
        UrlProblem.SchemeRequired -> stringResource(Res.string.error_server_url_scheme_required)
        UrlProblem.Invalid -> stringResource(Res.string.error_server_url_invalid)
        UrlProblem.NotReached -> stringResource(Res.string.error_server_not_reached)
        UrlProblem.SecureConnection -> stringResource(Res.string.error_secure_connection)
        is UrlProblem.UnexpectedResponse -> stringResource(Res.string.error_server_unexpected_response, problem.code)
    }

@Composable
private fun keyMessage(problem: KeyProblem): String =
    when (problem) {
        KeyProblem.Required -> stringResource(Res.string.error_field_required)
        KeyProblem.Invalid -> stringResource(Res.string.error_key_invalid)
        is KeyProblem.Rejected -> stringResource(Res.string.error_key_rejected, problem.code)
    }

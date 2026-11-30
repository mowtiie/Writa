package com.mowtiie.writa.feature.auth

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.core.ui.CenteredForm
import com.mowtiie.writa.core.ui.ClearTextButton
import com.mowtiie.writa.core.ui.CollectEvents
import com.mowtiie.writa.core.ui.FilterObscuredTouches
import com.mowtiie.writa.core.ui.FormProgress
import com.mowtiie.writa.core.ui.NavigateUpButton
import com.mowtiie.writa.core.ui.submitOnHardwareEnter
import com.mowtiie.writa.core.ui.theme.LocalSerifFont
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.app_name
import com.mowtiie.writa.shared.generated.resources.app_slogan
import com.mowtiie.writa.shared.generated.resources.error_connection_not_set_up
import com.mowtiie.writa.shared.generated.resources.error_email_invalid
import com.mowtiie.writa.shared.generated.resources.error_field_required
import com.mowtiie.writa.shared.generated.resources.error_generic_try_again
import com.mowtiie.writa.shared.generated.resources.error_secure_connection
import com.mowtiie.writa.shared.generated.resources.error_server_unreachable
import com.mowtiie.writa.shared.generated.resources.ic_lock
import com.mowtiie.writa.shared.generated.resources.ic_mail
import com.mowtiie.writa.shared.generated.resources.ic_visibility
import com.mowtiie.writa.shared.generated.resources.ic_visibility_off
import com.mowtiie.writa.shared.generated.resources.login_change_server
import com.mowtiie.writa.shared.generated.resources.login_create_account
import com.mowtiie.writa.shared.generated.resources.login_email_label
import com.mowtiie.writa.shared.generated.resources.login_hide_password
import com.mowtiie.writa.shared.generated.resources.login_password_label
import com.mowtiie.writa.shared.generated.resources.login_server
import com.mowtiie.writa.shared.generated.resources.login_show_password
import com.mowtiie.writa.shared.generated.resources.login_sign_in
import com.mowtiie.writa.shared.generated.resources.login_working
import com.mowtiie.writa.shared.generated.resources.message_confirm_email
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.settings_sign_in_summary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun LoginDestination(
    onBack: () -> Unit,
    viewModel: LoginViewModel =
        appViewModel { app ->
            LoginViewModel(createSavedStateHandle(), app.authRepository, app.connectionStore)
        },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LoginScreen(
        state = state,
        events = viewModel.events,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSignIn = viewModel::signIn,
        onCreateAccount = viewModel::signUp,
        onChangeServer = viewModel::changeServer,
        onMessageShown = viewModel::onMessageShown,
        onBack = onBack,
    )
}

@Composable
fun LoginScreen(
    state: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSignIn: () -> Unit,
    onCreateAccount: () -> Unit,
    onChangeServer: () -> Unit,
    onMessageShown: () -> Unit,
    events: Flow<LoginEvent> = emptyFlow(),
    onBack: (() -> Unit)? = null,
) {
    FilterObscuredTouches()
    val emailFocus = remember { FocusRequester() }
    val passwordFocus = remember { FocusRequester() }
    CollectEvents(events) { event ->
        when (event) {
            LoginEvent.FocusEmail -> emailFocus.requestFocus()
            LoginEvent.FocusPassword -> passwordFocus.requestFocus()
        }
    }

    val snackbarHost = remember { SnackbarHostState() }
    val message = state.message?.let { messageText(it) }
    LaunchedEffect(message) {
        if (message != null) {
            snackbarHost.showSnackbar(message)
            onMessageShown()
        }
    }

    Scaffold(snackbarHost = {
        SnackbarHost(snackbarHost)
    }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Box(Modifier.fillMaxSize()) {
            CenteredForm(Modifier.padding(padding)) {
                Text(
                    text = stringResource(Res.string.app_name),
                    style = MaterialTheme.typography.displayMedium,
                    fontFamily = LocalSerifFont.current,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = MIN_TITLE_SIZE, maxFontSize = MAX_TITLE_SIZE),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().semantics { heading() },
                )
                Text(
                    text = stringResource(Res.string.app_slogan),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = LocalSerifFont.current,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp, bottom = 24.dp).fillMaxWidth(),
                )

                LoginFields(state, onEmailChange, onPasswordChange, onSignIn, emailFocus, passwordFocus)

                FormProgress(state.isLoading, stringResource(Res.string.login_working), Modifier.padding(top = 16.dp))
                Button(
                    onClick = onSignIn,
                    enabled = !state.isLoading,
                    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp).fillMaxWidth(),
                ) {
                    Text(stringResource(Res.string.login_sign_in))
                }
                TextButton(onClick = onCreateAccount, enabled = !state.isLoading, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.login_create_account))
                }

                state.serverHost?.let { host ->
                    Text(
                        text = stringResource(Res.string.login_server, host),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 24.dp).fillMaxWidth(),
                    )
                }
                TextButton(onClick = onChangeServer, enabled = !state.isLoading, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.login_change_server))
                }
            }
            onBack?.let { NavigateUpButton(it, Modifier.align(Alignment.TopStart)) }
        }
    }
}

/** The email and the password (with Show / Hide), as the phone's screen and the desktop's dialog take them. */
@Composable
private fun LoginFields(
    state: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSignIn: () -> Unit,
    emailFocus: FocusRequester,
    passwordFocus: FocusRequester,
) {
    Column {
        val emailError = state.emailProblem?.let { emailMessage(it) }
        OutlinedTextField(
            value = state.email,
            onValueChange = onEmailChange,
            label = { Text(stringResource(Res.string.login_email_label)) },
            isError = emailError != null,
            supportingText = emailError?.let { { Text(it) } },
            leadingIcon = { Icon(painterResource(Res.drawable.ic_mail), contentDescription = null) },
            trailingIcon =
                if (state.email.isNotEmpty() && !state.isLoading) {
                    { ClearTextButton { onEmailChange("") } }
                } else {
                    null
                },
            singleLine = true,
            enabled = !state.isLoading,
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next,
                ),
            keyboardActions = KeyboardActions(onNext = { passwordFocus.requestFocus() }),
            modifier =
                Modifier
                    .padding(bottom = 16.dp)
                    .fillMaxWidth()
                    .focusRequester(emailFocus)
                    .semantics {
                        contentType = ContentType.EmailAddress
                        emailError?.let { error(it) }
                    },
        )

        var showPassword by rememberSaveable { mutableStateOf(false) }
        val passwordError = state.passwordProblem?.let { passwordMessage(it) }
        val visibilityIcon = if (showPassword) Res.drawable.ic_visibility_off else Res.drawable.ic_visibility
        val visibilityLabel =
            if (showPassword) Res.string.login_hide_password else Res.string.login_show_password
        val passwordTransformation =
            if (showPassword) VisualTransformation.None else PasswordVisualTransformation()
        OutlinedTextField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = { Text(stringResource(Res.string.login_password_label)) },
            isError = passwordError != null,
            supportingText = passwordError?.let { { Text(it) } },
            leadingIcon = { Icon(painterResource(Res.drawable.ic_lock), contentDescription = null) },
            singleLine = true,
            enabled = !state.isLoading,
            visualTransformation = passwordTransformation,
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        painter = painterResource(visibilityIcon),
                        contentDescription = stringResource(visibilityLabel),
                    )
                }
            },
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
            keyboardActions = KeyboardActions(onDone = { onSignIn() }),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .focusRequester(passwordFocus)
                    .submitOnHardwareEnter(onSignIn)
                    .semantics {
                        contentType = ContentType.Password
                        passwordError?.let { error(it) }
                    },
        )
    }
}

/**
 * Sign-in on the desktop: a centred dialog over the settings (frame 00), not the phone's full screen, as there is no
 * on-screen keyboard to make room for. The same fields, then the server with Change server, then Create an account,
 * Cancel and Sign in. Enter in the password signs in; Esc or Cancel closes it, but not while signing in. Like the
 * screen, it leaves by itself once signed in (or after Change server).
 */
@Composable
fun LoginDialogContent(
    onBack: () -> Unit,
    viewModel: LoginViewModel =
        appViewModel { app ->
            LoginViewModel(createSavedStateHandle(), app.authRepository, app.connectionStore)
        },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val emailFocus = remember { FocusRequester() }
    val passwordFocus = remember { FocusRequester() }
    CollectEvents(viewModel.events) { event ->
        when (event) {
            LoginEvent.FocusEmail -> emailFocus.requestFocus()
            LoginEvent.FocusPassword -> passwordFocus.requestFocus()
        }
    }
    LaunchedEffect(Unit) { emailFocus.requestFocus() }
    val loading = state.isLoading
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier =
            Modifier
                .widthIn(max = LoginDialogWidth)
                .onPreviewKeyEvent { event ->
                    val esc = event.type == KeyEventType.KeyDown && event.key == Key.Escape
                    if (esc && !loading) onBack()
                    esc
                },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp)) {
            Text(
                stringResource(Res.string.login_sign_in),
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = LocalSerifFont.current,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(Res.string.settings_sign_in_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp, bottom = 16.dp),
            )
            LoginFields(
                state,
                viewModel::onEmailChange,
                viewModel::onPasswordChange,
                viewModel::signIn,
                emailFocus,
                passwordFocus,
            )
            // What the phone shows in a snackbar stays in the dialog until the next try.
            state.message?.let { message ->
                Text(
                    messageText(message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            FormProgress(loading, stringResource(Res.string.login_working), Modifier.padding(top = 16.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 16.dp)) {
                state.serverHost?.let { host ->
                    Text(
                        stringResource(Res.string.login_server, host),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = viewModel::changeServer, enabled = !loading) {
                    Text(stringResource(Res.string.login_change_server))
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) {
                TextButton(onClick = viewModel::signUp, enabled = !loading) {
                    Text(stringResource(Res.string.login_create_account))
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onBack, enabled = !loading) {
                    Text(stringResource(Res.string.notes_confirm_cancel))
                }
                Button(onClick = viewModel::signIn, enabled = !loading, modifier = Modifier.padding(start = 8.dp)) {
                    Text(stringResource(Res.string.login_sign_in))
                }
            }
        }
    }
}

/** As wide as the setup dialog's form with its padding. */
private val LoginDialogWidth = 528.dp

private val MIN_TITLE_SIZE = 24.sp
private val MAX_TITLE_SIZE = 45.sp

@Composable
private fun emailMessage(problem: EmailProblem): String =
    when (problem) {
        EmailProblem.Required -> stringResource(Res.string.error_field_required)
        EmailProblem.Invalid -> stringResource(Res.string.error_email_invalid)
    }

@Composable
private fun passwordMessage(problem: PasswordProblem): String =
    when (problem) {
        PasswordProblem.Required -> stringResource(Res.string.error_field_required)
    }

@Composable
private fun messageText(message: LoginMessage): String =
    when (message) {
        is LoginMessage.FromServer -> message.text
        LoginMessage.ServerUnreachable -> stringResource(Res.string.error_server_unreachable)
        LoginMessage.SecureConnectionProblem -> stringResource(Res.string.error_secure_connection)
        LoginMessage.ConnectionNotSetUp -> stringResource(Res.string.error_connection_not_set_up)
        LoginMessage.ConfirmEmail -> stringResource(Res.string.message_confirm_email)
        LoginMessage.Generic -> stringResource(Res.string.error_generic_try_again)
    }

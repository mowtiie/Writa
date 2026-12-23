package com.mowtiie.writa.feature.about

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mowtiie.writa.core.di.LocalAppContainer
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.Preference
import com.mowtiie.writa.core.ui.PreferenceGroup
import com.mowtiie.writa.core.ui.TextButton
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.about_author
import com.mowtiie.writa.shared.generated.resources.about_author_name
import com.mowtiie.writa.shared.generated.resources.about_close
import com.mowtiie.writa.shared.generated.resources.about_easter_egg
import com.mowtiie.writa.shared.generated.resources.about_license
import com.mowtiie.writa.shared.generated.resources.about_license_name
import com.mowtiie.writa.shared.generated.resources.about_license_unreadable
import com.mowtiie.writa.shared.generated.resources.about_privacy
import com.mowtiie.writa.shared.generated.resources.about_privacy_summary
import com.mowtiie.writa.shared.generated.resources.about_source_code
import com.mowtiie.writa.shared.generated.resources.about_source_code_summary
import com.mowtiie.writa.shared.generated.resources.about_support
import com.mowtiie.writa.shared.generated.resources.about_support_summary
import com.mowtiie.writa.shared.generated.resources.about_title
import com.mowtiie.writa.shared.generated.resources.about_version
import com.mowtiie.writa.shared.generated.resources.ic_author
import com.mowtiie.writa.shared.generated.resources.ic_donate
import com.mowtiie.writa.shared.generated.resources.ic_info
import com.mowtiie.writa.shared.generated.resources.ic_license
import com.mowtiie.writa.shared.generated.resources.ic_lock
import com.mowtiie.writa.shared.generated.resources.ic_source_code
import com.mowtiie.writa.shared.generated.resources.url_author
import com.mowtiie.writa.shared.generated.resources.url_privacy
import com.mowtiie.writa.shared.generated.resources.url_source_code
import com.mowtiie.writa.shared.generated.resources.url_support
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** What the user can do in the About group. */
class AboutActions(
    val onLicenseOpen: () -> Unit = {},
    val onLicenseClose: () -> Unit = {},
    val onVersionTap: () -> Unit = {},
    val onEasterEggShown: () -> Unit = {},
    val onOpenLink: (String) -> Unit = {},
)

/**
 * About Writa, as the last group of the settings (it used to be a page of its own in the navigation). The easter egg
 * shows in [snackbarHost], the settings' own.
 */
@Composable
fun AboutSection(
    snackbarHost: SnackbarHostState,
    viewModel: AboutViewModel = appViewModel { app -> AboutViewModel(app.assets) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val actions =
        remember(viewModel, uriHandler) {
            AboutActions(
                onLicenseOpen = viewModel::onLicenseOpen,
                onLicenseClose = viewModel::onLicenseClose,
                onVersionTap = viewModel::onVersionTap,
                onEasterEggShown = viewModel::onEasterEggShown,
                onOpenLink = uriHandler::openUri,
            )
        }
    AboutGroup(state, actions, versionName = LocalAppContainer.current.versionName, snackbarHost = snackbarHost)
}

/**
 * The About group: the licence (opened in a dialog), the privacy policy, the source code, support and the author
 * (opened in the browser),
 * and the version, which hides an easter egg for those who tap it enough.
 */
@Composable
fun AboutGroup(
    state: AboutUiState,
    actions: AboutActions,
    versionName: String,
    snackbarHost: SnackbarHostState,
) {
    val easterEgg = stringResource(Res.string.about_easter_egg)
    LaunchedEffect(state.easterEgg) {
        if (state.easterEgg) {
            snackbarHost.showSnackbar(easterEgg)
            actions.onEasterEggShown()
        }
    }

    val privacy = stringResource(Res.string.url_privacy)
    val sourceCode = stringResource(Res.string.url_source_code)
    val support = stringResource(Res.string.url_support)
    val author = stringResource(Res.string.url_author)
    PreferenceGroup(
        title = Res.string.about_title,
        items =
            listOf(
                Preference.Action(
                    title = stringResource(Res.string.about_license),
                    summary = stringResource(Res.string.about_license_name),
                    onClick = actions.onLicenseOpen,
                    icon = Res.drawable.ic_license,
                ),
                Preference.Action(
                    title = stringResource(Res.string.about_privacy),
                    summary = stringResource(Res.string.about_privacy_summary),
                    onClick = { actions.onOpenLink(privacy) },
                    icon = Res.drawable.ic_lock,
                ),
                Preference.Action(
                    title = stringResource(Res.string.about_source_code),
                    summary = stringResource(Res.string.about_source_code_summary),
                    onClick = { actions.onOpenLink(sourceCode) },
                    icon = Res.drawable.ic_source_code,
                ),
                Preference.Action(
                    title = stringResource(Res.string.about_support),
                    summary = stringResource(Res.string.about_support_summary),
                    onClick = { actions.onOpenLink(support) },
                    icon = Res.drawable.ic_donate,
                ),
                Preference.Action(
                    title = stringResource(Res.string.about_author),
                    summary = stringResource(Res.string.about_author_name),
                    onClick = { actions.onOpenLink(author) },
                    icon = Res.drawable.ic_author,
                ),
                Preference.Action(
                    title = stringResource(Res.string.about_version),
                    summary = versionName,
                    onClick = actions.onVersionTap,
                    icon = Res.drawable.ic_info,
                ),
            ),
    )

    when (val license = state.license) {
        LicenseState.Hidden -> {
            Unit
        }

        is LicenseState.Shown -> {
            LicenseDialog(license.text, actions.onLicenseClose)
        }

        LicenseState.Unreadable -> {
            LicenseDialog(
                stringResource(Res.string.about_license_unreadable),
                actions.onLicenseClose,
            )
        }
    }
}

@Composable
private fun LicenseDialog(
    text: String,
    onClose: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
        icon = { Icon(painterResource(Res.drawable.ic_license), contentDescription = null) },
        title = { Text(stringResource(Res.string.about_license)) },
        text = {
            val paragraphs = remember(text) { reflowLicense(text) }
            Text(paragraphs, modifier = Modifier.verticalScroll(rememberScrollState()))
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(Res.string.about_close)) } },
    )
}

/**
 * The license file is wrapped at about 70 characters and centres its headings with spaces, which a phone-width
 * dialog wraps a second time into ragged lines. Each paragraph becomes one line, so the dialog wraps it to its width.
 */
internal fun reflowLicense(text: String): String =
    text
        .replace("\r\n", "\n")
        .split(Regex("\n[ \t]*\n"))
        .map { paragraph ->
            paragraph
                .lines()
                .map(String::trim)
                .filter(String::isNotEmpty)
                .joinToString(" ")
        }.filter(String::isNotEmpty)
        .joinToString("\n\n")

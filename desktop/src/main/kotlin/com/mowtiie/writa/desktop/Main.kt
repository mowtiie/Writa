package com.mowtiie.writa.desktop

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mowtiie.writa.MainViewModel
import com.mowtiie.writa.core.di.LocalAppContainer
import com.mowtiie.writa.core.ui.markdown.LocalRenderMarkdown
import com.mowtiie.writa.core.ui.theme.WritaTheme
import com.mowtiie.writa.navigation.NavigationStyle
import com.mowtiie.writa.navigation.WritaNavHost
import kotlinx.coroutines.launch

fun main() {
    val container = DesktopContainer(DesktopDirs.data)
    container.applicationScope.launch { container.sessionStore.warmUp() }
    application {
        Window(
            onCloseRequest = {
                container.close()
                exitApplication()
            },
            title = "Writa",
            state = rememberWindowState(width = 1200.dp, height = 800.dp),
        ) {
            WritaWindowContent(container)
        }
    }
}

/** The same root as Android's `MainActivity`: settings and sign-in state, the theme, then the shared navigation. */
@Composable
internal fun WritaWindowContent(container: DesktopContainer) {
    val viewModel =
        viewModel { MainViewModel(container.connectionStore, container.sessionStore, container.settingsStore) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val current = settings ?: return

    // Windows has no battery saver theme switch for apps to follow; "Battery saver" reads as light.
    val darkTheme = current.theme.isDark(isSystemInDarkTheme(), batterySaver = false)
    WritaTheme(contrast = current.contrast, darkTheme = darkTheme, dynamicColor = current.dynamicColor) {
        CompositionLocalProvider(LocalAppContainer provides container) {
            CompositionLocalProvider(LocalRenderMarkdown provides current.renderMarkdown) {
                WritaNavHost(authState, style = NavigationStyle.Rail)
            }
        }
    }
}

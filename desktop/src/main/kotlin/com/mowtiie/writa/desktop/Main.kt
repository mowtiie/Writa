package com.mowtiie.writa.desktop

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mowtiie.writa.MainViewModel
import com.mowtiie.writa.core.di.LocalAppContainer
import com.mowtiie.writa.core.perf.Trace
import com.mowtiie.writa.core.ui.LocalDisplayPrefs
import com.mowtiie.writa.core.ui.LocalShortcuts
import com.mowtiie.writa.core.ui.OnShortcut
import com.mowtiie.writa.core.ui.Shortcut
import com.mowtiie.writa.core.ui.Shortcuts
import com.mowtiie.writa.core.ui.markdown.LocalRenderMarkdown
import com.mowtiie.writa.core.ui.theme.WritaTheme
import com.mowtiie.writa.navigation.NavigationStyle
import com.mowtiie.writa.navigation.WritaNavHost
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.app_name
import com.mowtiie.writa.shared.generated.resources.tray_new_note
import com.mowtiie.writa.shared.generated.resources.tray_open
import com.mowtiie.writa.shared.generated.resources.tray_quit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.stringResource
import java.awt.Window
import java.awt.image.BufferedImage
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

fun main(args: Array<String>) {
    if (TrainingRun.active) TrainingRun.prepare()
    StartupTrace.start()
    Trace.mark(StartupTrace.MAIN)
    val container = DesktopContainer(DesktopDirs.data)
    Trace.mark(StartupTrace.CONTAINER)
    // Started with Windows: kept in the tray when it is on, or minimized, rather than opened over what the user does.
    val background = WindowsStartAtLogin.BACKGROUND_ARG in args
    // Only a start in the background needs it before the window is made; the others don't wait for the disk.
    val trayAtStart =
        background &&
            runBlocking {
                container.settingsStore.settings
                    .first()
                    .keepInTray
            }
    if (TrainingRun.active) TrainingRun.seed(container)
    // The notes' classes, database and keys are got ready off this thread while the window is made.
    container.applicationScope.launch {
        container.noteRepository
        container.notebookRepository
        container.sessionStore.warmUp()
    }
    val services = BackgroundServices(container)
    val shortcuts = Shortcuts()
    // Where the window was last time, if that is still on a screen.
    val boundsStore = WindowBoundsStore(File(DesktopDirs.data, WINDOW_FILE))
    val saved = boundsStore.load()?.fittedTo(screenBounds())
    application {
        val state =
            rememberWindowState(
                placement = if (saved?.maximized == true) WindowPlacement.Maximized else WindowPlacement.Floating,
                isMinimized = background && !trayAtStart,
                position = saved?.let { WindowPosition(it.x.dp, it.y.dp) } ?: WindowPosition(Alignment.Center),
                size = saved?.let { DpSize(it.width.dp, it.height.dp) } ?: DpSize(1200.dp, 800.dp),
            )
        // The bounds the window last had while not maximized: what it goes back to when restored next time.
        var floating by remember { mutableStateOf(saved?.copy(maximized = false)) }
        LaunchedEffect(state) {
            val bounds = snapshotFlow { Triple(state.placement, state.position, state.size) }
            bounds.collect { (placement, position, size) ->
                if (placement == WindowPlacement.Floating && position is WindowPosition.Absolute) {
                    floating =
                        WindowBounds(
                            x = position.x.value.roundToInt(),
                            y = position.y.value.roundToInt(),
                            width = size.width.value.roundToInt(),
                            height = size.height.value.roundToInt(),
                            maximized = false,
                        )
                }
            }
        }
        val appIconPainter = remember { AppIcon.image(256)?.let(::painterOf) }
        val quit = {
            floating?.let { boundsStore.save(it.copy(maximized = state.placement == WindowPlacement.Maximized)) }
            container.close()
            exitApplication()
        }

        SideEffect { StartupTrace.quit = quit }

        // In the tray or minimized, the window may draw nothing for a long while.
        LaunchedEffect(Unit) {
            delay(SERVICES_LATEST_MS)
            services.start()
        }

        // The tray (a setting): while on, the X leaves Writa there, still syncing, until Quit in its menu.
        val keepInTray by remember { container.settingsStore.settings.map { it.keepInTray } }
            .collectAsState(initial = trayAtStart)
        var visible by remember { mutableStateOf(!(background && trayAtStart)) }
        // Turned off while the window is hidden: nothing would be left to bring it back from.
        LaunchedEffect(keepInTray) { if (!keepInTray) visible = true }
        var raise by remember { mutableIntStateOf(0) }
        val open: () -> Unit = {
            visible = true
            raise++
        }
        val trayPainter = remember { AppIcon.trayImage?.let(::painterOf) }
        if (keepInTray && trayPainter != null) {
            val appName = stringResource(Res.string.app_name)
            val openLabel = stringResource(Res.string.tray_open)
            val newNoteLabel = stringResource(Res.string.tray_new_note)
            val quitLabel = stringResource(Res.string.tray_quit)
            Tray(
                icon = trayPainter,
                tooltip = appName,
                // A double-click on the icon.
                onAction = open,
                menu = {
                    Item(openLabel, onClick = open)
                    Item(
                        newNoteLabel,
                        onClick = {
                            open()
                            shortcuts.dispatch(Shortcut.NewNote)
                        },
                    )
                    Separator()
                    Item(quitLabel, onClick = quit)
                },
            )
        }

        Window(
            // Keys that nothing focused took, such as Ctrl+N right after a note closed.
            onKeyEvent = { event -> Shortcut.of(event)?.let(shortcuts::dispatch) ?: false },
            onCloseRequest = { if (keepInTray) visible = false else quit() },
            visible = visible,
            // Always the app's name, whatever is open.
            title = stringResource(Res.string.app_name),
            state = state,
            icon = appIconPainter,
        ) {
            LaunchedEffect(Unit) {
                withFrameNanos {}
                Trace.mark(StartupTrace.FIRST_FRAME)
                services.start()
            }
            // Opened from the tray: restored if minimized, and in front of other windows.
            LaunchedEffect(raise) {
                if (raise > 0) {
                    state.isMinimized = false
                    window.toFront()
                    window.requestFocus()
                }
            }
            // Every size: Windows picks the nib for the title bar and the square for the taskbar and Alt+Tab.
            LaunchedEffect(Unit) { if (AppIcon.images.isNotEmpty()) window.iconImages = AppIcon.images }
            // Screen privacy: the window kept out of screenshots and recordings while the setting is on.
            val screenPrivacy by remember { container.settingsStore.settings.map { it.screenPrivacy } }
                .collectAsState(initial = false)
            LaunchedEffect(screenPrivacy) { ScreenPrivacy.apply(window, screenPrivacy) }
            // Each time the window comes to the front, the notes are brought up to date.
            val focused = LocalWindowInfo.current.isWindowFocused
            LaunchedEffect(focused) { if (focused) container.desktopSync.onWindowFocused() }
            WritaWindowContent(container, shortcuts, window)
        }
    }
}

/** Syncing, started once the window has drawn so it does not compete with it. */
private class BackgroundServices(
    private val container: DesktopContainer,
) {
    private val started = AtomicBoolean()

    fun start() {
        if (!started.compareAndSet(false, true)) return
        container.applicationScope.launch {
            container.reconnectSync.start()
            container.desktopSync.start()
        }
    }
}

private const val SERVICES_LATEST_MS = 3_000L

private fun painterOf(image: java.awt.Image): BitmapPainter? =
    (image as? BufferedImage)?.let { BitmapPainter(it.toComposeImageBitmap()) }

/** The window's size and place between launches, in the data folder. */
private const val WINDOW_FILE = "window.properties"

/** Runs the shortcut [event] is, if it is one of those handled at this point ([Shortcut.textFieldsFirst]). */
private fun dispatch(
    shortcuts: Shortcuts,
    event: KeyEvent,
    textFieldsFirst: Boolean,
): Boolean {
    val shortcut = Shortcut.of(event)?.takeIf { it.textFieldsFirst == textFieldsFirst } ?: return false
    return shortcuts.dispatch(shortcut)
}

/** The same root as Android's `MainActivity`: settings and sign-in state, the theme, then the shared navigation. */
@Composable
internal fun WritaWindowContent(
    container: DesktopContainer,
    shortcuts: Shortcuts = remember { Shortcuts() },
    /** The real window, whose title bar takes the app's colours; none in tests. */
    window: Window? = null,
) {
    val viewModel =
        viewModel { MainViewModel(container.connectionStore, container.sessionStore, container.settingsStore) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val current = settings ?: return

    // Windows has no battery saver theme switch for apps to follow; "Battery saver" reads as light.
    val darkTheme = current.theme.isDark(isSystemInDarkTheme(), batterySaver = false)
    WritaTheme(
        contrast = current.contrast,
        darkTheme = darkTheme,
        dynamicColor = current.dynamicColor,
        display = current.display,
    ) {
        // The title bar in the rail's colour, so the window's top runs into it; it follows the theme as it changes.
        if (window != null) {
            val colors = MaterialTheme.colorScheme
            LaunchedEffect(colors, darkTheme) {
                WindowChrome.apply(window, colors.surfaceContainer, colors.onSurface, colors.outlineVariant, darkTheme)
            }
        }
        CompositionLocalProvider(
            LocalAppContainer provides container,
            LocalShortcuts provides shortcuts,
        ) {
            CompositionLocalProvider(
                LocalRenderMarkdown provides current.renderMarkdown,
                LocalDisplayPrefs provides current.display,
            ) {
                // Most keys are seen before the focused field gets them, so Ctrl+S and Esc work while typing. Ctrl+A and
                // Delete go to a focused text field first, and come here only if it didn't use them.
                Box(
                    Modifier
                        .fillMaxSize()
                        .onPreviewKeyEvent { event -> dispatch(shortcuts, event, textFieldsFirst = false) }
                        .onKeyEvent { event -> dispatch(shortcuts, event, textFieldsFirst = true) },
                ) {
                    WritaNavHost(authState, style = NavigationStyle.Rail)
                }
                var showShortcuts by remember { mutableStateOf(false) }
                OnShortcut(Shortcut.ShowShortcuts) { showShortcuts = true }
                if (showShortcuts) ShortcutsDialog(onDismiss = { showShortcuts = false })
            }
        }
    }
}

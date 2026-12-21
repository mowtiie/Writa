package com.mowtiie.writa.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.allPluralStringResources
import com.mowtiie.writa.shared.generated.resources.allStringResources
import com.mowtiie.writa.shared.generated.resources.ic_pin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import java.io.File
import javax.imageio.ImageIO
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * The app's window content as `main` shows it, with the lifecycle and ViewModel owners a real window provides and an
 * offscreen test does not.
 */
@Composable
internal fun TestWindowContent(container: DesktopContainer) {
    val owner = remember { TestOwner() }
    DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
    // A list card's pin, loaded before a card needs it: first drawn inside one, offscreen, the UI thread can park on
    // the load for good, as it can for a string ([warmUpStrings]).
    painterResource(Res.drawable.ic_pin)
    CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalViewModelStoreOwner provides owner) {
        WritaWindowContent(container)
    }
}

/**
 * Runs the whole app offscreen in a window [width] × 800 dp, over a real container in [dir] that [seed] can fill
 * first, then [checks] once the notes show.
 *
 * The test drives the UI from its own thread; in the app that is Swing's event thread, which lifecycle and navigation
 * check for as the main thread. An unconfined Main makes the test thread count as it. Not the coroutine test
 * dispatcher: work queued on its scheduler would wait for the test thread, which is waiting for the UI thread.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
internal fun runApp(
    dir: File,
    width: Int,
    seed: suspend DesktopContainer.() -> Unit = {},
    checks: ComposeUiTest.() -> Unit,
) = runAppWith(dir, width, seed) { checks() }

/** [runApp], with the app's [DesktopContainer] at hand in [checks], to wait for what it stores. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
internal fun runAppWith(
    dir: File,
    width: Int,
    seed: suspend DesktopContainer.() -> Unit = {},
    /** For the whole UI part of the test; only the timings need more than the usual minute. */
    timeout: Duration = 1.minutes,
    checks: ComposeUiTest.(DesktopContainer) -> Unit,
) {
    Dispatchers.setMain(Dispatchers.Unconfined)
    val container = DesktopContainer(dir)
    try {
        kotlinx.coroutines.runBlocking {
            warmUpStrings()
            container.seed()
        }
        runDesktopComposeUiTest(width = width, height = 800, testTimeout = timeout) {
            setContent { TestWindowContent(container) }
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { onAllNodesWithText("Notes").fetchSemanticsNodes().isNotEmpty() }
            waitForIdle()
            checks(container)
        }
    } finally {
        container.close()
        Dispatchers.resetMain()
    }
}

/** Saves the topmost root (a dialog is a root of its own) to `desktop/build/screenshots/[name].png`. */
@OptIn(ExperimentalTestApi::class)
internal fun SemanticsNodeInteractionsProvider.screenshot(name: String) {
    val dir = File("build/screenshots").also { it.mkdirs() }
    val root = onAllNodes(isRoot()).onLast()
    ImageIO.write(root.captureToImage().toAwtImage(), "png", File(dir, "$name.png"))
}

internal const val UI_TIMEOUT_MS = 10_000L

/**
 * Loads every string once before the UI starts. Offscreen, the UI thread can otherwise park in `stringResource`
 * waiting for a first load that never finishes while the test thread waits for the UI thread (the real app's window
 * does not do this: checked with notes on screen).
 */
internal suspend fun warmUpStrings() {
    Res.allStringResources.values.forEach { getString(it) }
    Res.allPluralStringResources.values.forEach { getPluralString(it, 1) }
}

private class TestOwner :
    LifecycleOwner,
    ViewModelStoreOwner {
    override val lifecycle = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
    override val viewModelStore = ViewModelStore()
}

/**
 * Waits for the note titled [title] and shows it in Write. Notes open in Preview; until the title field shows this
 * note, Write is clicked again, since the note before may still be on show for a moment.
 */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.toWrite(title: String) {
    waitUntil("$title opens in Write", UI_TIMEOUT_MS) {
        val field =
            runCatching {
                onNodeWithContentDescription("Title")
                    .fetchSemanticsNode()
                    .config[SemanticsProperties.EditableText]
                    .text
            }.getOrNull()
        if (field != title) {
            runCatching { onAllNodesWithText("Write").onFirst().performClick() }
        }
        field == title
    }
}

/** Shows the open note's text to type in: notes open in Preview, so tests that write switch to Write first. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.toWrite() {
    waitUntil("the Write button shows", UI_TIMEOUT_MS) {
        onAllNodesWithText("Write").fetchSemanticsNodes().isNotEmpty()
    }
    onAllNodesWithText("Write").onFirst().performClick()
    waitUntil("the note's text shows", UI_TIMEOUT_MS) {
        onAllNodesWithContentDescription("Content").fetchSemanticsNodes().isNotEmpty()
    }
}

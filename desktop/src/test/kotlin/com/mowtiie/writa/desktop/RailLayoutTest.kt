package com.mowtiie.writa.desktop

import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import javax.imageio.ImageIO

/**
 * The desktop's navigation at the three window widths, rendered offscreen with the real container. Screenshots go to
 * `desktop/build/screenshots` for a look.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class RailLayoutTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun setUp() {
        assumeTrue(System.getProperty("os.name").startsWith("Windows"))
        // The test drives the UI from its own thread; in the app that is Swing's event thread, which lifecycle and
        // navigation check for as the main thread. An unconfined Main makes the test thread count as it.
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun wideWindowsShowTheRailWithLabels() =
        app(width = 1400) {
            onNodeWithText("Archive").assertIsDisplayed()
            assertEquals(0, onAllNodesWithContentDescription("Open navigation").fetchSemanticsNodes().size)
            screenshot("rail-expanded")
        }

    @Test
    fun mediumWindowsShowTheRailAsIcons() =
        app(width = 1000) {
            onNodeWithContentDescription("Archive").assertIsDisplayed()
            assertEquals(0, onAllNodesWithText("Archive").fetchSemanticsNodes().size)
            assertEquals(0, onAllNodesWithContentDescription("Open navigation").fetchSemanticsNodes().size)
            screenshot("rail-collapsed")
        }

    @Test
    fun narrowWindowsOpenTheRailFromTheMenuButton() =
        app(width = 700) {
            assertEquals(0, onAllNodesWithContentDescription("Archive").fetchSemanticsNodes().size)
            screenshot("rail-hidden")

            onNodeWithContentDescription("Open navigation").performClick()
            waitUntil(timeoutMillis = TIMEOUT_MS) { onAllNodesWithText("Archive").fetchSemanticsNodes().isNotEmpty() }
            screenshot("rail-modal")

            onNodeWithText("Archive").performClick()
            waitUntil(timeoutMillis = TIMEOUT_MS) { onAllNodesWithText("Archive").fetchSemanticsNodes().size == 1 }
            onNodeWithText("Archive").assertIsDisplayed() // the archive's title, the rail gone
        }

    private fun app(
        width: Int,
        checks: androidx.compose.ui.test.ComposeUiTest.() -> Unit,
    ) {
        val container = DesktopContainer(folder.root)
        try {
            runDesktopComposeUiTest(width = width, height = 800) {
                setContent { TestWindowContent(container) }
                waitUntil(timeoutMillis = TIMEOUT_MS) { onAllNodesWithText("Notes").fetchSemanticsNodes().isNotEmpty() }
                waitForIdle()
                checks()
            }
        } finally {
            container.close()
        }
    }

    private fun SemanticsNodeInteractionsProvider.screenshot(name: String) {
        val dir = File("build/screenshots").also { it.mkdirs() }
        // A dialog (the modal rail) is a root of its own, on top: capture the topmost.
        val root = onAllNodes(isRoot()).onLast()
        ImageIO.write(root.captureToImage().toAwtImage(), "png", File(dir, "$name.png"))
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}

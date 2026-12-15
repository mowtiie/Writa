package com.mowtiie.writa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.math.abs

/** The sidebar's edge: dragged, it sets the width, which is kept and stays within its limits. */
@OptIn(ExperimentalTestApi::class)
class SidebarTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun draggingTheEdgeWidensTheSidebarAndTheWidthIsKept() {
        var before = 0.dp
        runAppWith(folder.root, width = 1400, seed = {}) { container ->
            before = edgeX()
            grip().performTouchInput { swipeRight(startX = centerX, endX = centerX + 60f) }
            waitForIdle()
            assertNear(before + 60.dp, edgeX())
            screenshot("sidebar-wide")
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
                runBlocking {
                    container.settingsStore.settings
                        .first()
                        .sidebarWidth
                } == 300
            }
        }
        // The next launch keeps it.
        runApp(folder.root, width = 1400) { assertNear(before + 60.dp, edgeX()) }
    }

    @Test
    fun theSidebarStaysBetweenItsNarrowestAndWidest() =
        runApp(folder.root, width = 1400) {
            val standard = edgeX()

            grip().performTouchInput { swipeLeft(startX = centerX, endX = centerX - 300f) }
            waitForIdle()
            assertNear(standard - 40.dp, edgeX()) // 240 → 200

            grip().performTouchInput { swipeRight(startX = centerX, endX = centerX + 600f) }
            waitForIdle()
            assertNear(standard + 120.dp, edgeX()) // → 360
        }

    @Test
    fun arrowKeysWidenTheSidebarFromItsEdge() =
        runApp(folder.root, width = 1400) {
            val standard = edgeX()
            grip().requestFocus()
            grip().performKeyInput { pressKey(Key.DirectionRight) }
            waitForIdle()
            assertNear(standard + 16.dp, edgeX())
        }

    private fun ComposeUiTest.grip() = onNodeWithContentDescription("Sidebar width")

    /** The sidebar's right edge: the middle of its grip. */
    private fun ComposeUiTest.edgeX(): Dp {
        val bounds = grip().getBoundsInRoot()
        return (bounds.left + bounds.right) / 2
    }

    private fun assertNear(
        expected: Dp,
        actual: Dp,
    ) = assertTrue("the edge is at $actual, not near $expected", abs((expected - actual).value) < 3f)
}

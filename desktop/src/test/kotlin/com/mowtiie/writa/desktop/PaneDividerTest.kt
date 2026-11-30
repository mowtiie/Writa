package com.mowtiie.writa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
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

/** The divider between the list and the note: dragged, keyed or double-clicked, and kept across launches. */
@OptIn(ExperimentalTestApi::class)
class PaneDividerTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun draggingTheDividerWidensTheListAndTheWidthIsKept() {
        var before = 0.dp
        runAppWith(folder.root, width = 1400, seed = { seed() }) { container ->
            before = dividerX()
            grip().performTouchInput { swipeRight(startX = centerX, endX = centerX + 100f) }
            waitForIdle()
            assertNear(before + 100.dp, dividerX())
            screenshot("pane-divider-wide")
            // Stored before the app closes.
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
                runBlocking {
                    container.settingsStore.settings
                        .first()
                        .listPaneWidth
                } == 460
            }
        }
        // The next launch keeps it.
        app { assertNear(before + 100.dp, dividerX()) }
    }

    @Test
    fun theListStaysBetweenItsNarrowestAndWidest() =
        app {
            val standard = dividerX()

            grip().performTouchInput { swipeLeft(startX = centerX, endX = centerX - 400f) }
            waitForIdle()
            assertNear(standard - 80.dp, dividerX()) // 360 → 280

            grip().performTouchInput { swipeRight(startX = centerX, endX = centerX + 800f) }
            waitForIdle()
            assertNear(standard + 200.dp, dividerX()) // → 560
        }

    @Test
    fun arrowKeysNarrowAndWidenTheListAndADoubleClickSetsItBack() =
        app {
            val standard = dividerX()
            grip().requestFocus()

            grip().performKeyInput { pressKey(Key.DirectionRight) }
            waitForIdle()
            assertNear(standard + 16.dp, dividerX())
            grip().performKeyInput { pressKey(Key.DirectionRight) }
            waitForIdle()
            assertNear(standard + 32.dp, dividerX())

            grip().performKeyInput { pressKey(Key.DirectionLeft) }
            waitForIdle()
            assertNear(standard + 16.dp, dividerX())

            grip().performMouseInput { doubleClick() }
            waitForIdle()
            assertNear(standard, dividerX())
        }

    private fun ComposeUiTest.grip() = onNodeWithContentDescription("List width")

    /** The divider's line: the middle of its grip. */
    private fun ComposeUiTest.dividerX(): Dp {
        val bounds = grip().getBoundsInRoot()
        return (bounds.left + bounds.right) / 2
    }

    private fun assertNear(
        expected: Dp,
        actual: Dp,
    ) = assertTrue("the divider is at $actual, not near $expected", abs((expected - actual).value) < 3f)

    private fun app(checks: ComposeUiTest.() -> Unit) =
        runApp(
            folder.root,
            width = 1400,
            seed = { seed() },
            checks = checks,
        )

    private suspend fun DesktopContainer.seed() {
        noteRepository.create("Groceries", "Milk, eggs", emptyList(), pinned = false)
    }
}

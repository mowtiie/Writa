package com.mowtiie.writa.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * The desktop's navigation at the three window widths, rendered offscreen with the real container. Screenshots go to
 * `desktop/build/screenshots` for a look.
 */
@OptIn(ExperimentalTestApi::class)
class RailLayoutTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun wideWindowsShowTheRailWithLabels() =
        app(width = 1400) {
            onNodeWithText("Archive").assertIsDisplayed()
            assertEquals(0, onAllNodesWithContentDescription("Open navigation").fetchSemanticsNodes().size)
            // No + to tap on the desktop: the empty list says where New note is.
            onNodeWithText("No notes yet. Click New note or press Ctrl+N to add one").assertIsDisplayed()
            // No wordmark: the window's title names the app.
            assertEquals(0, onAllNodesWithText("Writa").fetchSemanticsNodes().size)
            screenshot("rail-expanded")
        }

    @Test
    fun settingsComesRightAfterTrash() =
        app(width = 1400) {
            val trash = onNodeWithText("Trash").getBoundsInRoot()
            val settings = onNodeWithText("Settings").getBoundsInRoot()
            // The next item down, not pinned to the rail's foot.
            assertTrue("Settings is at ${settings.top}, Trash at ${trash.top}", settings.top > trash.top)
            assertTrue("Settings is ${settings.top - trash.bottom} under Trash", settings.top - trash.bottom < 80.dp)
        }

    @Test
    fun wideWindowsCanKeepTheRailToIconsAndRememberIt() {
        app(width = 1400) {
            onNodeWithContentDescription("Collapse navigation").performClick()
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
                onAllNodesWithContentDescription("Expand navigation").fetchSemanticsNodes().isNotEmpty()
            }
            // Icons with small labels, and no overlay rail to open: ≡ brings the labels back in place.
            onNodeWithText("Archive").assertIsDisplayed()
            assertEquals(0, onAllNodesWithContentDescription("Open navigation").fetchSemanticsNodes().size)
            screenshot("rail-wide-collapsed")
        }
        // The next launch keeps it collapsed; ≡ expands it again.
        app(width = 1400) {
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
                onAllNodesWithContentDescription("Expand navigation").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithContentDescription("Expand navigation").performClick()
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
                onAllNodesWithContentDescription("Collapse navigation").fetchSemanticsNodes().isNotEmpty()
            }
        }
    }

    @Test
    fun mediumWindowsShowTheRailAsIconsWithLabelsAndAMenuButton() =
        app(width = 1000) {
            onNodeWithText("Archive").assertIsDisplayed() // the small label under the icon (frame 06)
            screenshot("rail-collapsed")

            // ≡ at the top of the rail opens the expanded rail over the screen.
            onNodeWithContentDescription("Open navigation").performClick()
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { onAllNodesWithText("Archive").fetchSemanticsNodes().size == 2 }
            screenshot("rail-collapsed-open")

            // ≡ at the overlay's top closes it again.
            onNodeWithContentDescription("Close navigation").performClick()
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { onAllNodesWithText("Archive").fetchSemanticsNodes().size == 1 }
        }

    @Test
    fun narrowWindowsOpenTheRailFromTheMenuButton() =
        app(width = 700) {
            assertEquals(0, onAllNodesWithContentDescription("Archive").fetchSemanticsNodes().size)
            screenshot("rail-hidden")

            onNodeWithContentDescription("Open navigation").performClick()
            waitUntil(
                timeoutMillis = UI_TIMEOUT_MS,
            ) { onAllNodesWithText("Archive").fetchSemanticsNodes().isNotEmpty() }
            screenshot("rail-modal")

            onNodeWithText("Archive").performClick()
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) { onAllNodesWithText("Archive").fetchSemanticsNodes().size == 1 }
            onNodeWithText("Archive").assertIsDisplayed() // the archive's title, the rail gone
        }

    private fun app(
        width: Int,
        checks: ComposeUiTest.() -> Unit,
    ) = runApp(folder.root, width, checks = checks)
}

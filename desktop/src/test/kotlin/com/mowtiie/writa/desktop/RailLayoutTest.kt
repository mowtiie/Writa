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
    fun settingsComesRightAfterTags() =
        app(width = 1400) {
            val tags = onNodeWithText("Tags").getBoundsInRoot()
            val settings = onNodeWithText("Settings").getBoundsInRoot()
            // The next item down, not pinned to the rail's foot.
            assertTrue("Settings is at ${settings.top}, Tags at ${tags.top}", settings.top > tags.top)
            assertTrue("Settings is ${settings.top - tags.bottom} under Tags", settings.top - tags.bottom < 80.dp)
        }

    @Test
    fun wideWindowsCanHideTheSidebarAndRememberIt() {
        app(width = 1400) {
            onNodeWithContentDescription("Collapse navigation").performClick()
            // Hidden: the places are gone and ☰ is on the screen to open it over them.
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
                onAllNodesWithContentDescription("Open navigation").fetchSemanticsNodes().isNotEmpty()
            }
            assertEquals(0, onAllNodesWithText("Archive").fetchSemanticsNodes().size)
            screenshot("sidebar-hidden")
        }
        // The next launch keeps it hidden; ☰ opens it over the screen, and its header keeps it open again.
        app(width = 1400) {
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
                onAllNodesWithContentDescription("Open navigation").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithContentDescription("Open navigation").performClick()
            waitUntil(
                timeoutMillis = UI_TIMEOUT_MS,
            ) { onAllNodesWithText("Archive").fetchSemanticsNodes().isNotEmpty() }
            onNodeWithContentDescription("Keep navigation open").performClick()
            waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
                onAllNodesWithContentDescription("Collapse navigation").fetchSemanticsNodes().isNotEmpty()
            }
            assertEquals(0, onAllNodesWithContentDescription("Open navigation").fetchSemanticsNodes().size)
        }
    }

    @Test
    fun windowsFrom840KeepTheSidebarBesideTheScreens() =
        app(width = 900) {
            onNodeWithText("Archive").assertIsDisplayed()
            assertEquals(0, onAllNodesWithContentDescription("Open navigation").fetchSemanticsNodes().size)
            screenshot("sidebar-900")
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

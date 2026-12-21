package com.mowtiie.writa.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The desktop's settings: the categories in a list, each saying what it is set to, and the chosen one's page beside. */
@OptIn(ExperimentalTestApi::class)
class SettingsPanesTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun theListSaysWhatEachCategoryIsSetTo() =
        runApp(folder.root, width = 1400) {
            openSettings()

            onNodeWithText("System default · Low contrast").assertIsDisplayed()
            onNodeWithText("Shown formatted · opens in Preview").assertIsDisplayed()
            onNodeWithText("Screenshots allowed").assertIsDisplayed()
            onNodeWithText("Closes with the window").assertIsDisplayed()
            onNodeWithText("Not connected").assertIsDisplayed()
        }

    @Test
    fun appearanceIsOpenFirstBesideTheListAndAnotherCategoryReplacesIt() =
        runApp(folder.root, width = 1400) {
            openSettings()

            // The first page is open without a choice: its rows, under its name (not under a group heading as well).
            onNodeWithText("Theme").assertIsDisplayed()
            assertEquals(2, onAllNodesWithText("Appearance").fetchSemanticsNodes().size)

            onAllNodesWithText("Backup & restore").onFirst().performClick()
            waitUntil(
                "the backup page",
                UI_TIMEOUT_MS,
            ) { onAllNodesWithText("Import").fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText("Export").assertIsDisplayed()
            assertEquals(0, onAllNodesWithText("Theme").fetchSemanticsNodes().size)
            // The name once in the list and once as the page's title: the group's heading is not a third.
            assertEquals(2, onAllNodesWithText("Backup & restore").fetchSemanticsNodes().size)
        }

    @Test
    fun aNarrowWindowShowsTheListFirstAndAPageWithBack() =
        runApp(folder.root, width = 640) {
            onNodeWithContentDescription("Open navigation").performClick()
            waitUntil("the drawer", UI_TIMEOUT_MS) { onAllNodesWithText("Settings").fetchSemanticsNodes().isNotEmpty() }
            openSettings()

            // The list, and no page yet.
            assertEquals(0, onAllNodesWithText("Theme").fetchSemanticsNodes().size)
            onAllNodesWithText("Appearance").onLast().performClick()
            waitUntil("the page", UI_TIMEOUT_MS) { onAllNodesWithText("Theme").fetchSemanticsNodes().isNotEmpty() }

            onNodeWithContentDescription("Navigate up").performClick()
            waitUntil("the list again", UI_TIMEOUT_MS) { onAllNodesWithText("Theme").fetchSemanticsNodes().isEmpty() }
            onNodeWithText("Shown formatted · opens in Preview").assertIsDisplayed()
        }

    private fun ComposeUiTest.openSettings() {
        onAllNodesWithText("Settings").onFirst().performClick()
        waitUntil("the settings", UI_TIMEOUT_MS) { onAllNodesWithText("Appearance").fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()
    }
}

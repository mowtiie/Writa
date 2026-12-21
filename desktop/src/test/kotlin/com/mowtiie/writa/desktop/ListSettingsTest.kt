package com.mowtiie.writa.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mowtiie.writa.core.ui.DisplayPrefs
import com.mowtiie.writa.core.ui.PreviewLines
import com.mowtiie.writa.core.ui.StartScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The Lists settings: each choice changes what the lists show. */
@OptIn(ExperimentalTestApi::class)
class ListSettingsTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun asItComesTheCardsShowTheirTextDatesAndHeadings() =
        app(DisplayPrefs()) {
            awaitText("Pinned")
            onNodeWithText("Unpinned").assertIsDisplayed()
            onNodeWithText("Milk, eggs").assertIsDisplayed()
            assertTrue(count("#home", substring = true) > 0)
            screenshot("lists-default")
        }

    @Test
    fun theChoicesTakeThingsOffTheCards() =
        app(
            DisplayPrefs(
                previewLines = PreviewLines.None,
                cardDate = false,
                cardMeta = false,
                sectionHeadings = false,
                tagFilter = false,
            ),
        ) {
            awaitText("Groceries")
            assertEquals(0, count("Milk, eggs"))
            assertEquals(0, count("Pinned"))
            assertEquals(0, count("Unpinned"))
            // Neither above the card's title nor in the filter row.
            assertEquals(0, count("#home", substring = true))
            screenshot("lists-bare")
        }

    @Test
    fun writaOpensOnTheChosenPlace() =
        app(DisplayPrefs(startScreen = StartScreen.Tags)) {
            // The Tags screen's own button, without a click to get there.
            waitUntil("the tags show", UI_TIMEOUT_MS) {
                onAllNodesWithContentDescription("New tag").fetchSemanticsNodes().isNotEmpty()
            }
        }

    @Test
    fun aChoiceMadeInSettingsIsKept() =
        runAppWith(folder.root, width = 1400, seed = { seedNotes() }) { container ->
            onAllNodesWithText("Settings").onFirst().performClick()
            awaitText("Appearance")
            onAllNodesWithText("Lists").onLast().performClick()
            awaitText("Note counts")
            screenshot("lists-settings")

            onNodeWithText("Note counts").performClick()

            waitUntil("stored", UI_TIMEOUT_MS) {
                runBlocking {
                    !container.settingsStore.settings
                        .first()
                        .display.counts
                }
            }
            awaitText("2-line preview · counts off")
        }

    private suspend fun DesktopContainer.seedNotes() {
        val pinned = noteRepository.create("Plans", "Trip to Lisbon", listOf("travel"), pinned = true)
        noteRepository.create("Groceries", "Milk, eggs", listOf("home"), pinned = false)
        check(pinned.pinned)
    }

    private fun app(
        display: DisplayPrefs,
        checks: ComposeUiTest.() -> Unit,
    ) = runApp(
        folder.root,
        width = 1400,
        seed = {
            settingsStore.setDisplay(display)
            seedNotes()
        },
        checks = checks,
    )

    private fun ComposeUiTest.count(
        text: String,
        substring: Boolean = false,
    ) = onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().size

    private fun ComposeUiTest.awaitText(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
}

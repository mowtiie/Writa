package com.mowtiie.writa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import com.mowtiie.writa.core.datastore.Theme
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * The main window in both themes, for a look at how the panes separate (`desktop/build/screenshots/look-*`): a note
 * open beside the list, the search, a selection, and the medium window. Nothing is asserted beyond them showing.
 */
@OptIn(ExperimentalTestApi::class)
class LookTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun dark() = shots(Theme.Dark, "dark")

    @Test
    fun light() = shots(Theme.Light, "light")

    private fun shots(
        theme: Theme,
        name: String,
    ) {
        app(theme, width = 1400) {
            openNote("Trip to Lisbon")
            screenshot("look-$name-wide")

            onNodeWithContentDescription("Search notes").performTextInput("trip")
            waitUntil("search", UI_TIMEOUT_MS) {
                onAllNodesWithContentDescription("Clear search").fetchSemanticsNodes().isNotEmpty()
            }
            screenshot("look-$name-search")
            onNodeWithContentDescription("Clear search").performClick()
            onNodeWithContentDescription("Search notes").performKeyInput { pressKey(Key.Escape) }

            onAllNodes(isRoot()).onFirst().performKeyInput { keyDown(Key.CtrlLeft) }
            onAllNodesWithText("Groceries").onLast().performMouseInput { click() }
            onAllNodesWithText("Garden ideas").onLast().performMouseInput { click() }
            onAllNodes(isRoot()).onFirst().performKeyInput { keyUp(Key.CtrlLeft) }
            waitForIdle()
            screenshot("look-$name-selection")
        }
        app(theme, width = 1000) {
            openNote("Trip to Lisbon")
            screenshot("look-$name-medium")
        }
    }

    private fun ComposeUiTest.openNote(title: String) {
        onAllNodesWithText(title).onLast().performClick()
        waitUntil("$title opens", UI_TIMEOUT_MS) {
            try {
                onNodeWithContentDescription("Title").assertTextContains(title)
                true
            } catch (_: AssertionError) {
                false
            }
        }
    }

    private fun app(
        theme: Theme,
        width: Int,
        checks: ComposeUiTest.() -> Unit,
    ) = runApp(
        folder.newFolder(),
        width = width,
        seed = {
            settingsStore.setTheme(theme)
            noteRepository.create("Groceries", "Oat milk, lemons, rice, coffee beans", emptyList(), pinned = false)
            noteRepository.create("Garden ideas", "Raised bed by the fence.", emptyList(), pinned = false)
            noteRepository.create("Reading list", "The Overstory · Piranesi", listOf("books"), pinned = true)
            noteRepository.create(
                "Trip to Lisbon",
                "Flights booked for **May 12**.\n\n## Still to do\n- [x] Book the flat\n- [ ] Tram 28 tickets",
                listOf("travel", "2027"),
                pinned = false,
            )
        },
        checks = checks,
    )
}

package com.mowtiie.writa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The desktop's settings, the server setup and sign-in, through the shared screens. */
@OptIn(ExperimentalTestApi::class)
class SettingsAndAccountTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun aboutIsTheLastGroupOfTheSettingsNotAPlaceInTheRail() =
        app {
            assertEquals(0, onAllNodesWithText("About").fetchSemanticsNodes().size)

            openSettings()
            choose("About")

            onNodeWithText("Source code").performScrollTo().assertIsDisplayed()
            onNodeWithText("3.0.0").performScrollTo().assertIsDisplayed() // the version
            screenshot("settings-about")
        }

    @Test
    fun theThemeCanBeChosen() =
        app {
            openSettings()

            onNodeWithText("Theme").performClick()
            awaitText("Dark")
            // Windows tells apps of no battery saver, so there is nothing for that choice to follow.
            assertEquals(0, onAllNodesWithText("Battery saver").fetchSemanticsNodes().size)
            onAllNodesWithText("Light").onLast().performClick()

            waitUntil("the theme reads Light", UI_TIMEOUT_MS) {
                onAllNodesWithText("Light").fetchSemanticsNodes().size == 1 // the row's value, the dialog gone
            }
            screenshot("settings")

            // A column of readable width in the middle of the window, not the window's whole width.
            val row = onNodeWithText("Theme").getBoundsInRoot()
            assertTrue("the row is ${row.width} wide", row.width <= 720.dp)
            assertTrue("the row starts at ${row.left}", row.left > 300.dp)
        }

    @Test
    fun turningMarkdownOffShowsNotesAsPlainText() =
        app {
            openSettings()
            choose("Editor")
            onNodeWithText("Render Markdown").performScrollTo().performClick()
            waitForIdle()

            onAllNodesWithText("Notes").onFirst().performClick()
            onAllNodesWithText("Groceries").onLast().performClick()

            awaitText("Saved") // the note is open
            assertEquals(0, onAllNodesWithText("Split").fetchSemanticsNodes().size) // nothing to preview
            assertEquals(0, onAllNodesWithContentDescription("Bold").fetchSemanticsNodes().size) // nor to format
        }

    @Test
    fun theServerSetupChecksWhatIsTyped() =
        app {
            openSettings()
            choose("Sync")
            onNodeWithText("Connect a server").performScrollTo().performClick()
            // A centred dialog on the desktop (frame 04), not the phone's sheet.
            awaitText("Find both in your Supabase dashboard: Project Settings › API keys.")
            assertEquals(0, onAllNodesWithText("Server Setup").fetchSemanticsNodes().size)

            onAllNodesWithText("Server URL").onFirst().performTextReplacement("http://example.com")
            onAllNodesWithText("Publishable key").onFirst().performTextReplacement("sb_publishable_test")
            onNodeWithText("Connect").performClick()

            awaitText("URL must start with https://")
            screenshot("setup")

            onNodeWithText("Cancel").performClick()
            waitUntil("the dialog closes", UI_TIMEOUT_MS) {
                onAllNodesWithText("Find both in your Supabase dashboard: Project Settings › API keys.")
                    .fetchSemanticsNodes()
                    .isEmpty()
            }
        }

    @Test
    fun signInIsADialogOverTheSettingsThatChecksTheEmail() =
        app(connected = true) {
            openSettings()
            choose("Sync")
            onAllNodesWithText("Sign in").onFirst().performScrollTo().performClick()
            awaitText("Email")

            // A dialog over the settings, the rail still there.
            onNodeWithText("Appearance").assertExists()
            onNodeWithText("Archive").assertIsDisplayed()

            onAllNodesWithText("Email").onLast().performTextReplacement("nope")
            onAllNodesWithText("Password").onLast().performTextReplacement("secret123")
            onAllNodesWithText("Sign in").onLast().performClick()

            awaitText("Enter a valid email address")
            screenshot("login")

            onNodeWithText("Cancel").performClick()
            waitUntil(
                "the dialog closes",
                UI_TIMEOUT_MS,
            ) { onAllNodesWithText("Email").fetchSemanticsNodes().isEmpty() }
        }

    @Test
    fun escClosesTheSignInDialog() =
        app(connected = true) {
            openSettings()
            choose("Sync")
            onAllNodesWithText("Sign in").onFirst().performScrollTo().performClick()
            awaitText("Email")

            onAllNodes(isRoot()).onLast().performKeyInput { pressKey(Key.Escape) }

            waitUntil(
                "the dialog closes",
                UI_TIMEOUT_MS,
            ) { onAllNodesWithText("Email").fetchSemanticsNodes().isEmpty() }
        }

    @Test
    fun theTrayIsTurnedOnInTheDesktopGroup() =
        runAppWith(folder.root, width = 1400) { container ->
            openSettings()
            choose("Desktop")
            // The category's row in the list, and its name as the page's title.
            assertEquals(2, onAllNodesWithText("Desktop").fetchSemanticsNodes().size)
            onNodeWithText("Keep running in the tray").performScrollTo().assertIsOff()

            onNodeWithText("Keep running in the tray").performClick()

            waitUntil("stored", UI_TIMEOUT_MS) {
                kotlinx.coroutines.runBlocking {
                    container.settingsStore.settings
                        .first()
                        .keepInTray
                }
            }
            onNodeWithText("Keep running in the tray").assertIsOn()
            // A development run has no Writa.exe to start: the row says so and can't be changed.
            onNodeWithText("Start with Windows").performScrollTo().assertIsOff()
            onNodeWithText("Available in the installed app").assertIsDisplayed()
            onNode(hasText("Start with Windows") and isEnabled()).assertDoesNotExist()
            screenshot("settings-desktop")
        }

    private fun ComposeUiTest.openSettings() {
        onNodeWithText("Settings").performClick()
        awaitText("Appearance")
    }

    /** Opens a category of the settings: its row in the list beside the page (the last of that name; Notes is in the rail too). */
    private fun ComposeUiTest.choose(category: String) {
        onAllNodesWithText(category).onLast().performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.awaitText(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    @Suppress("unused")
    private fun ComposeUiTest.count(description: String) =
        onAllNodesWithContentDescription(description).fetchSemanticsNodes().size

    private fun app(
        connected: Boolean = false,
        checks: ComposeUiTest.() -> Unit,
    ) = runApp(
        folder.root,
        width = 1400,
        seed = {
            noteRepository.create("Groceries", "**Milk**, eggs", emptyList(), pinned = false)
            if (connected) connectionStore.save("https://example.supabase.co", "sb_publishable_test")
        },
        checks = checks,
    )
}

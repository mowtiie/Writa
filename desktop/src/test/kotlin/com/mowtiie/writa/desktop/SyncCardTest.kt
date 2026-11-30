package com.mowtiie.writa.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The sync card at the foot of the desktop's rail, under Settings. */
@OptIn(ExperimentalTestApi::class)
class SyncCardTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun withoutAServerTheCardSaysTheNotesStayHere() =
        app(width = 1400) {
            onNodeWithText("On this computer only").assertIsDisplayed()
            onNodeWithText("Connect a server to sync").assertIsDisplayed()
            screenshot("sync-card-local")
        }

    @Test
    fun withAServerButNobodySignedInItSaysSo() =
        app(width = 1400, connected = true) {
            onNodeWithText("Not signed in").assertIsDisplayed()
            onNodeWithText("Sign in to sync").assertIsDisplayed()
        }

    @Test
    fun theIconOnlyRailShowsAWordUnderTheIcon() =
        app(width = 1000) {
            onNodeWithText("Local").assertIsDisplayed()
            screenshot("sync-card-collapsed")
        }

    @Test
    fun theCardOpensTheSettings() =
        app(width = 1400) {
            onNodeWithText("On this computer only").performClick()

            waitUntil("the settings open", UI_TIMEOUT_MS) {
                onAllNodesWithText("Appearance").fetchSemanticsNodes().isNotEmpty()
            }
        }

    private fun app(
        width: Int,
        connected: Boolean = false,
        checks: ComposeUiTest.() -> Unit,
    ) = runApp(
        folder.root,
        width = width,
        seed = { if (connected) connectionStore.save("https://example.supabase.co", "sb_publishable_test") },
        checks = checks,
    )
}

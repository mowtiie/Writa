package com.mowtiie.writa.desktop

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.mowtiie.writa.core.ui.theme.WritaTheme
import com.mowtiie.writa.navigation.SyncCard
import com.mowtiie.writa.navigation.SyncStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Instant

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
    fun signedInTheCardSaysWhenWithoutTheEmailAndAClickSyncs() {
        var clicks = 0
        card(SyncStatus.Synced(Instant.now()), onClick = { clicks++ }) {
            onNodeWithText("Synced").assertIsDisplayed()
            onNodeWithText("just now").assertIsDisplayed()
            assertEquals(0, onAllNodesWithText("@", substring = true).fetchSemanticsNodes().size)
            screenshot("sync-card-signed-in")

            clickable("Sync now").performClick()
            assertEquals(1, clicks)
        }
    }

    @Test
    fun withoutAnAccountTheCardsClickIsSaidToOpenTheSettings() =
        card(SyncStatus.LocalOnly, onClick = {}) {
            clickable("Settings").assertIsDisplayed()
        }

    /** The card alone, signed in or not: the app can't start signed in offscreen (its first sync runs inline). */
    private fun card(
        status: SyncStatus,
        onClick: () -> Unit,
        checks: ComposeUiTest.() -> Unit,
    ) {
        runBlocking { warmUpStrings() }
        runDesktopComposeUiTest(width = 280, height = 200) {
            setContent { WritaTheme { SyncCard(status, expanded = true, onClick = onClick) } }
            checks()
        }
    }

    private fun ComposeUiTest.clickable(label: String) =
        onAllNodes(
            SemanticsMatcher("clicks to \"$label\"") { it.config.getOrNull(SemanticsActions.OnClick)?.label == label },
        ).onFirst()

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
        seed = {
            if (connected) connectionStore.save("https://example.supabase.co", "sb_publishable_test")
        },
        checks = checks,
    )
}

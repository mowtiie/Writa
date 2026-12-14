package com.mowtiie.writa.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.rightClick
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Tags pinned to the desktop's rail. */
@OptIn(ExperimentalTestApi::class)
class TagPinTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun aTagPinnedOnTheTagsPageShowsInTheRailOpensItsNotesAndUnpins() =
        app(pinned = emptyList()) {
            onNodeWithText("Tags").performClick()
            awaitText("home")
            onNodeWithText("home").performClick()
            awaitText("Show in Notes")
            onNodeWithContentDescription("Pin to navigation").performClick()

            // In the rail: a second "home", which can be picked.
            waitUntil("home is pinned", UI_TIMEOUT_MS) {
                onAllNodes(hasText("home") and isSelectable()).fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("Notes").performClick()
            awaitText("Milk")
            onNode(hasText("home") and isSelectable()).performClick()

            waitUntil("only home's notes", UI_TIMEOUT_MS) {
                onAllNodesWithText("Milk").fetchSemanticsNodes().isEmpty()
            }
            onNode(hasText("home") and isSelectable()).assertIsSelected()
            screenshot("pinned-rail")

            onNode(hasText("home") and isSelectable()).performMouseInput { rightClick() }
            onNodeWithText("Unpin from navigation").performClick()

            waitUntil("home is unpinned", UI_TIMEOUT_MS) {
                onAllNodes(hasText("home") and isSelectable()).fetchSemanticsNodes().isEmpty()
            }
        }

    @Test
    fun morePinsThanFitScrollUnderThePlaces() =
        app(pinned = (1..14).map { "pin$it" }) {
            awaitText("pin1")
            screenshot("pinned-rail-many")

            onNodeWithText("pin9").performScrollTo()
            onNodeWithText("pin9").performClick()

            waitUntil("only pin9's note", UI_TIMEOUT_MS) {
                onAllNodesWithText("Note 14").fetchSemanticsNodes().isEmpty()
            }
            onNodeWithText("Note 9").assertExists()
            screenshot("pinned-rail-scrolled")
        }

    @Test
    fun theIconOnlyRailShowsAPinByItsOwnName() =
        app(pinned = listOf("work/plans"), width = 1000) {
            awaitText("plans")
            screenshot("pinned-rail-narrow")

            onNodeWithText("plans", substring = false, useUnmergedTree = true).assertExists()
        }

    private fun ComposeUiTest.awaitText(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun app(
        pinned: List<String>,
        width: Int = 1400,
        checks: ComposeUiTest.() -> Unit,
    ) = runApp(
        folder.root,
        width = width,
        seed = {
            noteRepository.create("Seeds", "Beans", listOf("home"), pinned = false)
            noteRepository.create("Milk", "Eggs", listOf("errands"), pinned = false)
            pinned.forEachIndexed { index, tag ->
                noteRepository.create("Note ${index + 1}", "x", listOf(tag), pinned = false)
                settingsStore.setTagPinned(tag, true)
            }
        },
        checks = checks,
    )
}

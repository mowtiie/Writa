package com.mowtiie.writa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextRange
import org.junit.Assert.assertNotEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Tab moves through the open note in reading order, and never gets stuck in a text field. */
@OptIn(ExperimentalTestApi::class)
class TabOrderTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun tabLeavesTheTitleForTheTextWithoutTypingATab() =
        app {
            openNote("Groceries")
            title().requestFocus()

            tab()

            text().assertIsFocused() // the tags are in the footer now, after the text
            title().assertTextEquals("Groceries")
        }

    @Test
    fun shiftTabFromTheTitleGoesBackToTheFormatBar() =
        app {
            openNote("Groceries")
            title().requestFocus()

            window().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
            waitForIdle()

            onNodeWithContentDescription("Table").assertIsFocused() // the format bar's last button
        }

    @Test
    fun tabLeavesTheTextWithoutTypingATab() =
        app {
            openNote("Groceries")
            text().performClick()

            tab()

            text().assertIsNotFocused()
            text().assertTextEquals("Milk, eggs")
            // On to the footer, where the tags are: the tag's ×, its one stop.
            onNodeWithContentDescription("Remove #home").assertIsFocused()
        }

    @Test
    fun tabInAListStillIndentsAndKeepsTheFocus() =
        app {
            openNote("Packing")
            text().performClick()
            text().performTextInputSelection(TextRange(12)) // in "- Charger"

            tab()

            text().assertIsFocused()
            val after = text().fetchSemanticsNode().config[SemanticsProperties.EditableText]
            assertNotEquals("- Passport\n- Charger", after.text)
        }

    private fun ComposeUiTest.title(): SemanticsNodeInteraction = onNodeWithContentDescription("Title")

    private fun ComposeUiTest.text(): SemanticsNodeInteraction = onNodeWithContentDescription("Content")

    private fun ComposeUiTest.window() = onAllNodes(isRoot()).onFirst()

    private fun ComposeUiTest.tab() {
        window().performKeyInput { pressKey(Key.Tab) }
        waitForIdle()
    }

    private fun ComposeUiTest.openNote(title: String) {
        onAllNodesWithText(title).onFirst().performClick()
        waitUntil(timeoutMillis = UI_TIMEOUT_MS) { onAllNodesWithText("Saved").fetchSemanticsNodes().isNotEmpty() }
        toWrite()
    }

    private fun app(checks: ComposeUiTest.() -> Unit) =
        runApp(
            folder.root,
            width = 1400,
            seed = {
                noteRepository.create("Groceries", "Milk, eggs", listOf("home"), pinned = false)
                noteRepository.create("Packing", "- Passport\n- Charger", emptyList(), pinned = false)
            },
            checks = checks,
        )
}

package com.mowtiie.writa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The desktop editor's tags, edited in place under the title. */
@OptIn(ExperimentalTestApi::class)
class InlineTagsTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun typingSuggestsTheTagsInUseAndEnterAddsTheMatch() =
        app {
            openNote("Holiday plans")
            onNodeWithText("Tag").performClick()

            field().performTextInput("ho")
            awaitText("#home") // the suggestion
            screenshot("inline-tags-suggest")
            field().performKeyInput { pressKey(Key.Enter) }

            // The chip, and the field still open for another tag.
            awaitDescription("Remove #home")
            field().assertIsDisplayed()
        }

    @Test
    fun aNewNameIsOfferedAsANewTag() =
        app {
            openNote("Holiday plans")
            onNodeWithText("Tag").performClick()

            field().performTextInput("beach")
            awaitText("Create “#beach”")
            field().performKeyInput { pressKey(Key.Enter) }

            awaitDescription("Remove #beach")
        }

    @Test
    fun aCommaAddsWhatWasTypedAsATag() =
        app {
            openNote("Holiday plans")
            onNodeWithText("Tag").performClick()

            field().performTextInput("sun,sea,")

            awaitDescription("Remove #sun")
            awaitDescription("Remove #sea")
        }

    @Test
    fun backspaceInTheEmptyFieldAndTheCrossTakeTagsOff() =
        app {
            openNote("Groceries") // tagged home and food
            onNodeWithText("Tag").performClick()

            field().performKeyInput { pressKey(Key.Backspace) }
            waitUntil("the last tag goes", UI_TIMEOUT_MS) { count("Remove #food") == 0 }

            onNodeWithContentDescription("Remove #home").performClick()
            waitUntil("the other tag goes", UI_TIMEOUT_MS) { count("Remove #home") == 0 }
        }

    @Test
    fun escClosesTheFieldAndNotTheNote() =
        app {
            openNote("Holiday plans")
            onNodeWithText("Tag").performClick()
            field().performTextInput("half")

            field().performKeyInput { pressKey(Key.Escape) }

            waitUntil("the field closes", UI_TIMEOUT_MS) { count("Add a tag") == 0 }
            onNodeWithText("Tag").assertIsDisplayed()
            onNodeWithContentDescription("Title").assertIsDisplayed() // the note stays open
            assertEquals(0, onAllNodesWithText("#half").fetchSemanticsNodes().size)
        }

    private fun ComposeUiTest.field(): SemanticsNodeInteraction = onNodeWithContentDescription("Add a tag")

    private fun ComposeUiTest.count(description: String) =
        onAllNodesWithContentDescription(description).fetchSemanticsNodes().size

    private fun ComposeUiTest.openNote(title: String) {
        onAllNodesWithText(title).onFirst().performClick()
        waitUntil("$title opens", UI_TIMEOUT_MS) { onAllNodesWithText("Saved").fetchSemanticsNodes().isNotEmpty() }
        toWrite()
    }

    private fun ComposeUiTest.awaitText(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.awaitDescription(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) { count(text) > 0 }

    private fun app(checks: ComposeUiTest.() -> Unit) =
        runApp(
            folder.root,
            width = 1400,
            seed = {
                noteRepository.create("Groceries", "Milk, eggs", listOf("home", "food"), pinned = false)
                noteRepository.create("Holiday plans", "Beach, then mountains", emptyList(), pinned = false)
            },
            checks = checks,
        )
}

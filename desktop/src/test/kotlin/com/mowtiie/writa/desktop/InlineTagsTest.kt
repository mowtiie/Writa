package com.mowtiie.writa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The desktop editor's tags: chips in the footer, and the dialog "+ Tag" opens. */
@OptIn(ExperimentalTestApi::class)
class InlineTagsTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun theDialogShowsEveryTagAndAClickTogglesOne() =
        app {
            openNote("Holiday plans")
            onNodeWithText("Tag").performClick()
            awaitText("#home")
            screenshot("tag-picker")

            chip("#home").performClick()
            awaitDescription("Remove #home")
            chip("#home").performClick()
            waitUntil("the tag comes off", UI_TIMEOUT_MS) { count("Remove #home") == 0 }
        }

    @Test
    fun typingNarrowsTheChipsAndEnterAddsTheMatch() =
        app {
            openNote("Holiday plans")
            onNodeWithText("Tag").performClick()

            field().performTextInput("ho")
            waitUntil(
                "only the match stays",
                UI_TIMEOUT_MS,
            ) { onAllNodes(hasText("#food") and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isEmpty() }
            screenshot("tag-picker-search")
            field().performKeyInput { pressKey(Key.Enter) }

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
            screenshot("tag-picker-create")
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
    fun doneClosesTheDialogAndTheCrossTakesATagOff() =
        app {
            openNote("Groceries") // tagged home and food
            onNodeWithText("Tag").performClick()

            onNodeWithText("Done").performClick()
            waitUntil("the dialog closes", UI_TIMEOUT_MS) {
                onAllNodesWithText("Done").fetchSemanticsNodes().isEmpty()
            }
            onNodeWithContentDescription("Title").assertIsDisplayed() // the note stays open

            onNodeWithContentDescription("Remove #home").performClick()
            waitUntil("the tag goes", UI_TIMEOUT_MS) { count("Remove #home") == 0 }
        }

    @Test
    fun manyTagsScrollUnderTheSearchWhichStaysPut() =
        runApp(
            folder.root,
            width = 1400,
            seed = {
                val tags = (1..80).map { "topic-$it" } + "a-rather-long-tag-name-for-one-chip"
                noteRepository.create("Everything", "All of it", tags, pinned = false)
                noteRepository.create("Holiday plans", "Beach, then mountains", emptyList(), pinned = false)
            },
        ) {
            openNote("Holiday plans")
            onNodeWithText("Tag").performClick()
            awaitText("Done")
            screenshot("tag-picker-many")

            field().assertIsDisplayed()
            onNodeWithText("Done").assertIsDisplayed()
            chip("#topic-9").performScrollTo().assertIsDisplayed()
            screenshot("tag-picker-many-scrolled")
            field().assertIsDisplayed()

            field().performTextInput("topic-7")
            chip("#topic-7").assertIsDisplayed()
            screenshot("tag-picker-many-filtered")
        }

    private fun ComposeUiTest.field(): SemanticsNodeInteraction =
        onNode(hasSetTextAction() and hasAnyAncestor(isDialog()))

    private fun ComposeUiTest.chip(text: String): SemanticsNodeInteraction =
        onNode(hasText(text) and hasAnyAncestor(isDialog()))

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

package com.mowtiie.writa.desktop

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Opening one note after another beside the list: each editor shows its own note's text. */
@OptIn(ExperimentalTestApi::class)
class NoteSwitchTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun eachNoteOpensWithItsOwnText() =
        runApp(
            folder.root,
            width = 1400,
            seed = {
                noteRepository.create("Apples", "Red and green", emptyList(), pinned = false)
                noteRepository.create("Bananas", "Yellow and long", emptyList(), pinned = false)
                noteRepository.create("Cherries", "Small and dark", emptyList(), pinned = false)
            },
        ) {
            open("Apples")
            awaitContent("Red and green")
            open("Bananas")
            awaitContent("Yellow and long")
            open("Cherries")
            awaitContent("Small and dark")
            open("Apples")
            awaitContent("Red and green")
        }

    @Test
    fun anEditAfterSwitchingIsSavedToTheNoteOnShowOnly() =
        runAppWith(
            folder.root,
            width = 1400,
            seed = {
                noteRepository.create("Apples", "Red and green", emptyList(), pinned = false)
                noteRepository.create("Bananas", "Yellow and long", emptyList(), pinned = false)
            },
        ) { container ->
            open("Apples")
            awaitContent("Red and green")
            open("Bananas")
            awaitContent("Yellow and long")
            onNodeWithContentDescription("Content").performTextInput(" and ripe")
            awaitDescriptionOrText("Save")
            onNodeWithContentDescription("Save").performClick()
            awaitDescriptionOrText("Saved")

            fun stored() =
                runBlocking { container.noteRepository.observeActive().first() }.associate { it.title to it.content }
            // The text goes in at the cursor, at the start of the note; saving trims the space before it.
            waitUntil("Bananas saved with the edit (stored: ${stored()})", UI_TIMEOUT_MS) {
                stored()["Bananas"] == "and ripeYellow and long"
            }
            assertEquals("Red and green", stored()["Apples"])
        }

    private fun ComposeUiTest.awaitDescriptionOrText(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) {
            onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() ||
                onAllNodesWithContentDescription(text).fetchSemanticsNodes().isNotEmpty()
        }

    private fun ComposeUiTest.open(title: String) {
        onAllNodesWithText(title).onFirst().performClick()
        waitForIdle()
        toWrite()
    }

    private fun ComposeUiTest.awaitContent(text: String) =
        waitUntil("the editor shows \"$text\" (it shows \"${contentOrNull()}\")", UI_TIMEOUT_MS) {
            contentOrNull() == text
        }

    private fun ComposeUiTest.contentOrNull(): String? =
        runCatching {
            onNodeWithContentDescription("Content")
                .fetchSemanticsNode()
                .config[SemanticsProperties.EditableText]
                .text
        }.getOrNull()
}

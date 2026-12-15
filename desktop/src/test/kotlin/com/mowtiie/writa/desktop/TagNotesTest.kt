package com.mowtiie.writa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.rightClick
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** "Tags" from the desktop's right-click menu: for one note, and for a selection of several. */
@OptIn(ExperimentalTestApi::class)
class TagNotesTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun tagsFromTheMenuPutsATagOnTheNoteAndTakesItOff() =
        app {
            onAllNodesWithText("Beta").onLast().performMouseInput { rightClick() }
            onAllNodesWithText("Tags").onLast().performClick()
            awaitText("Done")
            screenshot("tag-notes-one")

            row("#work").performClick()
            waitUntil("Beta is tagged", UI_TIMEOUT_MS) { state("#work") == ToggleableState.On }

            row("#work").performClick()
            waitUntil("and untagged", UI_TIMEOUT_MS) { state("#work") == ToggleableState.Off }
            onNodeWithText("Done").performClick()
        }

    @Test
    fun forSeveralNotesATagSomeHaveIsDashedAndAClickPutsItOnAll() =
        app {
            // Alpha has #work, Beta not: select both with Ctrl+click.
            window().performKeyInput { keyDown(Key.CtrlLeft) }
            onAllNodesWithText("Alpha").onLast().performMouseInput { click() }
            onAllNodesWithText("Beta").onLast().performMouseInput { click() }
            window().performKeyInput { keyUp(Key.CtrlLeft) }
            waitForIdle()
            onAllNodesWithText("Beta").onLast().performMouseInput { rightClick() }
            onAllNodesWithText("Tags").onLast().performClick()
            awaitText("Tags for 2 notes")

            waitUntil("#work is dashed", UI_TIMEOUT_MS) { state("#work") == ToggleableState.Indeterminate }
            screenshot("tag-notes-many")
            row("#work").performClick()
            waitUntil("both have it", UI_TIMEOUT_MS) { state("#work") == ToggleableState.On }
        }

    private fun ComposeUiTest.window() = onAllNodes(isRoot()).onFirst()

    private fun ComposeUiTest.row(label: String) =
        onNode(hasText(label) and SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState))

    private fun ComposeUiTest.state(label: String): ToggleableState? =
        onAllNodes(hasText(label) and SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState))
            .fetchSemanticsNodes()
            .firstOrNull()
            ?.config
            ?.get(SemanticsProperties.ToggleableState)

    private fun ComposeUiTest.awaitText(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun app(checks: ComposeUiTest.() -> Unit) =
        runApp(
            folder.root,
            width = 1400,
            seed = {
                noteRepository.create("Alpha", "About Alpha", listOf("work"), pinned = false)
                noteRepository.create("Beta", "About Beta", emptyList(), pinned = false)
            },
            checks = checks,
        )
}

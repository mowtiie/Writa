package com.mowtiie.writa.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The tag filter under the desktop's search: pick tags, all or any, clear. */
@OptIn(ExperimentalTestApi::class)
class TagFilterTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun pickingTagsFiltersTheListAllOrAnyAndClearShowsThemAll() =
        app {
            chip("#work").performClick()
            waitUntil("only work notes", UI_TIMEOUT_MS) { shows("Recipes").not() }
            chip("#work").assertIsSelected()
            onNodeWithText("Report").assertExists()
            onNodeWithText("Holiday").assertExists() // tagged work and home

            chip("#home").performClick()
            waitUntil("only notes with both", UI_TIMEOUT_MS) { shows("Report").not() }
            screenshot("tag-filter")

            onNodeWithContentDescription("Match any").performClick()
            waitUntil("notes with either", UI_TIMEOUT_MS) { shows("Report") && shows("Recipes") }

            onNodeWithText("Clear").performClick()
            waitUntil("every note again", UI_TIMEOUT_MS) { shows("Untagged") }
        }

    private fun ComposeUiTest.chip(label: String) = onNode(hasText(label) and hasClickAction() and isFilterChip())

    private fun isFilterChip() =
        androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(
            androidx.compose.ui.semantics.SemanticsProperties.Selected,
        )

    private fun ComposeUiTest.shows(title: String) = onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()

    private fun app(checks: ComposeUiTest.() -> Unit) =
        runApp(
            folder.root,
            width = 1400,
            seed = {
                noteRepository.create("Report", "Q3", listOf("work"), pinned = false)
                noteRepository.create("Holiday", "Beach", listOf("work", "home"), pinned = false)
                noteRepository.create("Recipes", "Soup", listOf("home"), pinned = false)
                noteRepository.create("Untagged", "Plain", emptyList(), pinned = false)
            },
            checks = checks,
        )
}

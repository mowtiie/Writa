package com.mowtiie.writa.desktop

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import kotlin.test.Test

/** A long note's preview waits for the typing to pause; it must still catch up. */
@OptIn(ExperimentalTestApi::class)
class SplitPreviewTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun thePreviewOfALongNoteCatchesUpWithWhatIsTyped() {
        val long = "First line\n\n" + "More of the note.\n\n".repeat(600)
        runApp(folder.root, width = 1400, seed = { noteRepository.create("Long", long, emptyList(), false) }) {
            onAllNodesWithText("Long").onFirst().performClick()
            toWrite()
            onAllNodesWithText("Split").onFirst().performClick()
            waitForIdle()

            val field = onAllNodesWithContentDescription("Content").onFirst()
            field.performTextInputSelection(TextRange(0))
            field.performTextInput("Zebra ")

            // The field and the preview.
            waitUntil("the preview shows the new word", UI_TIMEOUT_MS) {
                onAllNodesWithText("Zebra", substring = true).fetchSemanticsNodes().size >= 2
            }
        }
    }
}

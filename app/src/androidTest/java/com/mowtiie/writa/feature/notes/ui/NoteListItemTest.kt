package com.mowtiie.writa.feature.notes.ui

import android.content.Context
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.platform.app.InstrumentationRegistry
import com.mowtiie.writa.core.ui.markdown.LocalRenderMarkdown
import com.mowtiie.writa.core.ui.theme.WritaTheme
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.list.NoteDates
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.notes_more_tags
import com.mowtiie.writa.shared.generated.resources.notes_pinned
import com.mowtiie.writa.text
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** A note as a Material list item: what it shows, and what tapping and long pressing it do. */
class NoteListItemTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val calls = mutableListOf<String>()

    private val note =
        Note(
            1,
            "Plan",
            "Some **bold** and [a link](https://example.com)",
            emptyList(),
            false,
            false,
            "2026-11-01T10:00:00+00:00",
            null,
            null,
        )

    private fun show(
        shown: Note = note,
        renderMarkdown: Boolean = true,
    ) {
        rule.setContent {
            CompositionLocalProvider(LocalRenderMarkdown provides renderMarkdown) {
                WritaTheme {
                    NoteListItem(
                        note = shown,
                        dates = NoteDates(),
                        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                        onClick = { calls += "open" },
                        onLongClick = { calls += "menu" },
                    )
                }
            }
        }
    }

    @Test
    fun withMarkdownOnTheSnippetHidesTheSyntax() {
        show(renderMarkdown = true)

        rule.onNodeWithText("Some bold and a link", substring = true).assertExists()
    }

    @Test
    fun withMarkdownOffTheSnippetIsTheTextAsWritten() {
        show(renderMarkdown = false)

        rule.onNodeWithText("Some **bold** and [a link](https://example.com)", substring = true).assertExists()
    }

    @Test
    fun theTagsAreTheOverlineWithHowManyMoreThereAre() {
        show(note.copy(tags = listOf("a", "b", "c", "d", "e")))

        rule
            .onNodeWithText("#a  #b  #c  ${text(Res.string.notes_more_tags, 2)}", substring = true)
            .assertExists()
    }

    @Test
    fun anUnpinnedNoteHasNoPin() {
        show()
        rule.onAllNodesWithContentDescription(text(Res.string.notes_pinned)).assertCountEquals(0)
    }

    @Test
    fun aPinnedNoteShowsThePin() {
        show(note.copy(pinned = true))

        rule.onNodeWithContentDescription(text(Res.string.notes_pinned), substring = true).assertExists()
    }

    @Test
    fun tappingOpensAndLongPressingAsksForTheActions() {
        show()

        rule.onNodeWithText("Plan", substring = true).performClick()
        rule.onNodeWithText("Plan", substring = true).performTouchInput { longClick() }

        assertEquals(listOf("open", "menu"), calls)
    }
}

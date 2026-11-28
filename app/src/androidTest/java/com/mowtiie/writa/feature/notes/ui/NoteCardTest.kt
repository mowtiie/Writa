package com.mowtiie.writa.feature.notes.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.mowtiie.writa.core.ui.markdown.LocalRenderMarkdown
import com.mowtiie.writa.core.ui.theme.WritaTheme
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.list.NoteDates
import org.junit.Rule
import org.junit.Test

/** The snippet on a note card follows the "Render Markdown" setting. */
class NoteCardTest {
    @get:Rule
    val rule = createComposeRule()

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

    private fun show(renderMarkdown: Boolean) {
        rule.setContent {
            CompositionLocalProvider(LocalRenderMarkdown provides renderMarkdown) {
                WritaTheme { NoteCard(note, NoteDates()) }
            }
        }
    }

    @Test
    fun withMarkdownOnTheSnippetHidesTheSyntax() {
        show(renderMarkdown = true)

        rule.onNodeWithText("Some bold and a link").assertExists()
    }

    @Test
    fun withMarkdownOffTheSnippetIsTheTextAsWritten() {
        show(renderMarkdown = false)

        rule.onNodeWithText("Some **bold** and [a link](https://example.com)").assertExists()
    }
}

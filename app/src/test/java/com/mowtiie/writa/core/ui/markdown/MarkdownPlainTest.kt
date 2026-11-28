package com.mowtiie.writa.core.ui.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownPlainTest {
    private fun strip(content: String) = MarkdownPlain.strip(content)

    @Test
    fun plainTextIsUnchanged() {
        assertEquals("Buy milk and eggs.\nThen call Sam.", strip("Buy milk and eggs.\nThen call Sam."))
    }

    @Test
    fun headingsAndEmphasisLoseTheirMarkers() {
        assertEquals(
            "Title\nSome bold, italic and struck text.",
            strip("# Title\n\nSome **bold**, *italic* and ~~struck~~ text."),
        )
        assertEquals("Setext", strip("Setext\n======"))
        assertEquals("under_score", strip("__under_score__"))
    }

    @Test
    fun codeKeepsItsContentButNotItsFences() {
        assertEquals("Run ls -la now", strip("Run `ls -la` now"))
        assertEquals("val x = 1", strip("```kotlin\nval x = 1\n```"))
    }

    @Test
    fun listsAndQuotesLoseTheirMarkers() {
        assertEquals("one\ntwo\nnested", strip("- one\n* two\n  + nested"))
        assertEquals("first\nsecond", strip("1. first\n2) second"))
        assertEquals("quoted\ndeeper", strip("> quoted\n>> deeper"))
        assertEquals("todo\ndone", strip("- [ ] todo\n- [x] done"))
    }

    @Test
    fun linksShowTheirTextAndImagesTheirAltText() {
        assertEquals("see the docs here", strip("see [the docs](https://example.com \"Title\") here"))
        assertEquals(
            "ref and short",
            strip("[ref][r] and [short]\n\n[r]: https://a.example\n[short]: https://b.example"),
        )
        assertEquals(
            "https://example.com and https://bare.example.com",
            strip("<https://example.com> and https://bare.example.com"),
        )
        assertEquals("a cat sat", strip("![a cat](cat.png) sat"))
    }

    @Test
    fun rawHtmlTagsAreDropped() {
        assertEquals("Hello bold", strip("Hello <b>bold</b>"))
        assertEquals("After", strip("<div>\nblock\n</div>\n\nAfter"))
    }

    @Test
    fun escapedCharactersShowWithoutTheBackslash() {
        assertEquals("*not italic* and #not heading", strip("\\*not italic\\* and \\#not heading"))
    }

    @Test
    fun unmatchedMarkersStayBecauseTheyAreText() {
        assertEquals("2 * 3 = 6", strip("2 * 3 = 6"))
        assertEquals("**open", strip("**open"))
        assertEquals("snake_case_name", strip("snake_case_name"))
    }

    @Test
    fun tableCellsAreSeparated() {
        val plain = strip("| a | b |\n|---|---|\n| 1 | 2 |")
        assertTrue(plain, plain.lines().first().contains("a") && plain.lines().first().contains("b"))
        assertTrue(plain, !plain.contains("|") && !plain.contains("---"))
    }

    @Test
    fun snippetOnlyParsesTheStartOfALongNote() {
        val long = "word ".repeat(10_000)

        assertTrue(MarkdownPlain.snippet(long).length <= MarkdownPlain.SNIPPET_SOURCE_CHARS)
    }

    @Test
    fun blankInputGivesEmptyText() {
        assertEquals("", strip(""))
        assertEquals("", strip("  \n\n "))
        assertEquals("", strip("---"))
    }
}

package com.mowtiie.writa.core.ui.markdown

import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.parser.MarkdownParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownLimitsTest {
    private fun mayFormat(content: String) =
        MarkdownLimits.mayFormat(content) &&
            MarkdownLimits.mayFormat(MarkdownParser(GFMFlavourDescriptor()).buildMarkdownTreeFromString(content))

    @Test
    fun ordinaryNotesAreFormatted() {
        assertTrue(mayFormat("# Title\n\n- one\n  - two\n\n> quote\n\n" + "A paragraph.\n\n".repeat(5_000)))
    }

    @Test
    fun aNoteOverTheLengthLimitIsNotParsed() {
        assertFalse(MarkdownLimits.mayFormat("a".repeat(MarkdownLimits.MAX_FORMATTED_CHARS + 1)))
        assertTrue(MarkdownLimits.mayFormat("a".repeat(MarkdownLimits.MAX_FORMATTED_CHARS)))
    }

    @Test
    fun oneHugeBlockIsNotFormattedEvenWhenTheNoteIsShortEnough() {
        assertFalse(mayFormat("word ".repeat(MarkdownLimits.MAX_BLOCK_CHARS / 5 + 1)))
        assertFalse(mayFormat((1..3_000).joinToString("\n") { "- item $it" }))
    }

    @Test
    fun deepNestingIsNotFormatted() {
        val limit = MarkdownLimits.MAX_NESTING

        assertTrue(mayFormat(">".repeat(limit) + " ok"))
        assertFalse(mayFormat(">".repeat(limit + 1) + " too deep"))
        assertFalse(mayFormat((0..limit).joinToString("\n") { "  ".repeat(it) + "- item" }))
        assertFalse(mayFormat(">".repeat(10_000) + " hostile"))
    }

    @Test
    fun plainChunksSplitAtBlankLinesThenLinesThenMidLine() {
        assertEquals(listOf("one", "two\nthree"), MarkdownLimits.plainChunks("one\n\n \n\ntwo\nthree\n"))

        val longLine = "x".repeat(MarkdownLimits.PLAIN_CHUNK_CHARS * 2 + 10)
        val chunks = MarkdownLimits.plainChunks("short\n$longLine")

        assertTrue(chunks.all { it.length <= MarkdownLimits.PLAIN_CHUNK_CHARS })
        assertEquals("short", chunks.first())
        assertEquals(longLine, chunks.drop(1).joinToString(""))
    }

    @Test
    fun plainChunksKeepEveryCharacterOfAHugeNote() {
        val note = "Line of text.\n".repeat(50_000)

        assertEquals(note.replace("\n", ""), MarkdownLimits.plainChunks(note).joinToString("").replace("\n", ""))
    }
}

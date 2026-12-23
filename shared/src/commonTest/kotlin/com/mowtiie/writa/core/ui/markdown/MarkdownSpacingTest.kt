package com.mowtiie.writa.core.ui.markdown

import androidx.compose.ui.unit.dp
import org.intellij.markdown.MarkdownElementTypes.ATX_2
import org.intellij.markdown.MarkdownElementTypes.ATX_3
import org.intellij.markdown.MarkdownElementTypes.BLOCK_QUOTE
import org.intellij.markdown.MarkdownElementTypes.PARAGRAPH
import kotlin.test.Test
import kotlin.test.assertEquals

class MarkdownSpacingTest {
    @Test
    fun theFirstBlockHasNoGap() = assertEquals(0.dp, gapAbove(null, ATX_2))

    @Test
    fun aHeadingIsFarFromWhatIsAboveAndCloseToWhatItHeads() {
        assertEquals(28.dp, gapAbove(PARAGRAPH, ATX_2))
        assertEquals(8.dp, gapAbove(ATX_2, PARAGRAPH))
        assertEquals(8.dp, gapAbove(ATX_2, BLOCK_QUOTE))
        assertEquals(4.dp, gapAbove(ATX_3, PARAGRAPH))
        assertEquals(8.dp, gapAbove(ATX_2, ATX_3))
    }

    @Test
    fun theRoomierBlockWins() {
        assertEquals(12.dp, gapAbove(PARAGRAPH, PARAGRAPH))
        assertEquals(16.dp, gapAbove(PARAGRAPH, BLOCK_QUOTE))
        assertEquals(16.dp, gapAbove(BLOCK_QUOTE, PARAGRAPH))
    }
}

package com.mowtiie.writa.core.ui.markdown

import org.intellij.markdown.flavours.gfm.GFMElementTypes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MarkdownTableTest {
    private fun table(content: String): TableModel {
        val node = parseMarkdown(content).children.first { it.type == GFMElementTypes.TABLE }
        return TableModel.of(content, node)
    }

    @Test
    fun columnsLineUpAsTheirColonsSay() {
        val model = table("| a | b | c | d |\n|:--|:-:|--:|---|\n| 1 | 2 | 3 | 4 |\n")
        assertEquals(
            listOf(ColumnAlignment.Start, ColumnAlignment.Center, ColumnAlignment.End, ColumnAlignment.Start),
            model.alignments,
        )
    }

    @Test
    fun rowsAreAsLongAsTheHeader() {
        val content = "a | b | c\n--|--|--\n1 | 2\n1 | 2 | 3 | 4\n"
        val model = table(content)
        assertEquals(3, model.columns)
        assertEquals(listOf(3, 3), model.rows.map { it.size })
        assertNull(model.rows[0][2]) // a short row gets an empty cell
        val last = model.rows[1][2]!!
        assertEquals("3", content.substring(last.startOffset, last.endOffset).trim()) // the extra cell is dropped
    }
}

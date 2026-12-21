package com.mowtiie.writa.core.ui.markdown

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TableDocumentTest {
    private val note = "Costs:\n\n| Item | Amount |\n|---|---:|\n| Rent | 900 |\n| **Food** | 300 |\n\nAfter."

    private fun table() = TableDocument.at(note, note.indexOf("Rent"))!!

    @Test
    fun theTableUnderTheCursorIsReadWithItsRange() {
        val found = table()
        assertEquals(listOf("Item", "Amount"), found.table.header)
        assertEquals(listOf(ColumnAlignment.Start, ColumnAlignment.End), found.table.alignments)
        assertEquals(listOf(listOf("Rent", "900"), listOf("**Food**", "300")), found.table.rows)
        assertEquals(note.indexOf("| Item"), found.start)
        assertEquals("| **Food** | 300 |", note.substring(found.start, found.end).lines().last())
        assertNull(TableDocument.at(note, note.indexOf("After")))
    }

    @Test
    fun itIsWrittenBackLinedUpWithItsAlignment() {
        assertEquals(
            "| Item     | Amount |\n" +
                "| -------- | -----: |\n" +
                "| Rent     |    900 |\n" +
                "| **Food** |    300 |",
            table().table.toMarkdown(),
        )
    }

    @Test
    fun centredColumnsAndShortCellsArePaddedEvenly() {
        val table = TableDocument(listOf("A"), listOf(ColumnAlignment.Center), listOf(listOf("xy")))
        assertEquals("|  A  |\n| :-: |\n| xy  |", table.toMarkdown())
    }

    @Test
    fun rowsAreAddedRemovedAndMoved() {
        val table = table().table
        val added = table.withRowAt(1)
        assertEquals(listOf("Rent", "900"), added.rows[0])
        assertEquals(listOf("", ""), added.rows[1])
        assertEquals(listOf(listOf("Rent", "900")), table.withoutRow(1).rows)
        assertEquals(listOf("**Food**", "300"), table.withRowMoved(1, 0).rows[0])
        assertEquals(table, table.withRowMoved(0, 5)) // out of range: nothing moves
    }

    @Test
    fun columnsAreAddedRemovedAndMovedWithTheirAlignment() {
        val table = table().table
        val added = table.withColumnAt(1)
        assertEquals(listOf("Item", "", "Amount"), added.header)
        assertEquals(ColumnAlignment.Start, added.alignments[1])
        assertEquals(listOf("Rent", "", "900"), added.rows[0])

        val moved = table.withColumnMoved(1, 0)
        assertEquals(listOf("Amount", "Item"), moved.header)
        assertEquals(listOf(ColumnAlignment.End, ColumnAlignment.Start), moved.alignments)
        assertEquals(listOf("900", "Rent"), moved.rows[0])

        val one = table.withoutColumn(0)
        assertEquals(listOf("Amount"), one.header)
        assertEquals(one, one.withoutColumn(0)) // the last column stays
    }

    @Test
    fun typedCellsKeepToOneLineAndTheirPipesAreEscapedOnlyWhenWritten() {
        val table = table().table.withCell(0, 0, "Rent | flat\nshared").withCell(-1, 1, "a|b")
        assertEquals("Rent | flat shared", table.rows[0][0])
        val text = table.toMarkdown()
        assertEquals(true, text.contains("Rent \\| flat shared"))
        // Written and read back, the cells are the same.
        assertEquals(table, TableDocument.at(text, 0)!!.table)
    }

    @Test
    fun aBlankTableHasNamedColumnsAndEmptyRows() {
        val blank = TableDocument.blank(3, 2)
        assertEquals(listOf("Column 1", "Column 2", "Column 3"), blank.header)
        assertEquals(2, blank.rows.size)
        assertEquals(blank, TableDocument.at(blank.toMarkdown(), 0)!!.table)
    }

    @Test
    fun aTableFurtherDownKeepsItsPlaceInTheNote() {
        val long = "# Title\n\nSome text.\n\n```\ncode\n```\n\nA line\n| A | B |\n|---|---|\n| x | y |\n\nAfter"
        val found = TableDocument.at(long, long.indexOf("x |"))!!

        assertEquals(long.indexOf("| A"), found.start)
        assertEquals(long.indexOf("\n\nAfter"), found.end)
    }

    @Test
    fun aTableWrittenInFencedCodeIsNotOne() {
        val code = "```\n\n| A | B |\n|---|---|\n| x | y |\n```"

        assertNull(TableDocument.at(code, code.indexOf("x |")))
    }
}

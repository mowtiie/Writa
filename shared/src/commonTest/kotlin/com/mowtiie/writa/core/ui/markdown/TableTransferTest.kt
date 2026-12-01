package com.mowtiie.writa.core.ui.markdown

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TableTransferTest {
    @Test
    fun spreadsheetCellsBecomeATable() {
        val table = TableTransfer.parseTsv("Item\tAmount\r\nRent\t900\r\nFood\t300\r\n")!!
        assertEquals(listOf("Item", "Amount"), table.header)
        assertEquals(listOf(listOf("Rent", "900"), listOf("Food", "300")), table.rows)
    }

    @Test
    fun quotedCellsKeepTheirTabsAndQuotesAndLoseTheirLineBreaks() {
        val table = TableTransfer.parseTsv("Name\tNote\nA\t\"two\nlines, \"\"quoted\"\"\tand a tab\"")!!
        assertEquals(listOf("A", "two lines, \"quoted\"\tand a tab"), table.rows.single())
    }

    @Test
    fun otherTextIsNotATable() {
        assertNull(TableTransfer.parseTsv("one line\twith a tab"))
        assertNull(TableTransfer.parseTsv("fun main() {\n\tprintln()\n}")) // code indented with tabs
        assertNull(TableTransfer.parseTsv("a\tb\nc\td\te")) // ragged
        assertNull(TableTransfer.parseTsv("a\nb"))
    }

    private fun TextEdit.applyTo(text: String) = text.substring(0, start) + replacement + text.substring(end)

    @Test
    fun aPasteIsSetApartAsALinedUpTableWithTheCursorAfterIt() {
        val pasted = "Item\tAmount\nRent\t900\n"
        val text = "Costs:" + pasted + "End."
        val edit = TableTransfer.pasted(text, 6 until 6 + pasted.length)!!
        val result = edit.applyTo(text)
        assertEquals("Costs:\n\n| Item | Amount |\n| ---- | ------ |\n| Rent | 900    |\n\nEnd.", result)
        assertEquals(result.indexOf("\n\nEnd."), edit.selectionStart)
    }

    @Test
    fun aPasteInACodeBlockOrATableIsKeptAsItIs() {
        val pasted = "a\tb\nc\td"
        val code = "```\n" + pasted + "\n```"
        assertNull(TableTransfer.pasted(code, 4 until 4 + pasted.length))
        val table = "| x | " + pasted
        assertNull(TableTransfer.pasted(table, 6 until 6 + pasted.length))
    }

    @Test
    fun aTableIsWrittenAsCsv() {
        val table =
            TableDocument(
                listOf("Item", "Note"),
                List(2) { ColumnAlignment.Start },
                listOf(listOf("Rent", "due 1st, monthly"), listOf("Food", "say \"hi\""), listOf(" x", "")),
            )
        assertEquals(
            "Item,Note\nRent,\"due 1st, monthly\"\nFood,\"say \"\"hi\"\"\"\n\" x\",",
            TableTransfer.toCsv(table),
        )
    }
}

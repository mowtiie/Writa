package com.mowtiie.writa.core.ui.markdown

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Text is written with the selection marked: `|` can't be the cursor here (tables are full of pipes), so `^` is. */
class TableEditingTest {
    private fun parse(marked: String): Triple<String, Int, Int> {
        val start = marked.indexOf('«')
        if (start >= 0) {
            val end = marked.indexOf('»') - 1
            return Triple(marked.replace("«", "").replace("»", ""), start, end)
        }
        val cursor = marked.indexOf('^')
        return Triple(marked.removeRange(cursor, cursor + 1), cursor, cursor)
    }

    private fun render(
        text: String,
        start: Int,
        end: Int,
    ) = if (start == end) {
        text.substring(0, start) + "^" + text.substring(start)
    } else {
        text.substring(0, start) + "«" + text.substring(start, end) + "»" + text.substring(end)
    }

    private fun TextEdit.applyTo(text: String) = text.substring(0, start) + replacement + text.substring(end)

    private fun tab(
        marked: String,
        backwards: Boolean = false,
    ): String? {
        val (text, cursor) = parse(marked)
        val edit = TableEditing.tab(text, cursor, backwards) ?: return null
        return render(edit.applyTo(text), edit.selectionStart, edit.selectionEnd)
    }

    private val ragged = "| A | B |\n|---|---|\n| x^ | y |\n| z | |"

    @Test
    fun tabSelectsTheNextCellAndLinesTheTableUp() {
        assertEquals("| A   | B   |\n| --- | --- |\n| x   | «y»   |\n| z   |     |", tab(ragged))
    }

    @Test
    fun tabGoesOnToTheNextRowAndShiftTabBack() {
        assertEquals(
            "| A   | B   |\n| --- | --- |\n| x   | y   |\n| «z»   |     |",
            tab("| A | B |\n|---|---|\n| x | y^ |\n| z | |"),
        )
        assertEquals(
            "| A   | «B»   |\n| --- | --- |\n| x   | y   |\n| z   |     |",
            tab(ragged, backwards = true),
        )
    }

    @Test
    fun tabFromTheLastCellAddsARow() {
        assertEquals(
            "| A   | B   |\n| --- | --- |\n| x   | y   |\n| ^    |     |",
            tab("| A | B |\n|---|---|\n| x | y^ |"),
        )
    }

    @Test
    fun tabIsNothingOutsideATable() {
        assertNull(tab("plain ^text"))
    }

    private fun enter(marked: String): String? {
        val (before, cursor) = parse(marked)
        val text = before.substring(0, cursor) + "\n" + before.substring(cursor)
        val edit = TableEditing.afterNewline(text, cursor) ?: return null
        return render(edit.applyTo(text), edit.selectionStart, edit.selectionEnd)
    }

    @Test
    fun enterOnARowAddsOneUnderItWithTheCursorInItsFirstCell() {
        assertEquals(
            "| A   | B   |\n| --- | --- |\n| x   | y   |\n| ^    |     |\nAfter",
            enter("| A | B |\n|---|---|\n| x | y |^\nAfter"),
        )
        // From the header, the new row is the first.
        assertEquals(
            "| A   | B   |\n| --- | --- |\n| ^    |     |\n| x   | y   |",
            enter("| A | B |^\n|---|---|\n| x | y |"),
        )
    }

    @Test
    fun enterOnAnEmptyRowLeavesTheTable() {
        assertEquals(
            "| A   | B   |\n| --- | --- |\n| x   | y   |\n\n^",
            enter("| A | B |\n|---|---|\n| x | y |\n|  |  |^"),
        )
    }

    @Test
    fun enterElsewhereIsLeftAlone() {
        assertNull(enter("plain^ text"))
        assertNull(enter("| A | B |\n|---|---|^\n| x | y |")) // the separator line
    }

    @Test
    fun aTableIsLinedUpKeepingTheCursorsCellAndALinedUpOneIsLeftAlone() {
        val text = "Before\n\n| A | Bee |\n|---|---|\n| x | y |\n\nAfter"
        val edit = TableEditing.lineUp(text, text.indexOf("| A"), text.indexOf("After"))!!
        val lined = edit.applyTo(text)
        assertEquals("Before\n\n| A   | Bee |\n| --- | --- |\n| x   | y   |\n\nAfter", lined)
        assertEquals(lined.indexOf("After"), edit.selectionStart) // the cursor after the table moved with it
        assertNull(TableEditing.lineUp(lined, lined.indexOf("| A"), 0))
    }

    @Test
    fun aSizedTableIsInsertedAfterTheLineWithItsFirstCellSelected() {
        val edit = TableEditing.insert("Costs", 2, columns = 3, rows = 2)
        assertEquals(
            "Costs\n\n| «Column 1» | Column 2 | Column 3 |\n| -------- | -------- | -------- |\n" +
                "|          |          |          |\n|          |          |          |",
            render(edit.applyTo("Costs"), edit.selectionStart, edit.selectionEnd),
        )
    }
}

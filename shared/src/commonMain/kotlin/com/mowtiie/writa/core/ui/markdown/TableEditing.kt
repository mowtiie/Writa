package com.mowtiie.writa.core.ui.markdown

/**
 * Tables while writing: Tab and Shift+Tab move between cells, Enter adds a row, and a table is lined up when the
 * cursor leaves it. Each is a [TextEdit] that rewrites the table lined up, so it is one undo step.
 */
object TableEditing {
    /** Whether [offset] is in a table; a line without a pipe is answered without reading the note. */
    fun isIn(
        text: CharSequence,
        offset: Int,
    ): Boolean = lineHasPipe(text, offset) && TableDocument.at(text.toString(), offset) != null

    private fun lineHasPipe(
        text: CharSequence,
        offset: Int,
    ): Boolean {
        val at = offset.coerceIn(0, text.length)
        val start = MarkdownFormatting.lineStart(text, at)
        val end = MarkdownFormatting.lineEnd(text, at)
        return text.subSequence(start, end).contains('|')
    }

    /**
     * Tab ([backwards] for Shift+Tab) at [cursor]: the next or previous cell selected, the table lined up. Tab from
     * the last cell adds a row; Shift+Tab from the first stays there. Null when the cursor isn't in a table.
     */
    fun tab(
        text: CharSequence,
        cursor: Int,
        backwards: Boolean,
    ): TextEdit? {
        if (!lineHasPipe(text, cursor)) return null
        val content = text.toString()
        val located = TableDocument.at(content, cursor) ?: return null
        val (line, column) = position(content, located, cursor)
        var table = located.table
        // The separator line counts as the header: Tab there goes to the first row's first cell.
        val row = if (line <= 1) -1 else line - 2
        val index = (row + 1) * table.columns + column.coerceIn(0, table.columns - 1)
        val last = (table.rows.size + 1) * table.columns - 1
        var target = if (backwards) (index - 1).coerceAtLeast(0) else index + 1
        if (line == 1 && !backwards) target = table.columns
        if (target > last) {
            table = table.withRowAt(table.rows.size)
            target = (table.rows.size) * table.columns
        }
        val written = table.layout()
        val cell = written.cells[target / table.columns][target % table.columns]
        return TextEdit(
            located.start,
            located.end,
            written.text,
            located.start + cell.first,
            located.start + cell.last + 1,
        )
    }

    /**
     * After a line break typed at [newlineAt] in a table: a row below the cursor's (the first row, from the header),
     * the cursor in its first cell, the table lined up. A break on an empty row instead removes the row and leaves the
     * table, as an empty list item ends its list. Null when the break isn't in a table's row.
     */
    fun afterNewline(
        text: CharSequence,
        newlineAt: Int,
    ): TextEdit? {
        if (newlineAt !in text.indices || text[newlineAt] != '\n') return null
        val before = text.removeRange(newlineAt, newlineAt + 1).toString()
        if (!lineHasPipe(before, newlineAt)) return null
        val located = TableDocument.at(before, newlineAt) ?: return null
        if (newlineAt < located.start || newlineAt > located.end) return null
        val (line, _) = position(before, located, newlineAt)
        if (line == 1) return null
        val table = located.table
        // -1 for the header: a break there makes the first row.
        val row = if (line == 0) -1 else line - 2
        // The edit covers the table and the break typed in or after it.
        val end = located.end + 1
        if (row >= 0 && table.rows[row].all { it.isBlank() }) {
            val left = table.withoutRow(row).layout()
            return TextEdit(located.start, end, left.text + "\n\n", located.start + left.text.length + 2)
        }
        val grown = table.withRowAt(row + 1)
        val written = grown.layout()
        val first = written.cells[row + 2][0]
        return TextEdit(located.start, end, written.text, located.start + first.first)
    }

    /** The table at [offset] lined up, the [cursor] kept in the same cell; null when it already is, or none is there. */
    fun lineUp(
        text: CharSequence,
        offset: Int,
        cursor: Int,
    ): TextEdit? {
        val content = text.toString()
        val located = TableDocument.at(content, offset) ?: return null
        val written = located.table.layout()
        if (content.substring(located.start, located.end) == written.text) return null
        val inside = cursor in located.start..located.end
        val at =
            if (inside) {
                val (line, column) = position(content, located, cursor)
                val row = if (line <= 1) 0 else line - 1
                located.start + (
                    written.cells
                        .getOrNull(row)
                        ?.getOrNull(column)
                        ?.first ?: 0
                )
            } else if (cursor > located.end) {
                cursor + written.text.length - (located.end - located.start)
            } else {
                cursor
            }
        return TextEdit(located.start, located.end, written.text, at)
    }

    /**
     * A new table of [columns] × [rows] after the line [at] is on, set apart by blank lines (a table can't start inside
     * a paragraph, and a line right after it would become a row), its first header cell selected to type over.
     */
    fun insert(
        text: CharSequence,
        at: Int,
        columns: Int,
        rows: Int,
    ): TextEdit {
        val position = MarkdownFormatting.lineEnd(text, at.coerceIn(0, text.length))
        val before = text.subSequence(0, position)
        val after = text.subSequence(position, text.length)
        val gapBefore =
            when {
                before.isEmpty() || before.endsWith("\n\n") -> ""
                before.endsWith("\n") -> "\n"
                else -> "\n\n"
            }
        val gapAfter = if (after.isEmpty() || after.startsWith("\n\n")) "" else "\n"
        val written = TableDocument.blank(columns.coerceAtLeast(1), rows.coerceAtLeast(0)).layout()
        val first = written.cells[0][0]
        val base = position + gapBefore.length
        return TextEdit(
            position,
            position,
            gapBefore + written.text + gapAfter,
            base + first.first,
            base + first.last + 1,
        )
    }

    /** The cell [cursor] is in, when it's in a table: row -1 for the header (and its separator line). */
    fun cellAt(
        text: CharSequence,
        cursor: Int,
    ): TableCell? {
        if (!lineHasPipe(text, cursor)) return null
        val content = text.toString()
        val located = TableDocument.at(content, cursor) ?: return null
        val (line, column) = position(content, located, cursor)
        val table = located.table
        val col = column.coerceIn(0, table.columns - 1)
        return TableCell(if (line <= 1) -1 else line - 2, col, table.alignments[col], table.rows.size, table.columns)
    }

    /**
     * [action] on the table at [cursor], lined up, the cursor at the start of the cell it leads to (a new row's or
     * column's, or the one now where a deleted one was). Null outside a table, or when it can't be done (deleting the
     * header row, or a table's last column).
     */
    fun apply(
        action: TableAction,
        text: CharSequence,
        cursor: Int,
    ): TextEdit? {
        val cell = cellAt(text, cursor) ?: return null
        val located = TableDocument.at(text.toString(), cursor) ?: return null
        val table = located.table
        val row = cell.row
        val column = cell.column
        // The table after, and the cell (row, column; -1 the header) the cursor goes to.
        val (changed, target) =
            when (action) {
                // Above the header there is none: the first row instead.
                TableAction.RowAbove -> {
                    table.withRowAt(maxOf(row, 0)) to (maxOf(row, 0) to column)
                }

                TableAction.RowBelow -> {
                    table.withRowAt(row + 1) to (row + 1 to column)
                }

                TableAction.ColumnLeft -> {
                    table.withColumnAt(column) to (row to column)
                }

                TableAction.ColumnRight -> {
                    table.withColumnAt(column + 1) to (row to column + 1)
                }

                TableAction.DeleteRow -> {
                    if (row < 0) return null
                    val left = table.withoutRow(row)
                    left to (minOf(row, left.rows.size - 1) to column)
                }

                TableAction.DeleteColumn -> {
                    if (table.columns <= 1) return null
                    val left = table.withoutColumn(column)
                    left to (row to minOf(column, left.columns - 1))
                }

                TableAction.AlignStart -> {
                    table.withAlignment(column, ColumnAlignment.Start) to (row to column)
                }

                TableAction.AlignCenter -> {
                    table.withAlignment(column, ColumnAlignment.Center) to (row to column)
                }

                TableAction.AlignEnd -> {
                    table.withAlignment(column, ColumnAlignment.End) to (row to column)
                }
            }
        val written = changed.layout()
        val at = written.cells[target.first + 1][target.second].first
        return TextEdit(located.start, located.end, written.text, located.start + at)
    }

    /** Which line of the table (0 the header, 1 the separator) and which column [offset] is in. */
    private fun position(
        content: String,
        located: LocatedTable,
        offset: Int,
    ): Pair<Int, Int> {
        val inTable = content.substring(located.start, offset.coerceIn(located.start, located.end))
        val line = inTable.count { it == '\n' }
        val lineText = inTable.substringAfterLast('\n')
        var pipes = 0
        for ((i, c) in lineText.withIndex()) if (c == '|' && (i == 0 || lineText[i - 1] != '\\')) pipes++
        // A row starting with a pipe: the first is the row's edge, not a cell's end.
        val leading = lineText.trimStart().startsWith("|")
        return line to (if (leading) pipes - 1 else pipes).coerceAtLeast(0)
    }
}

/** What the table at the cursor can have done to it, from the toolbars and the text's menu. */
enum class TableAction {
    RowAbove,
    RowBelow,
    ColumnLeft,
    ColumnRight,
    DeleteRow,
    DeleteColumn,
    AlignStart,
    AlignCenter,
    AlignEnd,
}

/** The cell the cursor is in: its [row] (-1 for the header) and [column], how its column is lined up, and the size. */
data class TableCell(
    val row: Int,
    val column: Int,
    val alignment: ColumnAlignment,
    val rows: Int,
    val columns: Int,
)

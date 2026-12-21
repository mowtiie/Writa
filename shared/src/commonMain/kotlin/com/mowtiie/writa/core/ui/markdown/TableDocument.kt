package com.mowtiie.writa.core.ui.markdown

import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes

/**
 * A GitHub table as cells, for the table editor: the [header], each column's [alignments], and the [rows], every row
 * as long as the header. Cells hold their text as typed, Markdown included (bold, links), a pipe as `|`: [toMarkdown]
 * escapes it (`\|`) as it writes the table back lined up, and reading unescapes it.
 */
data class TableDocument(
    val header: List<String>,
    val alignments: List<ColumnAlignment>,
    val rows: List<List<String>>,
) {
    val columns: Int get() = header.size

    // ---------------------------- cells ----------------------------

    /** The cell at [row] (-1 for the header) and [column] set to [text]; line breaks become spaces (a cell is a line). */
    fun withCell(
        row: Int,
        column: Int,
        text: String,
    ): TableDocument {
        val clean = text.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        return if (row < 0) {
            copy(header = header.replaced(column, clean))
        } else {
            copy(rows = rows.replaced(row, rows[row].replaced(column, clean)))
        }
    }

    // ---------------------------- rows ----------------------------

    /** An empty row at [index] (0 is the first under the header; [rows] size, the end). */
    fun withRowAt(index: Int): TableDocument =
        copy(rows = rows.toMutableList().apply { add(index.coerceIn(0, rows.size), List(columns) { "" }) })

    /** Without row [index]; the last row can go (a table may be a header alone). */
    fun withoutRow(index: Int): TableDocument = copy(rows = rows.filterIndexed { i, _ -> i != index })

    /** Row [from] moved to [to]. */
    fun withRowMoved(
        from: Int,
        to: Int,
    ): TableDocument = copy(rows = rows.moved(from, to))

    // ---------------------------- columns ----------------------------

    /** An empty column at [index], lined up to the start. */
    fun withColumnAt(index: Int): TableDocument {
        val at = index.coerceIn(0, columns)
        return TableDocument(
            header = header.inserted(at, ""),
            alignments = alignments.inserted(at, ColumnAlignment.Start),
            rows = rows.map { it.inserted(at, "") },
        )
    }

    /** Without column [index]; the last one stays (a table needs a column). */
    fun withoutColumn(index: Int): TableDocument {
        if (columns <= 1) return this
        return TableDocument(
            header = header.filterIndexed { i, _ -> i != index },
            alignments = alignments.filterIndexed { i, _ -> i != index },
            rows = rows.map { row -> row.filterIndexed { i, _ -> i != index } },
        )
    }

    /** Column [from] moved to [to], its cells and alignment with it. */
    fun withColumnMoved(
        from: Int,
        to: Int,
    ): TableDocument =
        TableDocument(
            header = header.moved(from, to),
            alignments = alignments.moved(from, to),
            rows = rows.map { it.moved(from, to) },
        )

    fun withAlignment(
        column: Int,
        alignment: ColumnAlignment,
    ): TableDocument = copy(alignments = alignments.replaced(column, alignment))

    // ---------------------------- writing ----------------------------

    /**
     * The table as Markdown, lined up: each column as wide as its widest cell (three at least, for the separator),
     * text padded as it is aligned, the separator showing the alignment.
     */
    fun toMarkdown(): String = layout().text

    /**
     * The table written out ([toMarkdown]) with where each cell's text landed: [WrittenTable.cells] has the header's
     * cells first, then each row's, as ranges in [WrittenTable.text] (an empty cell, an empty range where its text
     * would start).
     */
    fun layout(): WrittenTable {
        val written = header.map(::escape)
        val writtenRows = rows.map { row -> row.map(::escape) }
        val widths =
            IntArray(columns) { column ->
                maxOf(MIN_WIDTH, written[column].length, writtenRows.maxOfOrNull { it[column].length } ?: 0)
            }
        val text = StringBuilder()
        val cells = mutableListOf<List<IntRange>>()

        fun line(row: List<String>) {
            val ranges = mutableListOf<IntRange>()
            text.append("| ")
            for ((column, cell) in row.withIndex()) {
                if (column > 0) text.append(" | ")
                val padded = pad(cell, widths[column], alignments[column])
                val lead = padded.length - padded.trimStart().length
                val start = text.length + if (cell.isEmpty()) 0 else lead
                text.append(padded)
                ranges += start until start + cell.length
            }
            text.append(" |")
            cells += ranges
        }
        line(written)
        text.append('\n')
        text.append(
            (0 until columns).joinToString(" | ", "| ", " |") { column ->
                val width = widths[column]
                when (alignments[column]) {
                    ColumnAlignment.Start -> "-".repeat(width)
                    ColumnAlignment.Center -> ":" + "-".repeat(width - 2) + ":"
                    ColumnAlignment.End -> "-".repeat(width - 1) + ":"
                }
            },
        )
        for (row in writtenRows) {
            text.append('\n')
            line(row)
        }
        return WrittenTable(text.toString(), cells)
    }

    companion object {
        private const val MIN_WIDTH = 3

        /** An empty table of [columns] × [rows] (under the header), headed "Column 1", "Column 2", .... */
        fun blank(
            columns: Int,
            rows: Int,
        ): TableDocument =
            TableDocument(
                header = List(columns) { "Column ${it + 1}" },
                alignments = List(columns) { ColumnAlignment.Start },
                rows = List(rows) { List(columns) { "" } },
            )

        /** The table in [content] that [offset] is in, with where it starts and ends; null when it's in none. */
        fun at(
            content: String,
            offset: Int,
        ): LocatedTable? {
            // Only the lines around it are parsed: this runs on every keystroke in a table, and a note can be long.
            val around = blockAround(content, offset) ?: return null
            val block = content.substring(around.first, around.last + 1)
            val inBlock = offset - around.first
            val node = tables(block).firstOrNull { inBlock in it.startOffset..it.endOffset } ?: return null
            return LocatedTable(around.first + node.startOffset, around.first + node.endOffset, of(block, node))
        }

        /**
         * The lines around [offset] up to a blank one either way, which a table cannot cross; null on a blank line
         * or in fenced code, where there is none.
         */
        private fun blockAround(
            content: String,
            offset: Int,
        ): IntRange? {
            val at = offset.coerceIn(0, content.length)
            var start = MarkdownFormatting.lineStart(content, at)
            var end = MarkdownFormatting.lineEnd(content, at)
            if (content.substring(start, end).isBlank()) return null
            while (start > 0) {
                val previous = MarkdownFormatting.lineStart(content, start - 1)
                if (content.substring(previous, start - 1).isBlank()) break
                start = previous
            }
            while (end < content.length) {
                val next = MarkdownFormatting.lineEnd(content, end + 1)
                if (content.substring(end + 1, next).isBlank()) break
                end = next
            }
            return if (inFence(content, start)) null else start until end
        }

        /** Whether a code fence opened before [position] is still open there. */
        private fun inFence(
            content: String,
            position: Int,
        ): Boolean {
            var open: String? = null
            for (line in content.substring(0, position).lineSequence()) {
                val marker = fence.find(line) ?: continue
                val (run, rest) = marker.destructured
                val opened = open
                if (opened == null) {
                    open = run
                } else if (run[0] == opened[0] && run.length >= opened.length && rest.isBlank()) {
                    open = null
                }
            }
            return open != null
        }

        private val fence = Regex("""^ {0,3}(`{3,}|~{3,})(.*)""")

        /** The table [node] in [content] as cells. */
        fun of(
            content: String,
            node: ASTNode,
        ): TableDocument {
            val model = TableModel.of(content, node)

            fun text(cell: ASTNode?) =
                cell
                    ?.let { content.substring(it.startOffset, it.endOffset).trim() }
                    .orEmpty()
                    .replace("\\|", "|")
            return TableDocument(
                header = model.header.map(::text),
                alignments = model.alignments,
                rows = model.rows.map { row -> row.map(::text) },
            )
        }

        private fun tables(content: String): List<ASTNode> {
            val found = mutableListOf<ASTNode>()
            val stack = ArrayDeque<ASTNode>().apply { add(parseMarkdown(content)) }
            while (stack.isNotEmpty()) {
                val node = stack.removeLast()
                if (node.type == GFMElementTypes.TABLE) found += node else stack.addAll(node.children)
            }
            return found
        }

        /** A pipe in a cell, as `\|`, so it stays in the cell. */
        private fun escape(text: String): String = text.replace("|", "\\|")

        private fun pad(
            text: String,
            width: Int,
            alignment: ColumnAlignment,
        ): String {
            val space = width - text.length
            return when (alignment) {
                ColumnAlignment.Start -> text + " ".repeat(space)
                ColumnAlignment.End -> " ".repeat(space) + text
                ColumnAlignment.Center -> " ".repeat(space / 2) + text + " ".repeat(space - space / 2)
            }
        }
    }
}

/** A table written out, and where each cell's text is in it: the header's cells first, then each row's. */
data class WrittenTable(
    val text: String,
    val cells: List<List<IntRange>>,
)

/** A table found in a note: where its text starts and ends, and its cells. */
data class LocatedTable(
    val start: Int,
    val end: Int,
    val table: TableDocument,
)

private fun <T> List<T>.replaced(
    index: Int,
    value: T,
): List<T> = mapIndexed { i, old -> if (i == index) value else old }

private fun <T> List<T>.inserted(
    index: Int,
    value: T,
): List<T> = toMutableList().apply { add(index, value) }

private fun <T> List<T>.moved(
    from: Int,
    to: Int,
): List<T> {
    if (from !in indices || to !in indices || from == to) return this
    return toMutableList().apply { add(to, removeAt(from)) }
}

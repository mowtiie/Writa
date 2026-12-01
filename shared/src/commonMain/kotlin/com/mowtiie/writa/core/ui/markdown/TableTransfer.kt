package com.mowtiie.writa.core.ui.markdown

/**
 * Tables to and from other apps: cells copied from a spreadsheet (Excel, Google Sheets and Numbers put them on the
 * clipboard as tab-separated text) pasted as a table, and a table copied as CSV.
 */
object TableTransfer {
    /**
     * [text] as a table when it looks like a spreadsheet's cells: two or more lines, each with the same number (two or
     * more) of tab-separated cells, the first line the header. A quoted cell may hold tabs, quotes ("") and line
     * breaks (written as spaces, which a table's cell can't hold). Null for anything else, such as code indented with
     * tabs.
     */
    fun parseTsv(text: CharSequence): TableDocument? {
        if ('\t' !in text || '\n' !in text) return null
        val records = records(text.toString().replace("\r\n", "\n").trimEnd('\n')) ?: return null
        if (records.size < 2) return null
        val columns = records.first().size
        if (columns < 2 || records.any { it.size != columns }) return null
        val cells = records.map { record -> record.map { it.replace('\n', ' ').trim() } }
        return TableDocument(cells.first(), List(columns) { ColumnAlignment.Start }, cells.drop(1))
    }

    /** Tab-separated records, with quoted cells; null when a quote is left open. */
    private fun records(text: String): List<List<String>>? {
        val records = mutableListOf<List<String>>()
        var record = mutableListOf<String>()
        val cell = StringBuilder()
        var i = 0
        var quoted = false
        while (i < text.length) {
            val c = text[i]
            when {
                quoted && c == '"' && text.getOrNull(i + 1) == '"' -> {
                    cell.append('"')
                    i++
                }

                quoted && c == '"' -> {
                    quoted = false
                }

                quoted -> {
                    cell.append(c)
                }

                c == '"' && cell.isEmpty() -> {
                    quoted = true
                }

                c == '\t' -> {
                    record += cell.toString()
                    cell.clear()
                }

                c == '\n' -> {
                    record += cell.toString()
                    cell.clear()
                    records += record
                    record = mutableListOf()
                }

                else -> {
                    cell.append(c)
                }
            }
            i++
        }
        if (quoted) return null
        record += cell.toString()
        records += record
        return records
    }

    /**
     * After a paste of [inserted] into [text] (already in it): when what was pasted is a spreadsheet's cells
     * ([parseTsv]), it as a lined-up table, set apart from the text around it by blank lines, the cursor after it.
     * Null otherwise, and in a code block or a table, where the text is kept as it was copied.
     */
    fun pasted(
        text: CharSequence,
        inserted: IntRange,
    ): TextEdit? {
        val start = inserted.first
        val end = inserted.last + 1
        val table = parseTsv(text.subSequence(start, end)) ?: return null
        if (inCodeBlock(text, start)) return null
        val lineStart = MarkdownFormatting.lineStart(text, start)
        if (text.subSequence(lineStart, start).contains('|')) return null
        val before = text.subSequence(0, start)
        val after = text.subSequence(end, text.length)
        val gapBefore =
            when {
                before.isEmpty() || before.endsWith("\n\n") -> ""
                before.endsWith("\n") -> "\n"
                else -> "\n\n"
            }
        val gapAfter =
            when {
                after.isEmpty() || after.startsWith("\n\n") -> ""
                after.startsWith("\n") -> "\n"
                else -> "\n\n"
            }
        val written = table.toMarkdown()
        val cursor = start + gapBefore.length + written.length
        return TextEdit(start, end, gapBefore + written + gapAfter, cursor)
    }

    /** Whether [offset] is inside a fenced code block: an odd number of fence lines before its line. */
    private fun inCodeBlock(
        text: CharSequence,
        offset: Int,
    ): Boolean {
        val before = text.subSequence(0, MarkdownFormatting.lineStart(text, offset)).toString()
        return before.lineSequence().count { line ->
            val trimmed = line.trimStart()
            trimmed.startsWith("```") || trimmed.startsWith("~~~")
        } % 2 == 1
    }

    /**
     * [table] as CSV (RFC 4180): the header first, a cell quoted when it holds a comma, a quote, a line break or
     * spaces at either end, quotes in it doubled.
     */
    fun toCsv(table: TableDocument): String =
        (listOf(table.header) + table.rows).joinToString("\n") { row ->
            row.joinToString(",") { cell ->
                val quote =
                    cell.any { it == ',' || it == '"' || it == '\n' || it == '\r' } ||
                        cell != cell.trim()
                if (quote) "\"" + cell.replace("\"", "\"\"") + "\"" else cell
            }
        }
}

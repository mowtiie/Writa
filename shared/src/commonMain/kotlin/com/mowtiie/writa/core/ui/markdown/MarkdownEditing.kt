package com.mowtiie.writa.core.ui.markdown

/**
 * One change to a note's text: replace `start until end` with [replacement], then put the selection at
 * `selectionStart..selectionEnd` (offsets in the new text). Edits stay as small as possible, so undo steps match what
 * the user did.
 */
data class TextEdit(
    val start: Int,
    val end: Int,
    val replacement: String,
    val selectionStart: Int,
    val selectionEnd: Int = selectionStart,
)

/** What the formatting toolbar can do. */
enum class FormatAction {
    Bold,
    Italic,
    Strikethrough,
    Code,
    Link,
    Heading,
    BulletList,
    NumberedList,
    Checklist,
    Indent,
    Outdent,
    Quote,
    Table,
}

/**
 * The formatting toolbar's actions on plain text. Inline actions wrap the selection, or insert an empty pair with the
 * cursor in between; applied again to wrapped text they unwrap it. Line actions add or remove a prefix on every line
 * the selection touches, after the line's indentation.
 */
object MarkdownFormatting {
    // `_` rather than `*` for italic, so italic and bold markers never run into each other.
    private const val BOLD = "**"
    private const val ITALIC = "_"
    private const val STRIKETHROUGH = "~~"
    private const val CODE = "`"
    private const val FENCE = "```"

    private val heading = Regex("^#{1,6}[ \t]+")
    private val listMarker = Regex("^(?:[-*+]|\\d{1,9}[.)])[ \t]+(?:\\[[ xX]][ \t]+)?")
    private val bullet = Regex("^[-*+][ \t]+(?!\\[[ xX]])")
    private val numbered = Regex("^\\d{1,9}[.)][ \t]+(?!\\[[ xX]])")
    private val checklistItem = Regex("^[-*+][ \t]+\\[[ xX]][ \t]+")
    private val quote = Regex("^>[ \t]?")
    private val never = Regex("(?!)")

    /** A list item line: its indentation, marker and the gap after the marker. */
    private val listItem = Regex("^([ \t]*)([-*+]|\\d{1,9}[.)])([ \t]+)")

    /** How far Indent moves an item with no item above it to nest under. */
    private const val DEFAULT_INDENT = 2
    private const val TAB_WIDTH = 4

    /** The Heading button cycles through levels 1 to this; deeper ones are typed by hand. */
    private const val MAX_CYCLED_HEADING = 3
    private const val MAX_HEADING = 6

    private val inlineMarkers =
        listOf(
            FormatAction.Bold to BOLD,
            FormatAction.Italic to ITALIC,
            FormatAction.Strikethrough to STRIKETHROUGH,
            FormatAction.Code to CODE,
        )

    private val linePatterns by lazy {
        listOf(
            FormatAction.BulletList to bullet,
            FormatAction.NumberedList to numbered,
            FormatAction.Checklist to checklistItem,
            FormatAction.Quote to quote,
        )
    }

    /** A whole numbered item line: its indentation, number and delimiter. */
    private val numberedItem = Regex("^([ \t]*)(\\d{1,9})([.)])[ \t]+")

    fun apply(
        action: FormatAction,
        text: CharSequence,
        selectionStart: Int,
        selectionEnd: Int,
    ): TextEdit {
        val start = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val end = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        return when (action) {
            FormatAction.Bold -> {
                wrap(text, start, end, BOLD)
            }

            FormatAction.Italic -> {
                wrap(text, start, end, ITALIC)
            }

            FormatAction.Code -> {
                if (text
                        .subSequence(
                            start,
                            end,
                        ).contains('\n')
                ) {
                    fence(text, start, end)
                } else {
                    wrap(text, start, end, CODE)
                }
            }

            FormatAction.Link -> {
                link(text, start, end)
            }

            FormatAction.Strikethrough -> {
                wrap(text, start, end, STRIKETHROUGH)
            }

            FormatAction.Heading -> {
                cycleHeading(text, start, end)
            }

            FormatAction.BulletList -> {
                toggleLines(text, start, end, existing = bullet, replaces = listMarker) { "- " }
            }

            FormatAction.NumberedList -> {
                val (first, delimiter) = numberingAfter(text, start)
                toggleLines(text, start, end, existing = numbered, replaces = listMarker) { index ->
                    "${first + index}$delimiter "
                }
            }

            FormatAction.Checklist -> {
                toggleLines(text, start, end, existing = checklistItem, replaces = listMarker) { "- [ ] " }
            }

            FormatAction.Indent -> {
                shiftList(text, start, end, inward = true)
            }

            FormatAction.Outdent -> {
                shiftList(text, start, end, inward = false)
            }

            FormatAction.Table -> {
                table(text, end)
            }

            FormatAction.Quote -> {
                // A list marker stays: `> - item` is a list inside the quote.
                toggleLines(text, start, end, existing = quote, replaces = null, blank = ">") { "> " }
            }
        }
    }

    /**
     * The toggles that are on where the selection is, as the toolbar lights them: bold, italic, strikethrough and code
     * when the selection is inside their markers on one line (as a click would take them off); a list, checklist or
     * quote when every non-blank touched line is one.
     */
    fun activeStyles(
        text: CharSequence,
        selectionStart: Int,
        selectionEnd: Int,
    ): Set<FormatAction> {
        val start = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val end = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val lines = touchedLines(text, start, end).filter { it.isNotBlank() }
        return buildSet {
            for ((action, marker) in inlineMarkers) {
                if (wrappedRange(text, start, end, marker) != null || spanAround(text, start, end, marker) != null) {
                    add(action)
                }
            }
            if (lines.isNotEmpty()) {
                for ((action, pattern) in linePatterns) {
                    if (lines.all { pattern.find(body(it)) != null }) add(action)
                }
            }
        }
    }

    /**
     * Makes every touched line a heading of [level] (1 to 6), or plain text (0), whatever it was: the Text style
     * menu's choice. Blank lines in a selection of several stay blank.
     */
    fun setHeading(
        text: CharSequence,
        selectionStart: Int,
        selectionEnd: Int,
        level: Int,
    ): TextEdit {
        val start = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val end = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val marker = if (level <= 0) "" else "#".repeat(level.coerceAtMost(MAX_HEADING)) + " "
        return toggleLines(text, start, end, existing = never, replaces = heading) { marker }
    }

    /** Whether Indent would do anything: the selection touches a list item. */
    fun canIndent(
        text: CharSequence,
        selectionStart: Int,
        selectionEnd: Int,
    ): Boolean = touchedLines(text, selectionStart, selectionEnd).any { listItem.find(it) != null }

    /** Whether Outdent would do anything: the selection touches an indented list item. */
    fun canOutdent(
        text: CharSequence,
        selectionStart: Int,
        selectionEnd: Int,
    ): Boolean =
        touchedLines(text, selectionStart, selectionEnd).any { line ->
            listItem.find(line)?.let { column(it.groupValues[1]) > 0 } == true
        }

    /**
     * Moves the touched list items in or out a level; other lines are left alone, because indenting a paragraph by
     * four spaces would turn it into a code block. The first touched item decides how far:
     * - in: under the item above it at the same level, at that item's text column (2 spaces under `- `, 3 under
     *   `1. `), or 2 spaces when there is none;
     * - out: back to the column of the item it's nested in, or to the margin.
     *
     * Every touched item moves by the same amount, so items nested under them keep their place. Indentation on a
     * moved line is rewritten as spaces.
     */
    private fun shiftList(
        text: CharSequence,
        start: Int,
        end: Int,
        inward: Boolean,
    ): TextEdit {
        val unchanged = TextEdit(start, start, "", start, end)
        val blockStart = lineStart(text, start)
        val blockEnd = lineEnd(text, end)
        val lines = text.subSequence(blockStart, blockEnd).split('\n')
        val firstIndex = lines.indexOfFirst { listItem.find(it) != null }
        if (firstIndex < 0) return unchanged
        val firstItem = listItem.find(lines[firstIndex])!!
        val from = column(firstItem.groupValues[1])
        val firstLineStart = blockStart + lines.take(firstIndex).sumOf { it.length + 1 }
        val to =
            if (inward) {
                // The previous item at the same level; an item further out ends the search, as it's the parent.
                itemAbove(text, firstLineStart) { it <= from }
                    ?.takeIf { it.column == from }
                    ?.let { it.column + it.markerWidth } ?: (from + DEFAULT_INDENT)
            } else {
                if (from == 0) return unchanged
                itemAbove(text, firstLineStart) { it < from }?.column ?: 0
            }
        val shift = to - from

        val out = StringBuilder()
        var oldOffset = blockStart
        var newOffset = blockStart
        var newStart = -1
        var newEnd = -1
        for ((index, line) in lines.withIndex()) {
            if (index > 0) out.append('\n')
            val item = listItem.find(line)
            val oldIndent = item?.groupValues?.get(1)?.length ?: 0
            val newIndent = if (item == null) 0 else maxOf(0, column(item.groupValues[1]) + shift)
            if (item == null) {
                out.append(line)
            } else {
                out.append(" ".repeat(newIndent)).append(line, oldIndent, line.length)
            }
            val added = if (item == null) 0 else newIndent - oldIndent

            // A position in the indentation stays in it; one after it moves with the text.
            fun map(position: Int): Int =
                when {
                    position < oldOffset || position > oldOffset + line.length -> -1
                    position - oldOffset < oldIndent -> newOffset + minOf(position - oldOffset, newIndent)
                    else -> newOffset + (position - oldOffset) + added
                }
            if (newStart < 0) newStart = map(start)
            if (newEnd < 0) newEnd = map(end)
            oldOffset += line.length + 1
            newOffset += line.length + added + 1
        }
        return TextEdit(blockStart, blockEnd, out.toString(), newStart, newEnd)
    }

    private class ListItemAbove(
        val column: Int,
        val markerWidth: Int,
    )

    /**
     * The nearest list item above the line starting at [lineStart] whose column passes [accept], skipping blank lines,
     * other text, and items that don't pass.
     */
    private fun itemAbove(
        text: CharSequence,
        lineStart: Int,
        accept: (column: Int) -> Boolean,
    ): ListItemAbove? {
        var end = lineStart - 1
        while (end >= 0) {
            val start = lineStart(text, end)
            val item = listItem.find(text.subSequence(start, end))
            if (item != null) {
                val column = column(item.groupValues[1])
                if (accept(
                        column,
                    )
                ) {
                    return ListItemAbove(column, item.groupValues[2].length + item.groupValues[3].length)
                }
            }
            end = start - 1
        }
        return null
    }

    /** How far whitespace reaches, with tabs stopping every four columns as Markdown counts them. */
    private fun column(whitespace: String): Int =
        whitespace.fold(0) { column, char -> if (char == '\t') column + TAB_WIDTH - column % TAB_WIDTH else column + 1 }

    private fun touchedLines(
        text: CharSequence,
        selectionStart: Int,
        selectionEnd: Int,
    ): List<CharSequence> {
        val start = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val end = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        return text.subSequence(lineStart(text, start), lineEnd(text, end)).split('\n')
    }

    /**
     * The heading level of the line at [position]: 1 to 6, or 0 when it isn't a heading. The toolbar shows it on the
     * Heading button.
     */
    fun headingLevel(
        text: CharSequence,
        position: Int,
    ): Int {
        val at = position.coerceIn(0, text.length)
        val line = text.subSequence(lineStart(text, at), lineEnd(text, at))
        return heading
            .find(body(line))
            ?.value
            ?.count { it == '#' } ?: 0
    }

    /**
     * Steps the touched lines to the next heading level: plain text → `#` → `##` → `###` → plain text. Levels 4 to 6,
     * which only come from typing, go back to plain text. Every non-blank touched line moves to the level after the
     * first one's, so a selection of lines stays at one level.
     */
    private fun cycleHeading(
        text: CharSequence,
        start: Int,
        end: Int,
    ): TextEdit {
        val blockStart = lineStart(text, start)
        val blockEnd = lineEnd(text, end)
        val first =
            text
                .subSequence(blockStart, blockEnd)
                .split('\n')
                .firstOrNull { it.isNotBlank() }
                .orEmpty()
        val level =
            heading
                .find(body(first))
                ?.value
                ?.count { it == '#' } ?: 0
        val next = if (level < MAX_CYCLED_HEADING) level + 1 else 0
        val marker = if (next == 0) "" else "#".repeat(next) + " "
        // Never "already there", so every line gets the new marker (an empty one takes the old marker away).
        return toggleLines(text, start, end, existing = never, replaces = heading) { marker }
    }

    /**
     * Where a new numbered list starts: right after the numbered item on the line above, when there is one at the same
     * indentation, so numbering a line below a list carries it on. Otherwise at 1, with a full stop.
     */
    private fun numberingAfter(
        text: CharSequence,
        position: Int,
    ): Pair<Long, String> {
        val first = lineStart(text, position)
        if (first == 0) return 1L to "."
        val line = text.subSequence(first, lineEnd(text, first)).toString()
        val above = text.subSequence(lineStart(text, first - 1), first - 1).toString()
        val match = numberedItem.find(above) ?: return 1L to "."
        val (indent, number, delimiter) = match.destructured
        return if (indent == line.takeWhile { it == ' ' || it == '\t' }) number.toLong() + 1 to delimiter else 1L to "."
    }

    private fun wrap(
        text: CharSequence,
        selectionStart: Int,
        selectionEnd: Int,
        marker: String,
    ): TextEdit {
        // Double-tapping a word often selects the space after it too; the markers go around the word only.
        var start = selectionStart
        var end = selectionEnd
        while (start < end && text[start].isWhitespace()) start++
        while (end > start && text[end - 1].isWhitespace()) end--
        if (start != end && wrappedRange(text, start, end, marker) != null) {
            val inner = text.subSequence(start, end).toString()
            val before = start - marker.length
            return TextEdit(before, end + marker.length, inner, before, before + inner.length)
        }
        // Inside a pair of markers on the line (a cursor in bold text): the pair goes, the text stays where it was.
        spanAround(text, selectionStart, selectionEnd, marker)?.let { inner ->
            val open = inner.first - marker.length
            return TextEdit(
                open,
                inner.last + 1 + marker.length,
                text.subSequence(inner.first, inner.last + 1).toString(),
                selectionStart - marker.length,
                selectionEnd - marker.length,
            )
        }
        if (start == end) {
            return TextEdit(selectionStart, selectionEnd, marker + marker, selectionStart + marker.length)
        }
        val inner = text.subSequence(start, end).toString()
        return TextEdit(start, end, marker + inner + marker, start + marker.length, end + marker.length)
    }

    /** The trimmed selection [start] until [end], when [marker] sits right before and right after it. */
    private fun wrappedRange(
        text: CharSequence,
        selectionStart: Int,
        selectionEnd: Int,
        marker: String,
    ): IntRange? {
        var start = selectionStart
        var end = selectionEnd
        while (start < end && text[start].isWhitespace()) start++
        while (end > start && text[end - 1].isWhitespace()) end--
        if (start == end) return null
        val before = start - marker.length
        val after = end + marker.length
        val wrapped =
            before >= 0 && after <= text.length &&
                text.regionMatches(before, marker, 0, marker.length) &&
                text.regionMatches(end, marker, 0, marker.length)
        return if (wrapped) start until end else null
    }

    /**
     * The text between a pair of [marker]s on the selection's line that holds the whole selection (the markers' own
     * places don't count), or null. Markers pair up from the line's start; an underscore inside a word (snake_case) is
     * no marker. The range may be empty (a cursor between two markers just added).
     */
    private fun spanAround(
        text: CharSequence,
        selectionStart: Int,
        selectionEnd: Int,
        marker: String,
    ): IntRange? {
        val start = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val end = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)
        val lineEnd = lineEnd(text, start)
        if (end > lineEnd) return null
        var from = lineStart(text, start)
        var open = -1
        while (true) {
            val at = text.indexOf(marker, from)
            if (at < 0 || at + marker.length > lineEnd) return null
            from = at + marker.length
            if (marker == ITALIC && inWord(text, at)) continue
            if (open < 0) {
                open = at
                continue
            }
            val innerStart = open + marker.length
            if (start >= innerStart && end <= at) return innerStart until at
            open = -1
        }
    }

    private fun inWord(
        text: CharSequence,
        at: Int,
    ) = at > 0 && at + 1 < text.length && text[at - 1].isLetterOrDigit() && text[at + 1].isLetterOrDigit()

    /** What [FormatAction.Table] inserts; its first header cell is selected, to type over. */
    internal const val TABLE_FIRST_CELL = "Column 1"
    private const val TABLE = "| $TABLE_FIRST_CELL | Column 2 |\n| --- | --- |\n|  |  |"

    /**
     * A starter table after the line [at] is on, set apart by blank lines (a table can't start inside a paragraph),
     * with its first header cell selected to type over.
     */
    private fun table(
        text: CharSequence,
        at: Int,
    ): TextEdit {
        val position = lineEnd(text, at)
        val before = text.subSequence(0, position)
        val after = text.subSequence(position, text.length)
        val gapBefore =
            when {
                before.isEmpty() || before.endsWith("\n\n") -> ""

                before.endsWith("\n") -> "\n"

                // An empty line the cursor is on, after a blank line, needs nothing.
                else -> "\n\n"
            }
        val gapAfter = if (after.isEmpty() || after.startsWith("\n\n")) "" else "\n"
        val cell = position + gapBefore.length + 2
        return TextEdit(position, position, gapBefore + TABLE + gapAfter, cell, cell + TABLE_FIRST_CELL.length)
    }

    private fun fence(
        text: CharSequence,
        start: Int,
        end: Int,
    ): TextEdit {
        val lineStart = lineStart(text, start)
        val lineEnd = lineEnd(text, end)
        val block = text.subSequence(lineStart, lineEnd).toString()
        val opening = "$FENCE\n"
        return TextEdit(
            lineStart,
            lineEnd,
            "$opening$block\n$FENCE",
            lineStart + opening.length,
            lineStart + opening.length + block.length,
        )
    }

    private fun link(
        text: CharSequence,
        start: Int,
        end: Int,
    ): TextEdit {
        val selected = text.subSequence(start, end).toString()
        return when {
            // A URL becomes the target, and the cursor goes where its text is typed.
            selected.startsWith("http://") || selected.startsWith("https://") -> {
                TextEdit(start, end, "[]($selected)", start + 1)
            }

            // Selected words become the text, and the cursor goes where the URL is typed.
            selected.isNotEmpty() -> {
                TextEdit(start, end, "[$selected]()", start + selected.length + 3)
            }

            else -> {
                TextEdit(start, end, "[]()", start + 1)
            }
        }
    }

    /**
     * Adds a prefix to every touched line, or removes it when every non-blank touched line already has it ([existing]).
     * When adding, a marker matching [replaces] is swapped for the new one rather than kept, so a bullet becomes a
     * checklist item and back; with no [replaces], the prefix goes in front of whatever the line starts with.
     *
     * [prefix] gets the line's place among the non-blank touched lines, so numbers can count up. Blank lines in a
     * selection of several lines stay blank, or get [blank] when it's set (a quote stays one block that way).
     */
    private fun toggleLines(
        text: CharSequence,
        start: Int,
        end: Int,
        existing: Regex,
        replaces: Regex?,
        blank: String? = null,
        prefix: (index: Int) -> String,
    ): TextEdit {
        val blockStart = lineStart(text, start)
        val blockEnd = lineEnd(text, end)
        val lines = text.subSequence(blockStart, blockEnd).split('\n')
        val content = lines.filter { it.isNotBlank() }
        val remove = content.isNotEmpty() && content.all { existing.find(body(it)) != null }

        val out = StringBuilder()
        var oldOffset = blockStart
        var newOffset = blockStart
        var newStart = -1
        var newEnd = -1
        var contentIndex = 0
        for ((index, line) in lines.withIndex()) {
            if (index > 0) out.append('\n')
            val indent = line.length - body(line).length
            val oldMarker =
                (if (remove) existing else replaces)
                    ?.find(body(line))
                    ?.value
                    .orEmpty()
            val newMarker =
                when {
                    remove -> ""
                    line.isBlank() && lines.size > 1 -> blank.orEmpty()
                    else -> prefix(contentIndex)
                }
            if (line.isNotBlank()) contentIndex++
            out.append(line, 0, indent).append(newMarker).append(line, indent + oldMarker.length, line.length)

            // Move the selection with the text. A position in the indentation stays put; one at or inside the old
            // marker lands right after the new one, so the cursor on an empty line ends up ready to type.
            val markerAt = oldOffset + indent

            fun map(position: Int): Int =
                when {
                    position < oldOffset || position > oldOffset + line.length -> -1
                    position < markerAt -> newOffset + (position - oldOffset)
                    position < markerAt + oldMarker.length -> newOffset + indent + newMarker.length
                    else -> newOffset + (position - oldOffset) - oldMarker.length + newMarker.length
                }
            if (newStart < 0) newStart = map(start)
            if (newEnd < 0) newEnd = map(end)
            oldOffset += line.length + 1
            newOffset += line.length - oldMarker.length + newMarker.length + 1
        }
        return TextEdit(blockStart, blockEnd, out.toString(), newStart, if (start == end) newStart else newEnd)
    }

    private fun body(line: CharSequence) = line.trimStart(' ', '\t')

    internal fun lineStart(
        text: CharSequence,
        position: Int,
    ): Int = text.lastIndexOf('\n', position - 1).let { if (it < 0) 0 else it + 1 }

    internal fun lineEnd(
        text: CharSequence,
        position: Int,
    ): Int = text.indexOf('\n', position).let { if (it < 0) text.length else it }
}

/**
 * Pressing Enter in a list item starts the next item with the same indentation and marker; a numbered item counts up
 * and a checklist item starts unchecked. Pressing Enter on an empty item ends the list instead, removing its marker.
 */
object ListContinuation {
    private val item = Regex("^([ \t]*)([-*+]|(\\d{1,9})([.)]))([ \t]+)(\\[[ xX]][ \t]+)?(.*)$")

    /** The edit to make after a line break was inserted at [newlineAt] in [text], or null to leave it as typed. */
    fun afterNewline(
        text: CharSequence,
        newlineAt: Int,
    ): TextEdit? {
        if (newlineAt !in text.indices || text[newlineAt] != '\n') return null
        val lineStart = MarkdownFormatting.lineStart(text, newlineAt)
        val line = text.subSequence(lineStart, newlineAt).toString()
        val match = item.matchEntire(line) ?: return null
        val (indent, marker, number, delimiter, gap, checkbox, rest) = match.destructured
        if (rest.isBlank()) {
            // An empty item: Enter ends the list, leaving an empty line where the marker was.
            return TextEdit(lineStart, newlineAt + 1, "", lineStart)
        }
        val nextMarker = if (number.isNotEmpty()) "${number.toLong() + 1}$delimiter" else marker
        val prefix = indent + nextMarker + gap + (if (checkbox.isNotEmpty()) "[ ] " else "")
        val at = newlineAt + 1
        return TextEdit(at, at, prefix, at + prefix.length)
    }
}

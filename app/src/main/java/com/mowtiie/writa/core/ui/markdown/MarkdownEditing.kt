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
enum class FormatAction { Bold, Italic, Code, Link, Heading, BulletList, Checklist }

/**
 * The formatting toolbar's actions on plain text. Inline actions wrap the selection, or insert an empty pair with the
 * cursor in between; applied again to wrapped text they unwrap it. Line actions add or remove a prefix on every line
 * the selection touches, after the line's indentation.
 */
object MarkdownFormatting {
    // `_` rather than `*` for italic, so italic and bold markers never run into each other.
    private const val BOLD = "**"
    private const val ITALIC = "_"
    private const val CODE = "`"
    private const val FENCE = "```"

    private val heading = Regex("^#{1,6}[ \t]+")
    private val listMarker = Regex("^(?:[-*+]|\\d{1,9}[.)])[ \t]+(?:\\[[ xX]][ \t]+)?")
    private val bullet = Regex("^[-*+][ \t]+(?!\\[[ xX]])")
    private val checklistItem = Regex("^[-*+][ \t]+\\[[ xX]][ \t]+")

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

            FormatAction.Heading -> {
                toggleLines(text, start, end, "# ", heading)
            }

            FormatAction.BulletList -> {
                toggleLines(text, start, end, "- ", bullet)
            }

            FormatAction.Checklist -> {
                toggleLines(text, start, end, "- [ ] ", checklistItem)
            }
        }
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
        if (start == end) {
            return TextEdit(selectionStart, selectionEnd, marker + marker, selectionStart + marker.length)
        }
        val before = start - marker.length
        val after = end + marker.length
        val wrapped =
            before >= 0 && after <= text.length &&
                text.regionMatches(before, marker, 0, marker.length) &&
                text.regionMatches(end, marker, 0, marker.length)
        if (wrapped) {
            val inner = text.subSequence(start, end).toString()
            return TextEdit(before, after, inner, before, before + inner.length)
        }
        val inner = text.subSequence(start, end).toString()
        return TextEdit(start, end, marker + inner + marker, start + marker.length, end + marker.length)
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
     * Adds [prefix] to every touched line, or removes it when every non-blank touched line already has it. A line with
     * a different list marker has that marker replaced, so a bullet becomes a checklist item and back.
     */
    private fun toggleLines(
        text: CharSequence,
        start: Int,
        end: Int,
        prefix: String,
        existing: Regex,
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
        for ((index, line) in lines.withIndex()) {
            if (index > 0) out.append('\n')
            val indent = line.length - body(line).length
            val oldMarker =
                (
                    if (remove) {
                        existing
                    } else if (existing == heading) {
                        heading
                    } else {
                        listMarker
                    }
                ).find(body(line))
                    ?.value
                    .orEmpty()
            val newMarker = if (remove || (line.isBlank() && lines.size > 1)) "" else prefix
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

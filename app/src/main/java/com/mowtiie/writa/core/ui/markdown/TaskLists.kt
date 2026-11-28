package com.mowtiie.writa.core.ui.markdown

/**
 * GitHub task-list checkboxes (`- [ ]`, `- [x]`). The parser's checkbox node starts at the `[`, so the state lives in
 * the single character after it.
 */
object TaskLists {
    /** Whether the checkbox whose `[` is at [offset] in [content] is checked. Uppercase `[X]` counts as checked. */
    fun isChecked(
        content: String,
        offset: Int,
    ): Boolean = markAt(content, offset)?.let { it == 'x' || it == 'X' } ?: false

    /**
     * Flips the checkbox whose `[` is at [offset] by replacing only the character between the brackets. Returns null
     * when [offset] doesn't point at a checkbox, for example because the text changed since it was parsed.
     */
    fun toggle(
        content: String,
        offset: Int,
    ): String? {
        val next = toggledMark(content, offset) ?: return null
        return buildString(content.length) {
            append(content, 0, offset + 1)
            append(next)
            append(content, offset + 2, content.length)
        }
    }

    /**
     * The character that goes between the brackets of the checkbox at [offset] to flip it: `x` for an unchecked box,
     * a space for a checked one. Null when [offset] doesn't point at a checkbox.
     */
    fun toggledMark(
        content: CharSequence,
        offset: Int,
    ): Char? = markAt(content, offset)?.let { if (it == ' ') 'x' else ' ' }

    private fun markAt(
        content: CharSequence,
        offset: Int,
    ): Char? {
        if (offset < 0 || offset + 2 >= content.length) return null
        if (content[offset] != '[' || content[offset + 2] != ']') return null
        return content[offset + 1].takeIf { it == ' ' || it == 'x' || it == 'X' }
    }
}

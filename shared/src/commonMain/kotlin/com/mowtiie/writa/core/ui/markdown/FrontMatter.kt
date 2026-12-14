package com.mowtiie.writa.core.ui.markdown

/**
 * The `---` block of properties some apps put at the top of a note. A block with a line that is no property is not one
 * but a note that starts with a rule.
 */
object FrontMatter {
    /** A key starts with a letter, so prose and list items are not taken for one. */
    val key = Regex("""^(\p{L}[\p{L}\p{N} _.-]*?):(?:\s+(.*?))?\s*$""")

    /** The index of the line that closes the block [lines] start with, or null when they start with none. */
    fun closingLine(lines: List<String>): Int? {
        if (lines.firstOrNull()?.trimEnd() != "---") return null
        val end = (1 until lines.size).firstOrNull { lines[it].trimEnd() == "---" || lines[it].trimEnd() == "..." }
        if (end == null) return null
        var keys = 0
        for (line in lines.subList(1, end)) {
            when {
                line.isBlank() || line.startsWith('#') -> Unit

                key.containsMatchIn(line) -> keys++

                // Indented lines and list items belong to the key above them.
                keys > 0 && (line.first() in " \t" || line.startsWith("- ")) -> Unit

                else -> return null
            }
        }
        return end.takeIf { keys > 0 }
    }

    /** How many characters of [content] the block takes, its closing line included; 0 without one. */
    fun length(content: String): Int {
        if (!content.startsWith("---")) return 0
        val lines = content.split('\n')
        val end = closingLine(lines) ?: return 0
        return minOf(content.length, lines.take(end + 1).sumOf { it.length + 1 })
    }

    /** The properties of [content] as written, without the fences. */
    fun properties(content: String): String =
        content
            .take(length(content))
            .lines()
            .map { it.trimEnd() }
            .dropLastWhile { it.isEmpty() }
            .drop(1)
            .dropLast(1)
            .joinToString("\n")
}

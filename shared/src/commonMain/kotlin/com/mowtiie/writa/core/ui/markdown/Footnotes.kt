package com.mowtiie.writa.core.ui.markdown

/**
 * Footnotes (`word[^1]` and `[^1]: the note`), which GitHub's Markdown has and its parser does not: a reference reads
 * as a short link and a definition as a paragraph, or as a link's target when it is one word. They are drawn from
 * what the parser makes of them, so every offset in the text stays where it was.
 */
object Footnotes {
    private const val HIDDEN = '​'

    private val reference = Regex("""\[\^([^\]\s]+)]""")

    /** The `[^label]:` that starts a definition, or the same with its colon hidden by [prepare]. */
    private val definition = Regex("""(?m)^ {0,3}\[\^([^\]\s]+)]([:​])""")

    /** [content] with the colon of every definition hidden, so the parser leaves it as a paragraph to draw. */
    fun prepare(content: String): String {
        if (!content.contains("[^")) return content
        val code = NoteLinks.codeRanges(content)
        val colons =
            definition
                .findAll(content)
                .filter { match -> code.none { match.range.first in it } }
                .map { it.range.last }
                .toList()
        if (colons.isEmpty()) return content
        val text = StringBuilder(content)
        colons.forEach { text.setCharAt(it, HIDDEN) }
        return text.toString()
    }

    /** The label of the footnote a link written as [text] refers to, or null for an ordinary link. */
    fun labelOf(text: String): String? = reference.matchEntire(text)?.groupValues?.get(1)

    /** Each label's number, in the order the text first refers to them. */
    fun numbers(content: String): Map<String, Int> {
        val definitions = definition.findAll(content).map { it.range.first + it.value.indexOf('[') }.toHashSet()
        val numbers = LinkedHashMap<String, Int>()
        for (match in reference.findAll(content)) {
            if (match.range.first !in definitions) numbers.getOrPut(match.groupValues[1]) { numbers.size + 1 }
        }
        return numbers
    }

    /** One definition in a paragraph: its label, and where its words are. */
    class Definition(
        val label: String,
        val text: IntRange,
    )

    /**
     * The definitions of the paragraph at [start] until [end] in [content], one per `[^label]:` line, or none when it
     * does not start with one.
     */
    fun definitions(
        content: String,
        start: Int,
        end: Int,
    ): List<Definition> {
        val found = definition.findAll(content, start).takeWhile { it.range.first < end }.toList()
        if (found.isEmpty() || content.substring(start, found.first().range.first).isNotBlank()) return emptyList()
        return found.mapIndexed { index, match ->
            val next = found.getOrNull(index + 1)?.range?.first ?: end
            Definition(match.groupValues[1], match.range.last + 1 until next)
        }
    }
}

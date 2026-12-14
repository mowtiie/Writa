package com.mowtiie.writa.core.ui.markdown

/**
 * The little HTML other apps put in their Markdown. Line breaks and a few styles are drawn; any other tag shows as the
 * text it is rather than vanishing, comments stay hidden, and nothing is ever loaded from HTML.
 */
object HtmlSubset {
    /** What a tag styles. */
    enum class Style { Bold, Italic, Underline, Strikethrough, Superscript, Subscript, Highlight, Keyboard }

    class Tag(
        val name: String,
        val closing: Boolean,
    )

    /** `<details>` as it is shown: what it is called, and what else its block holds. */
    data class Block(
        val summary: String?,
        val text: String,
    )

    private val tag = Regex("""<(/?)([A-Za-z][A-Za-z0-9-]*)(\s[^<>]*)?/?>""")
    private val comment = Regex("""<!--[\s\S]*?(-->|$)""")
    private val summary = Regex("""(?i)<summary(\s[^<>]*)?>([\s\S]*?)</summary>""")
    private val lineBreak = Regex("""(?i)<br\s*/?>""")
    private val details = Regex("""(?i)</?details(\s[^<>]*)?>""")

    private val styles =
        mapOf(
            "b" to Style.Bold,
            "strong" to Style.Bold,
            "i" to Style.Italic,
            "em" to Style.Italic,
            "u" to Style.Underline,
            "ins" to Style.Underline,
            "s" to Style.Strikethrough,
            "del" to Style.Strikethrough,
            "strike" to Style.Strikethrough,
            "sup" to Style.Superscript,
            "sub" to Style.Subscript,
            "mark" to Style.Highlight,
            "kbd" to Style.Keyboard,
        )

    /** [html] as one tag, or null when it is something else (a comment, a declaration). */
    fun tagOf(html: String): Tag? {
        val match = tag.matchEntire(html) ?: return null
        return Tag(match.groupValues[2].lowercase(), closing = match.groupValues[1] == "/")
    }

    fun styleOf(name: String): Style? = styles[name]

    fun isComment(html: String): Boolean = html.startsWith("<!--")

    /** A whole block of HTML, or null when there is nothing in it to show. */
    fun block(html: String): Block? {
        var rest = comment.replace(html, "")
        val title = summary.find(rest)
        if (title != null) rest = rest.removeRange(title.range)
        rest = plain(details.replace(rest, ""))
        val name = title?.let { plain(it.groupValues[2]) }?.takeIf { it.isNotEmpty() }
        return if (name == null && rest.isEmpty()) null else Block(name, rest)
    }

    /** [html] with line breaks made and the styling tags taken out; every other tag stays as text. */
    private fun plain(html: String): String =
        tag
            .replace(lineBreak.replace(html, "\n")) { match ->
                if (match.groupValues[2].lowercase() in styles) "" else match.value
            }.lines()
            .joinToString("\n") { it.trim() }
            .trim()
}

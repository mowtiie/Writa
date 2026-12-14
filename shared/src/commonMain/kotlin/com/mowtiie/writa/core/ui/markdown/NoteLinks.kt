package com.mowtiie.writa.core.ui.markdown

import androidx.compose.runtime.staticCompositionLocalOf
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode

/**
 * Links between notes, written `[[Title]]`. The renderer knows no such syntax, so before a note is formatted each one
 * becomes a reference link of the same length (`​[Title]​`, with a zero-width space for each bracket that goes) and
 * the link targets are added at the end, where they show nothing. Every offset in the text stays where it was, so a
 * ticked checkbox still changes the right character. Links inside code stay as typed.
 */
object NoteLinks {
    const val SCHEME = "writa-note:"

    /** A title: no brackets, pipes or line breaks, so it reads back as one reference label. */
    private val link = Regex("\\[\\[([^\\[\\]|\\n]*[^\\[\\]|\\n\\s][^\\[\\]|\\n]*)]]")
    private const val HIDDEN = '​'

    /** The titles linked to in [content], in order, each once (ignoring case), code left out. */
    fun titles(content: String): List<String> =
        matches(content).map { it.groupValues[1].trim() }.distinctBy { it.lowercase() }

    /** [content] ready to format: each `[[Title]]` a link to [SCHEME] plus the title, the rest unchanged. */
    fun prepare(content: String): String {
        if (!content.contains("[[")) return content
        val found = matches(content)
        if (found.isEmpty()) return content
        val text = StringBuilder(content)
        for (match in found) {
            val start = match.range.first
            val end = match.range.last
            text.setCharAt(start, HIDDEN)
            text.setCharAt(end, HIDDEN)
        }
        text.append("\n\n")
        // No angle brackets round the target: the renderer would keep them, and an encoded title has no spaces.
        for (title in found.map { it.groupValues[1].trim() }.distinctBy { it.lowercase() }) {
            text
                .append('[')
                .append(title)
                .append("]: ")
                .append(SCHEME)
                .append(encode(title))
                .append('\n')
        }
        return text.toString()
    }

    /** The title a [SCHEME] link points at (in angle brackets or not), or null for any other link. */
    fun titleOf(uri: String): String? =
        uri
            .removeSurrounding("<", ">")
            .takeIf { it.startsWith(SCHEME) }
            ?.let { decode(it.removePrefix(SCHEME)) }

    /**
     * A link being typed: `[[` before the [cursor] on its line, and what has been typed after it so far, with no
     * bracket, pipe or line break between (those would end it). Null when the cursor isn't in one.
     */
    fun queryAt(
        text: CharSequence,
        cursor: Int,
    ): LinkQuery? {
        if (cursor < 2 || cursor > text.length) return null
        var i = cursor - 1
        while (i >= 1 && cursor - i <= MAX_QUERY + 1) {
            val c = text[i]
            if (c == '\n' || c == ']' || c == '|') return null
            if (c == '[') {
                return if (text[i - 1] == '[') LinkQuery(i - 1, text.subSequence(i + 1, cursor).toString()) else null
            }
            i--
        }
        return null
    }

    /**
     * Up to [limit] of [titles] (most recent first) for what was typed: those starting with it, then those containing
     * it, ignoring case, each once. With nothing typed, the most recent.
     */
    fun suggest(
        titles: List<String>,
        query: String,
        limit: Int = SUGGESTIONS,
    ): List<String> {
        val typed = query.trim().lowercase()
        val unique = titles.filter { it.isNotBlank() }.distinctBy { it.trim().lowercase() }
        val starting = unique.filter { it.trim().lowercase().startsWith(typed) }
        val containing = unique.filter { typed in it.lowercase() && it !in starting }
        return (starting + containing).take(limit)
    }

    /**
     * The edit that finishes [query] in [text] as a link to [title]: from its `[[` to the [cursor] (and a `]]` right
     * after it, if one was typed already), with the cursor after the link.
     */
    fun complete(
        text: CharSequence,
        query: LinkQuery,
        cursor: Int,
        title: String,
    ): TextEdit {
        val end = if (text.startsWith("]]", cursor)) cursor + 2 else cursor
        val link = "[[${title.trim()}]]"
        return TextEdit(query.start, end, link, query.start + link.length)
    }

    /**
     * [content] with its links to [from] (`[[From]]`, whatever the case or spaces inside) pointing at [to] instead,
     * links in code left as typed; null when it has none.
     */
    fun renameIn(
        content: String,
        from: String,
        to: String,
    ): String? {
        val key = from.trim().lowercase()
        val found = matches(content).filter { it.groupValues[1].trim().lowercase() == key }
        if (found.isEmpty()) return null
        val text = StringBuilder(content)
        for (match in found.asReversed()) text.replace(match.range.first, match.range.last + 1, "[[${to.trim()}]]")
        return text.toString()
    }

    private const val MAX_QUERY = 100
    private const val SUGGESTIONS = 6

    /** [text] with each `[[Title]]` shown as its title, for places that show a note unformatted (note cards). */
    fun plain(text: String): String = if (text.contains("[[")) link.replace(text) { it.groupValues[1].trim() } else text

    private fun matches(content: String): List<MatchResult> {
        if (!content.contains("[[")) return emptyList()
        val code = codeRanges(content)
        return link.findAll(content).filter { match -> code.none { match.range.first in it } }.toList()
    }

    /** Where code is (spans, fenced and indented blocks): links there are code, not links. */
    internal fun codeRanges(content: String): List<IntRange> {
        val ranges = mutableListOf<IntRange>()
        val stack = ArrayDeque<ASTNode>().apply { add(parseMarkdown(content)) }
        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            if (node.type in codeTypes) {
                ranges += node.startOffset until node.endOffset
            } else {
                stack.addAll(node.children)
            }
        }
        return ranges
    }

    private val codeTypes =
        setOf(
            MarkdownElementTypes.CODE_SPAN,
            MarkdownElementTypes.CODE_FENCE,
            MarkdownElementTypes.CODE_BLOCK,
            MarkdownTokenTypes.CODE_LINE,
        )

    private fun encode(title: String): String =
        buildString {
            for (byte in title.encodeToByteArray()) {
                val c = byte.toInt() and 0xFF
                if ((c < 0x80 && c.toChar().isLetterOrDigit()) || c.toChar() in "-._~") {
                    append(c.toChar())
                } else {
                    append('%').append(HEX[c shr 4]).append(HEX[c and 0xF])
                }
            }
        }

    private fun decode(encoded: String): String? {
        val bytes = ArrayList<Byte>(encoded.length)
        var i = 0
        while (i < encoded.length) {
            val c = encoded[i]
            if (c == '%') {
                if (i + 2 >= encoded.length) return null
                val value = encoded.substring(i + 1, i + 3).toIntOrNull(16) ?: return null
                bytes += value.toByte()
                i += 3
            } else {
                bytes += c.code.toByte()
                i++
            }
        }
        return bytes.toByteArray().decodeToString()
    }

    private const val HEX = "0123456789ABCDEF"
}

/** A link being typed: where its `[[` is, and what follows it up to the cursor. */
data class LinkQuery(
    val start: Int,
    val query: String,
)

/**
 * What a click on a `[[Title]]` link does, given the title; provided where a note can open another (the editor's
 * formatted view). Without one, the links show but do nothing.
 */
val LocalNoteLinkClick = staticCompositionLocalOf<((String) -> Unit)?> { null }

package com.mowtiie.writa.core.ui.markdown

import androidx.compose.runtime.staticCompositionLocalOf
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode

/**
 * Links between notes, written `[[Title]]`, `[[Title|shown text]]`, `[[Title#Heading]]` or `![[Title]]`. The renderer knows no such syntax, so before a note is formatted each one
 * becomes a reference link of the same length (`​[Title]​`, with a zero-width space for each bracket that goes) and
 * the link targets are added at the end, where they show nothing. Every offset in the text stays where it was, so a
 * ticked checkbox still changes the right character. Links inside code stay as typed.
 */
object NoteLinks {
    const val SCHEME = "writa-note:"

    /** `[[inside]]`, or the embed `![[inside]]`, which shows as a link too: nothing is embedded. */
    private val link = Regex("(!?)\\[\\[([^\\[\\]\\n]+)]]")
    private const val HIDDEN = '\u200B'

    /** Embeds of these are attachments, not notes, and stay as written. */
    private val media = Regex("""(?i).*\.(png|jpe?g|gif|webp|svg|bmp|pdf|mp3|mp4|wav|m4a)""")

    private class Link(
        val range: IntRange,
        val embed: Boolean,
        /** What it points at: a title, with `#Heading` if it names one. */
        val target: String,
        /** What it shows instead of the target. */
        val shown: String?,
        /** The `|shown` part as written, the `\` a table needs included; empty without one. */
        val suffix: String,
    )

    private fun read(match: MatchResult): Link? {
        val embed = match.groupValues[1].isNotEmpty()
        val inside = match.groupValues[2]
        val pipe = inside.indexOf('|')
        // In a table the pipe is written `\|`.
        val written = if (pipe < 0) inside else inside.substring(0, pipe).removeSuffix("\\")
        val target = written.trim()
        if (target.isEmpty() || (embed && media.matches(target))) return null
        return Link(
            range = match.range,
            embed = embed,
            target = target,
            shown = if (pipe < 0) null else inside.substring(pipe + 1).trim().ifEmpty { null },
            suffix = inside.substring(written.length),
        )
    }

    /** The targets linked to in [content], in order, each once (ignoring case), code left out. */
    fun titles(content: String): List<String> = links(content).map { it.target }.distinctBy { it.lowercase() }

    /** Whether [content] links to the note called [title], or to a heading in it. */
    fun linksTo(
        content: String,
        title: String,
    ): Boolean = links(content).any { retargeted(it.target, title, title) != null }

    /** [target] with the title [from] in it replaced by [to], or null if it points somewhere else. */
    private fun retargeted(
        target: String,
        from: String,
        to: String,
    ): String? {
        val key = from.trim()
        if (target.equals(key, ignoreCase = true)) return to
        val hash = target.indexOf('#')
        if (hash < 0 || !target.substring(0, hash).trim().equals(key, ignoreCase = true)) return null
        return to + target.substring(hash)
    }

    /** [content] ready to format: each link a link to [SCHEME] plus its target, every other offset unchanged. */
    fun prepare(content: String): String {
        if (!content.contains("[[")) return content
        val found = links(content)
        if (found.isEmpty()) return content
        val text = StringBuilder(content)
        for (link in found) {
            val start = link.range.first
            val length = link.range.last - start + 1
            if (link.shown == null) {
                if (link.embed) text.setCharAt(start, HIDDEN)
                text.setCharAt(if (link.embed) start + 1 else start, HIDDEN)
                text.setCharAt(link.range.last, HIDDEN)
            } else {
                // A full reference link, filled up to the length of what it replaces.
                val reference = "[${link.shown}][${link.target}]"
                val padding = HIDDEN.toString().repeat(length - reference.length)
                text.setRange(start, start + length, padding + reference)
            }
        }
        text.append("\n\n")
        // No angle brackets round the target: the renderer would keep them, and an encoded title has no spaces.
        for (target in found.map { it.target }.distinctBy { it.lowercase() }) {
            text
                .append('[')
                .append(target)
                .append("]: ")
                .append(SCHEME)
                .append(encode(target))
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
     * after it, if one was typed already), with the cursor after the link. Before a `|` or `#` only the title is
     * written, and what follows stays.
     */
    fun complete(
        text: CharSequence,
        query: LinkQuery,
        cursor: Int,
        title: String,
    ): TextEdit {
        if (cursor < text.length && (text[cursor] == '|' || text[cursor] == '#')) {
            val start = "[[${title.trim()}"
            return TextEdit(query.start, cursor, start, query.start + start.length)
        }
        val end = if (text.startsWith("]]", cursor)) cursor + 2 else cursor
        val link = "[[${title.trim()}]]"
        return TextEdit(query.start, end, link, query.start + link.length)
    }

    /**
     * [content] with its links to [from] (whatever the case or spaces inside) pointing at [to] instead, keeping the
     * heading or shown text they have; links in code are left as typed. Null when nothing changes.
     */
    fun renameIn(
        content: String,
        from: String,
        to: String,
    ): String? {
        // A title with these in it cannot be linked to, so the links keep the old one.
        if (to.any { it in "[]|" }) return null
        val changes =
            links(content).mapNotNull { link ->
                val target = retargeted(link.target, from, to.trim()) ?: return@mapNotNull null
                link.range to "${if (link.embed) "!" else ""}[[$target${link.suffix}]]"
            }
        if (changes.isEmpty()) return null
        val text = StringBuilder(content)
        for ((range, replacement) in changes.asReversed()) text.setRange(range.first, range.last + 1, replacement)
        return text.toString()
    }

    private const val MAX_QUERY = 100
    private const val SUGGESTIONS = 6

    /** [text] with each link as what it shows, for places that show a note unformatted (note cards). */
    fun plain(text: String): String {
        if (!text.contains("[[")) return text
        return link.replace(text) { match -> read(match)?.let { it.shown ?: it.target } ?: match.value }
    }

    private fun links(content: String): List<Link> {
        if (!content.contains("[[")) return emptyList()
        val code = codeRanges(content)
        return link
            .findAll(content)
            .filter { match -> code.none { match.range.first in it } }
            .mapNotNull(::read)
            .toList()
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

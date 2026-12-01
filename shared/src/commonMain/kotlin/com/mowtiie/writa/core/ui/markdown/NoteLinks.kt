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

    /** [text] with each `[[Title]]` shown as its title, for places that show a note unformatted (note cards). */
    fun plain(text: String): String = if (text.contains("[[")) link.replace(text) { it.groupValues[1].trim() } else text

    private fun matches(content: String): List<MatchResult> {
        if (!content.contains("[[")) return emptyList()
        val code = codeRanges(content)
        return link.findAll(content).filter { match -> code.none { match.range.first in it } }.toList()
    }

    /** Where code is (spans, fenced and indented blocks): links there are code, not links. */
    private fun codeRanges(content: String): List<IntRange> {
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

/**
 * What a click on a `[[Title]]` link does, given the title; provided where a note can open another (the editor's
 * formatted view). Without one, the links show but do nothing.
 */
val LocalNoteLinkClick = staticCompositionLocalOf<((String) -> Unit)?> { null }

package com.mowtiie.writa.core.ui.markdown

import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.ast.ASTNode

/**
 * When a note is too big or too deeply nested to format, and how it is shown instead. The numbers come from the
 * phase 0 spike on an Android 13 emulator (192 MB heap): rendered lazily, a 2 MB note used 48 MB, while a single block
 * is always built in one go, and a 50 KB block froze the screen for about a second. They are set conservatively
 * because the API 29 run is still to do.
 */
object MarkdownLimits {
    /** Longer notes are not parsed at all. */
    const val MAX_FORMATTED_CHARS = 500_000

    /** A top-level block (paragraph, list, quote, table, code) is built in one go, so it gets its own limit. */
    const val MAX_BLOCK_CHARS = 20_000

    /** Quotes and lists nested deeper than this squeeze the text until it can't be read. */
    const val MAX_NESTING = 16

    /** Plain-text fallback pieces are at most this long, so no single text layout gets huge. */
    const val PLAIN_CHUNK_CHARS = 4_000

    private val nestingTypes =
        setOf(MarkdownElementTypes.BLOCK_QUOTE, MarkdownElementTypes.ORDERED_LIST, MarkdownElementTypes.UNORDERED_LIST)

    fun mayFormat(content: String): Boolean = content.length <= MAX_FORMATTED_CHARS

    /** Whether the parsed [root] is safe to format. Walks the tree without recursion, so deep notes can't overflow. */
    fun mayFormat(root: ASTNode): Boolean {
        if (root.children.any { it.endOffset - it.startOffset > MAX_BLOCK_CHARS }) return false
        val stack = ArrayDeque<Pair<ASTNode, Int>>()
        stack.addLast(root to 0)
        while (stack.isNotEmpty()) {
            val (node, outer) = stack.removeLast()
            val nesting = if (node.type in nestingTypes) outer + 1 else outer
            if (nesting > MAX_NESTING) return false
            node.children.forEach { stack.addLast(it to nesting) }
        }
        return true
    }

    /**
     * Splits [content] into pieces for the plain-text fallback: at blank lines, then at line breaks, and only mid-line
     * when a single line is longer than [PLAIN_CHUNK_CHARS]. Blank lines are dropped; the list shows them as spacing.
     */
    fun plainChunks(content: String): List<String> {
        val chunks = mutableListOf<String>()
        for (raw in content.split(Regex("\n[ \t]*\n+"))) {
            val paragraph = raw.trim('\n', '\r')
            if (paragraph.isBlank()) continue
            if (paragraph.length <= PLAIN_CHUNK_CHARS) {
                chunks += paragraph
                continue
            }
            val current = StringBuilder()
            for (line in paragraph.lines()) {
                if (current.isNotEmpty() && current.length + 1 + line.length > PLAIN_CHUNK_CHARS) {
                    chunks += current.toString()
                    current.clear()
                }
                if (line.length > PLAIN_CHUNK_CHARS) {
                    line.chunked(PLAIN_CHUNK_CHARS).forEach { chunks += it }
                    continue
                }
                if (current.isNotEmpty()) current.append('\n')
                current.append(line)
            }
            if (current.isNotEmpty()) chunks += current.toString()
        }
        return chunks
    }
}

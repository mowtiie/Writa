package com.mowtiie.writa.core.ui.markdown

import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.ast.ASTNode

/**
 * Finds the heading a link names: by its text, as `[[Note#Heading]]` writes it, or by its slug, as GitHub and most
 * apps write `[text](#slug)`.
 */
object HeadingAnchors {
    private val headings =
        setOf(
            MarkdownElementTypes.ATX_1,
            MarkdownElementTypes.ATX_2,
            MarkdownElementTypes.ATX_3,
            MarkdownElementTypes.ATX_4,
            MarkdownElementTypes.ATX_5,
            MarkdownElementTypes.ATX_6,
            MarkdownElementTypes.SETEXT_1,
            MarkdownElementTypes.SETEXT_2,
        )

    /** Lower case, punctuation dropped, spaces to `-`, as GitHub names its headings. */
    fun slug(heading: String): String =
        buildString {
            for (c in heading.trim().lowercase()) {
                when {
                    c.isLetterOrDigit() || c == '-' || c == '_' || c.isSurrogate() -> append(c)
                    c == ' ' -> append('-')
                }
            }
        }

    /** The index among [root]'s blocks of the one holding the heading [anchor] names, or null. */
    fun blockOf(
        root: ASTNode,
        source: String,
        anchor: String,
    ): Int? {
        val wanted = anchor.trim()
        if (wanted.isEmpty()) return null
        val found = mutableListOf<Pair<Int, String>>()
        root.children.forEachIndexed { index, block -> collect(block, source, index, found) }
        found.firstOrNull { it.second.equals(wanted, ignoreCase = true) }?.let { return it.first }
        // A repeated heading's slug gets a number: `notes`, `notes-1`, `notes-2`.
        val seen = HashMap<String, Int>()
        val bySlug =
            found.map { (index, text) ->
                val slug = slug(text)
                val number = seen.getOrElse(slug) { 0 }
                seen[slug] = number + 1
                index to if (number == 0) slug else "$slug-$number"
            }
        val lower = wanted.lowercase()
        return (bySlug.firstOrNull { it.second == lower } ?: bySlug.firstOrNull { it.second == slug(wanted) })?.first
    }

    /** [address] with its `%XX` escapes read as UTF-8. */
    fun decoded(address: String): String {
        if ('%' !in address) return address
        val bytes = mutableListOf<Byte>()
        var i = 0
        while (i < address.length) {
            val value =
                if (address[i] == '%' && i + 2 < address.length) {
                    address.substring(i + 1, i + 3).toIntOrNull(16)
                } else {
                    null
                }
            if (value != null) {
                bytes += value.toByte()
                i += 3
            } else {
                val length = if (address[i].isHighSurrogate() && i + 1 < address.length) 2 else 1
                address.substring(i, i + length).encodeToByteArray().forEach { bytes += it }
                i += length
            }
        }
        return bytes.toByteArray().decodeToString()
    }

    private fun collect(
        node: ASTNode,
        source: String,
        block: Int,
        into: MutableList<Pair<Int, String>>,
    ) {
        val stack = ArrayDeque<ASTNode>().apply { add(node) }
        while (stack.isNotEmpty()) {
            val next = stack.removeLast()
            if (next.type in headings) {
                into += block to MarkdownPlain.strip(source.substring(next.startOffset, next.endOffset))
            } else {
                // Backwards, so they come off the stack in the order they are written.
                next.children.asReversed().forEach { stack.addLast(it) }
            }
        }
    }
}

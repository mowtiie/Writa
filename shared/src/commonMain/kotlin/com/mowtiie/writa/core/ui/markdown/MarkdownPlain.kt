package com.mowtiie.writa.core.ui.markdown

import org.intellij.markdown.IElementType
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.flavours.gfm.GFMTokenTypes
import org.intellij.markdown.parser.MarkdownParser

/**
 * Markdown as plain text, for places that show a note without formatting it, such as the snippet on a note card. It
 * uses the same parser as the renderer, so what counts as syntax matches what the preview hides.
 */
object MarkdownPlain {
    /** Cards show two lines, so only the start of a note is parsed. */
    const val SNIPPET_SOURCE_CHARS = 1_000

    /** Syntax that never shows as text, with everything inside it. */
    private val hidden =
        setOf<IElementType>(
            MarkdownElementTypes.LINK_DESTINATION,
            MarkdownElementTypes.LINK_TITLE,
            MarkdownElementTypes.LINK_DEFINITION,
            MarkdownElementTypes.HTML_BLOCK,
            MarkdownTokenTypes.HTML_TAG,
            MarkdownTokenTypes.LIST_BULLET,
            MarkdownTokenTypes.LIST_NUMBER,
            MarkdownTokenTypes.BLOCK_QUOTE,
            MarkdownTokenTypes.ATX_HEADER,
            MarkdownTokenTypes.SETEXT_1,
            MarkdownTokenTypes.SETEXT_2,
            MarkdownTokenTypes.HORIZONTAL_RULE,
            MarkdownTokenTypes.CODE_FENCE_START,
            MarkdownTokenTypes.CODE_FENCE_END,
            MarkdownTokenTypes.FENCE_LANG,
            GFMTokenTypes.CHECK_BOX,
            GFMTokenTypes.ALERT_TITLE,
        )

    /** Formatting whose delimiter tokens are hidden but whose content shows. */
    private val formatting =
        setOf<IElementType>(
            MarkdownElementTypes.EMPH,
            MarkdownElementTypes.STRONG,
            MarkdownElementTypes.CODE_SPAN,
            GFMElementTypes.STRIKETHROUGH,
            GFMElementTypes.HIGHLIGHT,
            GFMElementTypes.INLINE_MATH,
        )
    private val delimiters =
        setOf<IElementType>(
            MarkdownTokenTypes.EMPH,
            MarkdownTokenTypes.BACKTICK,
            GFMTokenTypes.TILDE,
            GFMTokenTypes.EQUALS,
            GFMTokenTypes.DOLLAR,
        )

    private val escaped = Regex("""\\([!-/:-@\[-`{-~])""")

    /** The start of [content] without syntax, for a short preview. Lines are trimmed and blank lines dropped. */
    fun snippet(content: String): String = strip(content.drop(FrontMatter.length(content)).take(SNIPPET_SOURCE_CHARS))

    /** [content] without Markdown syntax, `[[Title]]` links as their titles. Lines are trimmed and blank lines dropped. */
    fun strip(markdown: String): String {
        if (markdown.isBlank()) return ""
        val content = NoteLinks.plain(Callouts.withoutMarkers(markdown.drop(FrontMatter.length(markdown))))
        val root = parseMarkdown(content)
        val out = StringBuilder(content.length)
        append(root, content, out)
        return out
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }

    private fun append(
        node: ASTNode,
        source: String,
        out: StringBuilder,
    ) {
        val type = node.type
        when {
            type == MarkdownTokenTypes.HTML_TAG && isLineBreak(source, node) -> {
                out.append('\n')
            }

            type in hidden -> {
                return
            }

            type == MarkdownTokenTypes.EOL || type == MarkdownTokenTypes.HARD_LINE_BREAK -> {
                out.append('\n')
            }

            // Table cells would otherwise run together.
            type == GFMTokenTypes.TABLE_SEPARATOR -> {
                out.append(' ')
            }

            node.children.isEmpty() -> {
                out.append(
                    escaped.replace(source.substring(node.startOffset, node.endOffset), "$1"),
                )
            }

            else -> {
                appendChildren(node, source, out)
            }
        }
    }

    private fun isLineBreak(
        source: String,
        node: ASTNode,
    ): Boolean = HtmlSubset.tagOf(source.substring(node.startOffset, node.endOffset))?.name == "br"

    private fun appendChildren(
        node: ASTNode,
        source: String,
        out: StringBuilder,
    ) {
        val type = node.type
        val children = node.children
        for ((index, child) in children.withIndex()) {
            val skip =
                when (type) {
                    in formatting -> {
                        child.type in delimiters
                    }

                    // [text]: the brackets around link text and short reference links.
                    MarkdownElementTypes.LINK_TEXT, MarkdownElementTypes.LINK_LABEL -> {
                        (index == 0 && child.type == MarkdownTokenTypes.LBRACKET) ||
                            (index == children.lastIndex && child.type == MarkdownTokenTypes.RBRACKET)
                    }

                    // [text](url "title"): only the text shows, not the parentheses around the destination.
                    MarkdownElementTypes.INLINE_LINK -> {
                        child.type != MarkdownElementTypes.LINK_TEXT
                    }

                    // [text][label]: only the text shows.
                    MarkdownElementTypes.FULL_REFERENCE_LINK -> {
                        child.type == MarkdownElementTypes.LINK_LABEL
                    }

                    // ![alt](url): the alt text shows.
                    MarkdownElementTypes.IMAGE -> {
                        child.type == MarkdownTokenTypes.EXCLAMATION_MARK
                    }

                    // <https://example.com>
                    MarkdownElementTypes.AUTOLINK -> {
                        child.type == MarkdownTokenTypes.LT ||
                            child.type == MarkdownTokenTypes.GT
                    }

                    else -> {
                        false
                    }
                }
            if (!skip) append(child, source, out)
        }
    }
}

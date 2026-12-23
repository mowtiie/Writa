package com.mowtiie.writa.core.ui.markdown

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.intellij.markdown.IElementType
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes

/*
 * The space between the blocks of a formatted note, at the Medium text size. A heading sits far from what is above it
 * and close to what it heads; quotes, code and tables get more room than paragraphs.
 */

/** The gap above [current] when [previous] is the last block drawn before it; none above the first one. */
internal fun gapAbove(
    previous: IElementType?,
    current: IElementType,
): Dp =
    when {
        previous == null -> 0.dp

        isHeading(previous) -> if (isHeading(current)) HeadingPairGap else gapBelowHeading(previous)

        // Otherwise the roomier of the two wins.
        else -> maxOf(roomAround(previous), roomAround(current))
    }

/** For each of [nodes] (a document's or a quote's children), the gap above it; zero for what draws nothing. */
internal fun gapsAbove(nodes: List<ASTNode>): List<Dp> {
    var previous: IElementType? = null
    return nodes.map { node ->
        if (!isDrawn(node.type)) {
            0.dp
        } else {
            gapAbove(previous, node.type).also { previous = node.type }
        }
    }
}

/** False for line ends, indents, quote marks and link definitions, which show nothing. */
internal fun isDrawn(type: IElementType): Boolean =
    type != MarkdownTokenTypes.EOL &&
        type != MarkdownTokenTypes.WHITE_SPACE &&
        type != MarkdownTokenTypes.BLOCK_QUOTE &&
        type != MarkdownElementTypes.LINK_DEFINITION

private fun isHeading(type: IElementType): Boolean = headingLevel(type) != 0

private fun headingLevel(type: IElementType): Int =
    when (type) {
        MarkdownElementTypes.ATX_1, MarkdownElementTypes.SETEXT_1 -> 1
        MarkdownElementTypes.ATX_2, MarkdownElementTypes.SETEXT_2 -> 2
        MarkdownElementTypes.ATX_3 -> 3
        MarkdownElementTypes.ATX_4 -> 4
        MarkdownElementTypes.ATX_5 -> 5
        MarkdownElementTypes.ATX_6 -> 6
        else -> 0
    }

private fun roomAround(type: IElementType): Dp =
    when (headingLevel(type)) {
        1 -> {
            32.dp
        }

        2 -> {
            28.dp
        }

        3 -> {
            20.dp
        }

        4, 5, 6 -> {
            16.dp
        }

        else -> {
            when (type) {
                MarkdownTokenTypes.HORIZONTAL_RULE -> 24.dp

                MarkdownElementTypes.BLOCK_QUOTE,
                MarkdownElementTypes.CODE_FENCE,
                MarkdownElementTypes.CODE_BLOCK,
                GFMElementTypes.ALERT,
                GFMElementTypes.TABLE,
                -> 16.dp

                else -> 12.dp
            }
        }
    }

private fun gapBelowHeading(type: IElementType): Dp = if (headingLevel(type) <= 2) 8.dp else 4.dp

private val HeadingPairGap = 8.dp

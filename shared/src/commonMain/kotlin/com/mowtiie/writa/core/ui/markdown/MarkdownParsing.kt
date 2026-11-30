package com.mowtiie.writa.core.ui.markdown

import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.parser.CancellationToken
import org.intellij.markdown.parser.MarkdownParser

/**
 * [content] parsed as GitHub-flavoured Markdown, the dialect the renderer shows. The parse is never cancelled: callers
 * keep the text short enough first (see [MarkdownLimits]).
 */
internal fun parseMarkdown(content: CharSequence): ASTNode =
    MarkdownParser(GFMFlavourDescriptor(), cancellationToken = CancellationToken.NonCancellable)
        .buildMarkdownTreeFromString(content)

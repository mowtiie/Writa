package com.mowtiie.writa.core.ui.markdown

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.compose.LocalMarkdownColors
import com.mikepenz.markdown.compose.LocalMarkdownDimens
import com.mikepenz.markdown.compose.LocalMarkdownPadding
import com.mikepenz.markdown.compose.elements.MarkdownCodeBackground
import com.mikepenz.markdown.compose.elements.MarkdownCodeFence
import com.mikepenz.markdown.compose.elements.MarkdownHighlightedCodeFence
import dev.snipme.highlights.Highlights
import dev.snipme.highlights.model.SyntaxLanguage
import dev.snipme.highlights.model.SyntaxTheme
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode

/**
 * A fenced code block, coloured by the language named after its opening fence (` ```kotlin `), in colours taken from
 * the app's own scheme, so they follow light, dark and contrast. A block with no language, or one the highlighter
 * doesn't know, stays plain: guessing would colour prose and lists as code.
 */
@Composable
internal fun MarkdownCodeFenceBlock(
    content: String,
    node: ASTNode,
    style: TextStyle,
) {
    val named = remember(content, node) { fenceLanguage(content, node) }
    val language = remember(named) { CodeLanguages.of(named) }
    if (language == null) {
        val own = remember(named) { CodeTokens.of(named) }
        if (own == null) {
            MarkdownCodeFence(content, node, style)
        } else {
            MarkdownCodeFence(content, node, style) { code, _, textStyle -> TokenColouredCode(code, own, textStyle) }
        }
        return
    }
    val theme = codeTheme(MaterialTheme.colorScheme)
    val builder = remember(language, theme) { Highlights.Builder().language(language).theme(theme) }
    MarkdownHighlightedCodeFence(content, node, style, builder)
}

/** Code in a language [CodeTokens] knows, on the same background as any other. */
@Composable
private fun TokenColouredCode(
    code: String,
    language: CodeTokens.Language,
    style: TextStyle,
) {
    val colors = MaterialTheme.colorScheme
    val coloured =
        remember(code, language, colors) {
            buildAnnotatedString {
                append(code)
                for (token in language.tokens(code)) {
                    val color =
                        when (token.kind) {
                            CodeTokens.Kind.Comment -> colors.outline
                            CodeTokens.Kind.Text -> colors.tertiary
                            CodeTokens.Kind.Number -> colors.secondary
                            CodeTokens.Kind.Word -> colors.primary
                        }
                    addStyle(SpanStyle(color = color), token.start, token.end)
                }
            }
        }
    MarkdownCodeBackground(
        color = LocalMarkdownColors.current.codeBackground,
        shape = RoundedCornerShape(LocalMarkdownDimens.current.codeBackgroundCornerSize),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        code = code,
    ) {
        Text(
            text = coloured,
            style = style,
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(LocalMarkdownPadding.current.codeBlock),
        )
    }
}

/** The language named after a fence's opening backticks, or null when none is. */
internal fun fenceLanguage(
    content: String,
    node: ASTNode,
): String? =
    node.children
        .firstOrNull { it.type == MarkdownTokenTypes.FENCE_LANG }
        ?.let {
            content
                .substring(it.startOffset, it.endOffset)
                .trim()
                .split(' ')
                .first()
        }?.takeIf { it.isNotEmpty() }

/** The highlighter's languages by the names people write after a fence, short ones included. */
internal object CodeLanguages {
    private val aliases =
        mapOf(
            "kt" to SyntaxLanguage.KOTLIN,
            "kts" to SyntaxLanguage.KOTLIN,
            "js" to SyntaxLanguage.JAVASCRIPT,
            "jsx" to SyntaxLanguage.JAVASCRIPT,
            "mjs" to SyntaxLanguage.JAVASCRIPT,
            "ts" to SyntaxLanguage.TYPESCRIPT,
            "tsx" to SyntaxLanguage.TYPESCRIPT,
            "py" to SyntaxLanguage.PYTHON,
            "sh" to SyntaxLanguage.SHELL,
            "bash" to SyntaxLanguage.SHELL,
            "zsh" to SyntaxLanguage.SHELL,
            "console" to SyntaxLanguage.SHELL,
            "c++" to SyntaxLanguage.CPP,
            "cc" to SyntaxLanguage.CPP,
            "h" to SyntaxLanguage.C,
            "cs" to SyntaxLanguage.CSHARP,
            "c#" to SyntaxLanguage.CSHARP,
            "rb" to SyntaxLanguage.RUBY,
            "rs" to SyntaxLanguage.RUST,
            "pl" to SyntaxLanguage.PERL,
            "coffee" to SyntaxLanguage.COFFEESCRIPT,
            "golang" to SyntaxLanguage.GO,
        )

    /** The language called [name] (any case), or null for none or one the highlighter doesn't colour. */
    fun of(name: String?): SyntaxLanguage? {
        val key = name?.lowercase() ?: return null
        return aliases[key]
            ?: SyntaxLanguage.entries.firstOrNull { it != SyntaxLanguage.DEFAULT && it.name.lowercase() == key }
    }
}

/** Code colours from the app's scheme: keywords in the primary colour, strings tertiary, numbers secondary. */
internal fun codeTheme(colors: ColorScheme): SyntaxTheme =
    SyntaxTheme(
        key = "writa-${colors.primary.toArgb()}-${colors.surface.toArgb()}",
        code = colors.onSurface.toArgb(),
        keyword = colors.primary.toArgb(),
        string = colors.tertiary.toArgb(),
        literal = colors.secondary.toArgb(),
        // Comments a step quieter than the code around them.
        comment = colors.outline.toArgb(),
        metadata = colors.secondary.toArgb(),
        multilineComment = colors.outline.toArgb(),
        punctuation = colors.onSurfaceVariant.toArgb(),
        mark = colors.primary.toArgb(),
    )

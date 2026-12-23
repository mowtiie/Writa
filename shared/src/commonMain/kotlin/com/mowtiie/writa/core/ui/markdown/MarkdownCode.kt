package com.mowtiie.writa.core.ui.markdown

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.compose.LocalMarkdownColors
import com.mikepenz.markdown.compose.elements.MarkdownCodeBackground
import com.mikepenz.markdown.compose.elements.MarkdownCodeBlock
import com.mikepenz.markdown.compose.elements.MarkdownCodeFence
import dev.snipme.highlights.Highlights
import dev.snipme.highlights.model.BoldHighlight
import dev.snipme.highlights.model.ColorHighlight
import dev.snipme.highlights.model.SyntaxLanguage
import dev.snipme.highlights.model.SyntaxTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    val own = remember(named) { if (language == null) CodeTokens.of(named) else null }
    MarkdownCodeFence(content, node, style) { code, _, textStyle ->
        val coloured =
            when {
                language != null -> highlighted(code, language)
                own != null -> tokenColoured(code, own)
                else -> AnnotatedString(code)
            }
        CodeBox(code, coloured, textStyle, named)
    }
}

/** A block of code set in by four spaces, which names no language. */
@Composable
internal fun MarkdownIndentedCodeBlock(
    content: String,
    node: ASTNode,
    style: TextStyle,
) {
    MarkdownCodeBlock(content, node, style) { code, _, textStyle ->
        CodeBox(code, AnnotatedString(code), textStyle, null)
    }
}

/** Every block of code: on a tinted, rounded ground, scrolling sideways. */
@Composable
private fun CodeBox(
    code: String,
    text: AnnotatedString,
    style: TextStyle,
    language: String?,
) {
    MarkdownCodeBackground(
        color = LocalMarkdownColors.current.codeBackground,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
        language = language,
        code = code,
    ) {
        Text(
            text = text,
            style = style,
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(16.dp),
        )
    }
}

/** [code] coloured by the highlighter, off the main thread; plain until that is done. */
@Composable
private fun highlighted(
    code: String,
    language: SyntaxLanguage,
): AnnotatedString {
    val theme = codeTheme(MaterialTheme.colorScheme)
    val coloured by produceState(AnnotatedString(code), code, language, theme) {
        value =
            withContext(Dispatchers.Default) {
                val highlights =
                    Highlights
                        .Builder()
                        .code(code)
                        .language(language)
                        .theme(theme)
                        .build()
                        .getHighlights()
                buildAnnotatedString {
                    append(code)
                    for (highlight in highlights) {
                        val span =
                            when (highlight) {
                                is ColorHighlight -> SpanStyle(color = Color(highlight.rgb).copy(alpha = 1f))
                                is BoldHighlight -> SpanStyle(fontWeight = FontWeight.Bold)
                            }
                        addStyle(span, highlight.location.start, highlight.location.end)
                    }
                }
            }
    }
    return coloured
}

/** Code in a language [CodeTokens] knows. */
@Composable
private fun tokenColoured(
    code: String,
    language: CodeTokens.Language,
): AnnotatedString {
    val colors = MaterialTheme.colorScheme
    return remember(code, language, colors) {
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

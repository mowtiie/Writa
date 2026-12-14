package com.mowtiie.writa.core.ui.markdown

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.mikepenz.markdown.annotator.annotatorSettings
import com.mikepenz.markdown.annotator.buildMarkdownAnnotatedString
import com.mikepenz.markdown.compose.LocalMarkdownAlertIcons
import com.mikepenz.markdown.compose.LocalMarkdownColors
import com.mikepenz.markdown.compose.MarkdownElement
import com.mikepenz.markdown.compose.components.MarkdownComponentModel
import com.mikepenz.markdown.compose.components.MarkdownComponents
import com.mikepenz.markdown.model.MarkdownAnnotator
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.utils.resolveImageAlt
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes

/*
 * What Writa draws itself in a formatted note: the inline pieces other apps write (a little HTML, footnote references,
 * maths) and the blocks the renderer has no component for.
 */

/** The colours the inline pieces need. */
internal data class InlineColors(
    val quiet: Color,
    val tint: Color,
)

/**
 * Images as their alt text (so the renderer never makes an image placeholder), the HTML in [HtmlSubset], footnote
 * references as raised numbers and maths as code. Everything else is the renderer's.
 */
internal fun writaAnnotator(colors: InlineColors): MarkdownAnnotator {
    val tags = OpenTags()
    var numbered: String? = null
    var numbers = emptyMap<String, Int>()
    return markdownAnnotator { source, child ->
        when (child.type) {
            MarkdownElementTypes.IMAGE -> {
                val alt = child.resolveImageAlt(source)
                if (!alt.isNullOrBlank()) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = colors.quiet)) { append(alt) }
                }
                true
            }

            MarkdownTokenTypes.HTML_TAG -> {
                html(source.substring(child.startOffset, child.endOffset), child, tags, colors)
                true
            }

            MarkdownElementTypes.SHORT_REFERENCE_LINK -> {
                val label = Footnotes.labelOf(source.substring(child.startOffset, child.endOffset))
                if (label != null) {
                    if (numbered != source) {
                        numbered = source
                        numbers = Footnotes.numbers(source)
                    }
                    withStyle(SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = 0.75.em)) {
                        append((numbers[label] ?: label).toString())
                    }
                }
                label != null
            }

            GFMElementTypes.INLINE_MATH, GFMElementTypes.BLOCK_MATH -> {
                val math = source.substring(child.startOffset, child.endOffset)
                // "$5 and $10" is money: maths touches its dollars, and no digit follows it.
                val typed =
                    math.startsWith("$$") ||
                        (
                            math.length > 2 &&
                                !math[1].isWhitespace() &&
                                !math[math.length - 2].isWhitespace() &&
                                source.getOrNull(child.endOffset)?.isDigit() != true
                        )
                if (typed) {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = colors.tint)) { append(math) }
                }
                typed
            }

            else -> {
                false
            }
        }
    }
}

/** Where each tag still open began, in the text being built. */
private class OpenTags {
    private var builder: AnnotatedString.Builder? = null
    private val open = mutableListOf<Pair<String, Int>>()

    fun open(
        into: AnnotatedString.Builder,
        name: String,
    ) {
        forget(into)
        open += name to into.length
    }

    /** Where the last [name] still open began, or null. */
    fun close(
        into: AnnotatedString.Builder,
        name: String,
    ): Int? {
        forget(into)
        val index = open.indexOfLast { it.first == name }
        return if (index < 0) null else open.removeAt(index).second
    }

    private fun forget(current: AnnotatedString.Builder) {
        if (builder !== current) {
            builder = current
            open.clear()
        }
    }
}

private fun AnnotatedString.Builder.html(
    written: String,
    node: ASTNode,
    tags: OpenTags,
    colors: InlineColors,
) {
    if (HtmlSubset.isComment(written)) return
    val tag = HtmlSubset.tagOf(written)
    val style = tag?.let { HtmlSubset.styleOf(it.name) }
    when {
        tag?.name == "br" -> append('\n')
        style == null -> append(written)
        !tag.closing -> tags.open(this, tag.name)
        else -> tags.close(this, tag.name)?.let { addStyle(spanOf(style, colors), it, length) }
    }
}

private fun spanOf(
    style: HtmlSubset.Style,
    colors: InlineColors,
): SpanStyle =
    when (style) {
        HtmlSubset.Style.Bold -> SpanStyle(fontWeight = FontWeight.Bold)
        HtmlSubset.Style.Italic -> SpanStyle(fontStyle = FontStyle.Italic)
        HtmlSubset.Style.Underline -> SpanStyle(textDecoration = TextDecoration.Underline)
        HtmlSubset.Style.Strikethrough -> SpanStyle(textDecoration = TextDecoration.LineThrough)
        HtmlSubset.Style.Superscript -> SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = 0.75.em)
        HtmlSubset.Style.Subscript -> SpanStyle(baselineShift = BaselineShift.Subscript, fontSize = 0.75.em)
        HtmlSubset.Style.Highlight -> SpanStyle(background = colors.tint)
        HtmlSubset.Style.Keyboard -> SpanStyle(fontFamily = FontFamily.Monospace, background = colors.tint)
    }

/** The block of properties at the top of a note, as written, set apart from its text. */
@Composable
internal fun PropertiesBox(properties: String) {
    Text(
        text = properties,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                .padding(12.dp),
    )
}

/** A block of HTML: a `<details>` summary in bold with what it holds, and anything else as text. */
@Composable
internal fun HtmlBlock(model: MarkdownComponentModel) {
    val block =
        remember(model.node, model.content) {
            HtmlSubset.block(model.content.substring(model.node.startOffset, model.node.endOffset))
        } ?: return
    Column {
        block.summary?.let {
            Text(it, style = model.typography.paragraph.copy(fontWeight = FontWeight.Bold))
        }
        if (block.text.isNotEmpty()) Text(block.text, style = model.typography.paragraph)
    }
}

/** A paragraph of footnote definitions, one numbered line each. */
@Composable
internal fun FootnoteDefinitions(
    model: MarkdownComponentModel,
    definitions: List<Footnotes.Definition>,
) {
    val numbers = remember(model.content) { Footnotes.numbers(model.content) }
    val settings = annotatorSettings()
    val style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    Column {
        for (definition in definitions) {
            val words =
                model.node.children.filter {
                    it.startOffset >= definition.text.first && it.endOffset <= definition.text.last + 1
                }
            Text(
                text =
                    buildAnnotatedString {
                        append("${numbers[definition.label] ?: definition.label}. ")
                        buildMarkdownAnnotatedString(
                            model.content,
                            words.dropWhile(::isSpace).dropLastWhile(::isSpace),
                            settings,
                        )
                    },
                style = style,
            )
        }
    }
}

/**
 * An Obsidian callout: a bar, a title and what the quote holds, in the look of GitHub's alerts. [first] is the
 * quote's first paragraph, whose first line is the marker.
 */
@Composable
internal fun Callout(
    model: MarkdownComponentModel,
    head: Callouts.Head,
    first: ASTNode,
    components: MarkdownComponents,
) {
    val accent = LocalMarkdownColors.current.alert.colorFor(head.type)
    val icon = LocalMarkdownAlertIcons.current.iconFor(head.type)
    val settings = annotatorSettings()
    Column(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                val x = 2.dp.toPx()
                drawLine(accent, Offset(x, 0f), Offset(x, size.height), strokeWidth = 4.dp.toPx())
            }.padding(start = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(MarkdownPlain.strip(head.title), style = model.typography.paragraph, color = accent)
        }
        val rest = first.children.dropWhile { it.type != MarkdownTokenTypes.EOL }.dropWhile(::isSpace)
        if (rest.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                buildAnnotatedString { buildMarkdownAnnotatedString(model.content, rest, settings) },
                style = model.typography.paragraph,
            )
        }
        model.node.children
            .filter { it.startOffset >= first.endOffset && !isSpace(it) }
            .forEach { child ->
                Spacer(Modifier.height(4.dp))
                MarkdownElement(child, components, model.content, includeSpacer = false)
            }
    }
}

/** A line end, indent or quote mark between pieces of text. */
private fun isSpace(node: ASTNode): Boolean =
    node.type == MarkdownTokenTypes.EOL ||
        node.type == MarkdownTokenTypes.WHITE_SPACE ||
        node.type == MarkdownTokenTypes.BLOCK_QUOTE

package com.mowtiie.writa.core.ui.markdown

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.compose.LocalMarkdownA11yLabels
import com.mikepenz.markdown.compose.LocalMarkdownAlertIcons
import com.mikepenz.markdown.compose.LocalMarkdownColors
import com.mikepenz.markdown.compose.LocalMarkdownTypography
import com.mikepenz.markdown.compose.MarkdownElement
import com.mikepenz.markdown.compose.components.MarkdownComponentModel
import com.mikepenz.markdown.compose.components.MarkdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownHeader
import com.mikepenz.markdown.model.MarkdownAlertType
import com.mikepenz.markdown.utils.findAlertType
import com.mowtiie.writa.core.ui.LocalDisplayPrefs
import org.intellij.markdown.IElementType
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMTokenTypes

/*
 * The blocks that set themselves apart: headings, rules, quotes and alerts, and the column that spaces a block's
 * children as [gapsAbove] says.
 */

/** [gap] as it is at the chosen text size. */
@Composable
internal fun scaled(gap: Dp): Dp = gap * LocalDisplayPrefs.current.textSize.scale

/** [nodes] one under the other, spaced; what draws nothing is left out. */
@Composable
internal fun ColumnScope.Blocks(
    nodes: List<ASTNode>,
    components: MarkdownComponents,
    content: String,
) {
    val drawn = nodes.filter { isDrawn(it.type) }
    val gaps = gapsAbove(drawn)
    drawn.forEachIndexed { index, node ->
        key(node.startOffset) {
            Spacer(Modifier.height(scaled(gaps[index])))
            MarkdownElement(node, components, content, includeSpacer = false)
        }
    }
}

/** A heading; the first two levels have a line under them, which starts a section. */
@Composable
internal fun Heading(
    model: MarkdownComponentModel,
    level: Int,
    contentType: IElementType = MarkdownTokenTypes.ATX_CONTENT,
) {
    val style =
        with(model.typography) {
            when (level) {
                1 -> h1
                2 -> h2
                3 -> h3
                4 -> h4
                5 -> h5
                else -> h6
            }
        }
    Column(Modifier.fillMaxWidth()) {
        MarkdownHeader(model.content, model.node, style, contentType)
        if (level <= 2) {
            HorizontalDivider(Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** A `---` in the note: short and centred, so it is not taken for a heading's line. */
@Composable
internal fun Rule() {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        HorizontalDivider(
            Modifier.width(RuleWidth),
            thickness = 2.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

/** A tinted block with a rounded bar of [accent] down its start: quotes, callouts and alerts. */
@Composable
internal fun TintedBlock(
    accent: Color,
    fill: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(fill)
            .drawBehind {
                val inset = BarInset.toPx()
                val width = BarWidth.toPx()
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(inset, inset),
                    size = Size(width, size.height - 2 * inset),
                    cornerRadius = CornerRadius(width / 2),
                )
            }.padding(start = 24.dp, top = 12.dp, end = 16.dp, bottom = 12.dp),
        content = content,
    )
}

/** A quote: its text quieter than the note's, on a tint. */
@Composable
internal fun Quote(
    model: MarkdownComponentModel,
    components: MarkdownComponents,
) {
    val label = LocalMarkdownA11yLabels.current.blockquote
    TintedBlock(
        accent = MaterialTheme.colorScheme.primary,
        fill = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.semantics { contentDescription = label },
    ) {
        CompositionLocalProvider(LocalMarkdownTypography provides writaTypography(quiet = true)) {
            Blocks(model.node.children, components, model.content)
        }
    }
}

/** A tint of a callout's own colour. */
internal fun calloutFill(accent: Color): Color = accent.copy(alpha = 0.1f)

/** The title row of a callout or an alert: its icon and title in its colour. */
@Composable
internal fun CalloutTitle(
    type: MarkdownAlertType,
    title: String,
) {
    val accent = LocalMarkdownColors.current.alert.colorFor(type)
    val icon = LocalMarkdownAlertIcons.current.iconFor(type)
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            title,
            style = LocalMarkdownTypography.current.paragraph.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
        )
    }
}

/** A GitHub alert (`> [!NOTE]`), in the same block as a callout. */
@Composable
internal fun Alert(
    model: MarkdownComponentModel,
    components: MarkdownComponents,
) {
    val type = model.node.findAlertType(model.content) ?: MarkdownAlertType.NOTE
    val accent = LocalMarkdownColors.current.alert.colorFor(type)
    val label = LocalMarkdownA11yLabels.current.alert(type.title)
    TintedBlock(accent, calloutFill(accent), Modifier.semantics { contentDescription = label }) {
        CalloutTitle(type, type.title)
        val body =
            model.node.children
                .dropWhile { it.type != GFMTokenTypes.ALERT_TITLE }
                .drop(1)
        if (body.any { isDrawn(it.type) }) {
            Spacer(Modifier.height(4.dp))
            Blocks(body, components, model.content)
        }
    }
}

private val RuleWidth = 96.dp
private val BarInset = 8.dp
private val BarWidth = 4.dp

package com.mowtiie.writa.core.ui.markdown

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.annotator.annotatorSettings
import com.mikepenz.markdown.annotator.buildMarkdownAnnotatedString
import com.mowtiie.writa.core.ui.LocalShortcuts
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_edit
import com.mowtiie.writa.shared.generated.resources.table_edit
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes
import org.intellij.markdown.flavours.gfm.GFMTokenTypes
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Opens the table editor for the table that starts at the given offset in the note; true if one was there. Provided by
 * the note's editor; without it, formatted tables are read-only.
 */
val LocalTableEdit = staticCompositionLocalOf<((offset: Int) -> Boolean)?> { null }

/** How a table column's text lines up, from its `---`, `:---:` or `---:` under the header. */
enum class ColumnAlignment { Start, Center, End }

/** A GitHub table: its header's cells, its rows' cells (each as long as the header), and each column's alignment. */
internal class TableModel(
    val header: List<ASTNode?>,
    val rows: List<List<ASTNode?>>,
    val alignments: List<ColumnAlignment>,
) {
    val columns: Int get() = header.size

    companion object {
        /**
         * The table at [node] in [content]. A row with fewer cells than the header gets empty ones, and cells past the
         * header's are dropped, as GitHub does.
         */
        fun of(
            content: String,
            node: ASTNode,
        ): TableModel {
            val header =
                node.children
                    .firstOrNull { it.type == GFMElementTypes.HEADER }
                    ?.let(::cells)
                    .orEmpty()
            val columns = header.size
            val rows =
                node.children
                    .filter { it.type == GFMElementTypes.ROW }
                    .map { row -> cells(row).let { it + List(maxOf(0, columns - it.size)) { null } }.take(columns) }
            return TableModel(header, rows, alignments(content, node, columns))
        }

        private fun cells(row: ASTNode): List<ASTNode?> = row.children.filter { it.type == GFMTokenTypes.CELL }

        /** The alignments, read from the table's second line (`| --- | :---: | ---: |`). */
        internal fun alignments(
            content: String,
            node: ASTNode,
            columns: Int,
        ): List<ColumnAlignment> {
            val separator =
                content
                    .substring(node.startOffset, node.endOffset)
                    .lineSequence()
                    .drop(1)
                    .firstOrNull()
                    .orEmpty()
            val parts =
                separator
                    .trim()
                    .removePrefix("|")
                    .removeSuffix("|")
                    .split('|')
                    .map { it.trim() }
            return List(columns) { index ->
                val part = parts.getOrNull(index).orEmpty()
                when {
                    part.startsWith(':') && part.endsWith(':') && part.length > 1 -> ColumnAlignment.Center
                    part.endsWith(':') -> ColumnAlignment.End
                    else -> ColumnAlignment.Start
                }
            }
        }
    }
}

/**
 * A table, drawn by Writa rather than the library: each column as wide as its widest cell (up to [MaxColumnWidth],
 * where its text wraps), stretched to fill the column when narrower, and scrolling sideways when wider, with a thin bar
 * showing there is more. The header is set apart by its weight and background, rows by lines. Cells keep their
 * formatting and links, and line up as their column's `:` say.
 */
@Composable
internal fun MarkdownTableBlock(
    content: String,
    node: ASTNode,
) {
    val table = remember(content, node) { TableModel.of(content, node) }
    if (table.columns == 0) return
    val settings = annotatorSettings()
    val body = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface)
    val headerStyle = body.copy(fontWeight = FontWeight.SemiBold)

    fun text(
        cell: ASTNode?,
        style: TextStyle,
    ): AnnotatedString =
        cell?.let { trimmed(content.buildMarkdownAnnotatedString(it, style, settings)) } ?: AnnotatedString("")

    val lines = MaterialTheme.colorScheme.outlineVariant
    val headerFill = MaterialTheme.colorScheme.surfaceContainerHigh
    val bar = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    val scroll = rememberScrollState()
    // Editable where a note's editor offers it: the phone taps the table, the desktop's Edit shows on hover.
    val edit = LocalTableEdit.current
    val desktop = LocalShortcuts.current != null
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    val editLabel = stringResource(Res.string.table_edit)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .hoverable(hover)
            .then(
                if (edit != null && !desktop) {
                    Modifier.clickable(onClickLabel = editLabel) { edit(node.startOffset) }
                } else {
                    Modifier
                },
            ),
    ) {
        val shape = RoundedCornerShape(12.dp)
        val fill = maxWidth
        Box(
            Modifier
                .clip(shape)
                .border(1.dp, lines, shape)
                .scrollBar(scroll, bar),
        ) {
            val rowTops = remember { IntArrayHolder() }
            TableLayout(
                columns = table.columns,
                fillWidth = fill,
                rowTops = rowTops,
                modifier =
                    Modifier
                        .horizontalScroll(scroll)
                        .drawWithContent {
                            val tops = rowTops.values
                            if (tops.size > 1) {
                                drawRect(headerFill, size = Size(size.width, tops[1].toFloat()))
                                for (top in tops.drop(1)) {
                                    drawLine(lines, Offset(0f, top.toFloat()), Offset(size.width, top.toFloat()))
                                }
                            }
                            drawContent()
                        },
            ) {
                val all = listOf(table.header) + table.rows
                for ((rowIndex, row) in all.withIndex()) {
                    for ((column, cell) in row.withIndex()) {
                        val style = if (rowIndex == 0) headerStyle else body
                        Text(
                            text = text(cell, style),
                            style = style,
                            textAlign =
                                when (table.alignments[column]) {
                                    ColumnAlignment.Start -> TextAlign.Start
                                    ColumnAlignment.Center -> TextAlign.Center
                                    ColumnAlignment.End -> TextAlign.End
                                },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
        if (edit != null && desktop && hovered) {
            FilledTonalIconButton(
                onClick = { edit(node.startOffset) },
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(32.dp),
            ) {
                Icon(
                    painterResource(Res.drawable.ic_edit),
                    contentDescription = editLabel,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Each row's top, written while measuring and read while drawing the same frame. */
private class IntArrayHolder {
    var values: List<Int> = emptyList()
}

/** The widest a column gets before its text wraps. */
private val MaxColumnWidth = 280.dp

/** The narrowest a column gets, so a one-letter column stays easy to click and read. */
private val MinColumnWidth = 56.dp

/**
 * The cells, row by row ([columns] to a row), in a grid: a column as wide as its widest cell between [MinColumnWidth]
 * and [MaxColumnWidth], a row as tall as its tallest cell. When the columns add up to less than [fillWidth], each is
 * widened in proportion to fill it.
 */
@Composable
private fun TableLayout(
    columns: Int,
    fillWidth: Dp,
    rowTops: IntArrayHolder,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content, modifier) { measurables, _ ->
        val rows = measurables.size / columns
        val minColumn = MinColumnWidth.roundToPx()
        val maxColumn = MaxColumnWidth.roundToPx()
        val widths =
            IntArray(columns) { column ->
                (0 until rows)
                    .maxOf { row -> measurables[row * columns + column].maxIntrinsicWidth(Constraints.Infinity) }
                    .coerceIn(minColumn, maxColumn)
            }
        val natural = widths.sum()
        val target = fillWidth.roundToPx()
        if (natural in 1 until target) {
            var left = target
            for (column in 0 until columns) {
                widths[column] =
                    if (column == columns - 1) left else (widths[column].toLong() * target / natural).toInt()
                left -= widths[column]
            }
        }
        val placeables =
            measurables.mapIndexed { index, cell ->
                cell.measure(
                    Constraints.fixedWidth(
                        widths[
                            index %
                                columns,
                        ],
                    ),
                )
            }
        val heights = IntArray(rows) { row -> (0 until columns).maxOf { placeables[row * columns + it].height } }
        val tops = heights.runningFold(0) { top, height -> top + height }
        rowTops.values = tops.dropLast(1)
        layout(widths.sum(), tops.last()) {
            for ((index, placeable) in placeables.withIndex()) {
                val row = index / columns
                val column = index % columns
                placeable.place(widths.take(column).sum(), tops[row])
            }
        }
    }
}

/** A thin bar along the bottom while [scroll] has more to show sideways, its length and place as the scroll's. */
private fun Modifier.scrollBar(
    scroll: ScrollState,
    color: Color,
): Modifier =
    drawWithContent {
        drawContent()
        val max = scroll.maxValue
        if (max <= 0 || max == Int.MAX_VALUE) return@drawWithContent
        val visible = size.width
        val total = visible + max
        val length = visible * visible / total
        val start = (visible - length) * scroll.value / max
        val thickness = 3.dp.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(start, size.height - thickness - 2.dp.toPx()),
            size = Size(length, thickness),
            cornerRadius = CornerRadius(thickness / 2),
        )
    }

/** [text] without the spaces around a cell's content (`| Rent |` reads "Rent", not " Rent "). */
private fun trimmed(text: AnnotatedString): AnnotatedString {
    val start = text.indexOfFirst { !it.isWhitespace() }
    if (start < 0) return AnnotatedString("")
    val end = text.indexOfLast { !it.isWhitespace() } + 1
    return text.subSequence(start, end)
}

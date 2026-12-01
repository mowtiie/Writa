package com.mowtiie.writa.feature.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollField
import androidx.compose.material3.ScrollFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberScrollFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.core.ui.LocalShortcuts
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_add
import com.mowtiie.writa.shared.generated.resources.ic_remove
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.table_columns
import com.mowtiie.writa.shared.generated.resources.table_fewer
import com.mowtiie.writa.shared.generated.resources.table_insert
import com.mowtiie.writa.shared.generated.resources.table_more
import com.mowtiie.writa.shared.generated.resources.table_rows
import com.mowtiie.writa.shared.generated.resources.table_size
import com.mowtiie.writa.shared.generated.resources.table_size_range
import com.mowtiie.writa.shared.generated.resources.table_size_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The grid's size on the desktop: hovering picks up to this many columns and rows; the steppers go further. */
private const val GRID = 8
private const val MAX_COLUMNS = 12
private const val MAX_ROWS = 50

/**
 * How big a new table is: columns and rows (under the header). On the desktop a grid to hover and click, as Typora and
 * Google Docs have, and steppers under it for larger sizes or the keyboard; on the phone, two Material scroll fields
 * (wheels to flick, as in its time picker). [onPick] gets the columns and the rows.
 */
@Composable
internal fun TableSizeDialog(
    onPick: (columns: Int, rows: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var columns by remember { mutableIntStateOf(3) }
    var rows by remember { mutableIntStateOf(2) }
    val desktop = LocalShortcuts.current != null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.table_size_title)) },
        text = {
            DialogContent {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (desktop) {
                        SizeGrid(
                            columns = columns,
                            rows = rows,
                            onHover = { c, r ->
                                columns = c
                                rows = r
                            },
                            onPick = onPick,
                        )
                    }
                    if (desktop) {
                        Text(
                            stringResource(Res.string.table_size, columns, rows),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Stepper(Res.string.table_columns, columns, 1..MAX_COLUMNS) { columns = it }
                        Stepper(Res.string.table_rows, rows, 1..MAX_ROWS) { rows = it }
                    } else {
                        SizeWheels(columns, rows, onColumns = { columns = it }, onRows = { rows = it })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(columns, rows) }) { Text(stringResource(Res.string.table_insert)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) }
        },
    )
}

/** Squares to hover: those up to the pointer light up, and a click inserts that size. */
@Composable
private fun SizeGrid(
    columns: Int,
    rows: Int,
    onHover: (columns: Int, rows: Int) -> Unit,
    onPick: (columns: Int, rows: Int) -> Unit,
) {
    // Screen readers and keyboards use the steppers, which say the same.
    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.clearAndSetSemantics {}) {
        for (row in 1..GRID) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (column in 1..GRID) {
                    val hover = remember { MutableInteractionSource() }
                    val hovered by hover.collectIsHoveredAsState()
                    LaunchedEffect(hovered) { if (hovered) onHover(column, row) }
                    val lit = column <= columns && row <= rows
                    val edge = if (lit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color =
                            if (lit) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                        border =
                            BorderStroke(1.dp, edge),
                        modifier =
                            Modifier
                                .size(22.dp)
                                .hoverable(hover)
                                .clickable { onPick(column, row) },
                    ) {}
                }
            }
        }
    }
}

/** A number with − and + beside it, kept to [range]. */
@Composable
private fun Stepper(
    label: StringResource,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit,
) {
    val name = stringResource(label)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        val fewer = stringResource(Res.string.table_fewer, name)
        TooltipIconButton(label = fewer, onClick = { onChange(value - 1) }, enabled = value > range.first) {
            Icon(painterResource(Res.drawable.ic_remove), contentDescription = fewer)
        }
        Box(Modifier.width(40.dp), contentAlignment = Alignment.Center) {
            Text(
                value.toString(),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { contentDescription = "$name $value" },
            )
        }
        val more = stringResource(Res.string.table_more, name)
        TooltipIconButton(label = more, onClick = { onChange(value + 1) }, enabled = value < range.last) {
            Icon(painterResource(Res.drawable.ic_add), contentDescription = more)
        }
        Box(Modifier.padding(end = 4.dp))
    }
}

/** The phone's size: columns × rows on two scroll fields, each named under it. */
@Composable
private fun SizeWheels(
    columns: Int,
    rows: Int,
    onColumns: (Int) -> Unit,
    onRows: (Int) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Wheel(Res.string.table_columns, columns, MAX_COLUMNS, onColumns)
        Text(
            "\u00d7",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.clearAndSetSemantics {},
        )
        Wheel(Res.string.table_rows, rows, MAX_ROWS, onRows)
    }
}

/** One scroll field of 1 to [max] ([ScrollField] counts its options from 0), with its name under it. */
@Composable
private fun Wheel(
    label: StringResource,
    value: Int,
    max: Int,
    onChange: (Int) -> Unit,
) {
    val name = stringResource(label)
    val state = rememberScrollFieldState(itemCount = max, index = value - 1)
    val current by rememberUpdatedState(onChange)
    LaunchedEffect(state) { snapshotFlow { state.selectedOption }.collect { current(it + 1) } }
    val colors = ScrollFieldDefaults.colors()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        ScrollField(
            state = state,
            // The wheel wraps around, so its range is said as well.
            contentDescription = stringResource(Res.string.table_size_range, name, max),
            // Material's height: the dialog's body scrolls, so it would otherwise be measured without a limit.
            modifier = Modifier.width(96.dp).height(ScrollFieldDefaults.ScrollFieldHeight),
            colors = colors,
            fieldAccessibilityDescription = { index -> (index + 1).toString() },
        ) { index, selected, enabled ->
            Text(
                (index + 1).toString(),
                style =
                    if (selected) {
                        MaterialTheme.typography.displayMedium
                    } else {
                        MaterialTheme.typography.headlineSmall
                    },
                color =
                    when {
                        !enabled && selected -> colors.disabledSelectedContentColor
                        !enabled -> colors.disabledContentColor
                        selected -> colors.selectedContentColor
                        else -> colors.contentColor
                    },
            )
        }
        Text(
            name,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            // Clear of the next number, which peeks past the field's edge.
            modifier = Modifier.padding(top = 12.dp).clearAndSetSemantics {},
        )
    }
}

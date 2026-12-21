package com.mowtiie.writa.feature.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.core.ui.LocalShortcuts
import com.mowtiie.writa.core.ui.OnShortcut
import com.mowtiie.writa.core.ui.Shortcut
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.TopBarTitle
import com.mowtiie.writa.core.ui.markdown.ColumnAlignment
import com.mowtiie.writa.core.ui.markdown.TableDocument
import com.mowtiie.writa.core.ui.menuItemIcon
import com.mowtiie.writa.core.ui.menuItemTick
import com.mowtiie.writa.core.ui.withFullWidth
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.editor_keep_editing
import com.mowtiie.writa.shared.generated.resources.ic_add
import com.mowtiie.writa.shared.generated.resources.ic_check
import com.mowtiie.writa.shared.generated.resources.ic_close
import com.mowtiie.writa.shared.generated.resources.ic_copy
import com.mowtiie.writa.shared.generated.resources.ic_delete
import com.mowtiie.writa.shared.generated.resources.ic_more_horiz
import com.mowtiie.writa.shared.generated.resources.table_add_column
import com.mowtiie.writa.shared.generated.resources.table_add_row
import com.mowtiie.writa.shared.generated.resources.table_align_center
import com.mowtiie.writa.shared.generated.resources.table_align_end
import com.mowtiie.writa.shared.generated.resources.table_align_start
import com.mowtiie.writa.shared.generated.resources.table_cancel
import com.mowtiie.writa.shared.generated.resources.table_cell
import com.mowtiie.writa.shared.generated.resources.table_column_menu
import com.mowtiie.writa.shared.generated.resources.table_copied_csv
import com.mowtiie.writa.shared.generated.resources.table_copy_csv
import com.mowtiie.writa.shared.generated.resources.table_delete_column
import com.mowtiie.writa.shared.generated.resources.table_delete_row
import com.mowtiie.writa.shared.generated.resources.table_discard
import com.mowtiie.writa.shared.generated.resources.table_discard_title
import com.mowtiie.writa.shared.generated.resources.table_done
import com.mowtiie.writa.shared.generated.resources.table_editor_title
import com.mowtiie.writa.shared.generated.resources.table_header_cell
import com.mowtiie.writa.shared.generated.resources.table_insert_above
import com.mowtiie.writa.shared.generated.resources.table_insert_below
import com.mowtiie.writa.shared.generated.resources.table_insert_left
import com.mowtiie.writa.shared.generated.resources.table_insert_right
import com.mowtiie.writa.shared.generated.resources.table_move_down
import com.mowtiie.writa.shared.generated.resources.table_move_left
import com.mowtiie.writa.shared.generated.resources.table_move_right
import com.mowtiie.writa.shared.generated.resources.table_move_up
import com.mowtiie.writa.shared.generated.resources.table_row_menu
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** How wide a cell is in the table editor; its text scrolls inside when longer. */
private val CellWidth = 168.dp

/** The room on the left for each row's ⋯. */
private val RowHandleWidth = 40.dp

/**
 * The table editor: [initial]'s cells as a grid to type in, the header on top. Each column has a ⋯ above it (align,
 * insert, move, delete) and each row one beside it (insert, move, delete); Add row and Add column grow the table.
 * Done hands back the table ([onDone]), which the note gets as lined-up Markdown; Cancel or Esc leaves the note as it
 * was, asking first when something changed. Full screen on the phone, a dialog on the desktop.
 */
@Composable
internal fun TableEditorDialog(
    initial: TableDocument,
    onDone: (TableDocument) -> Unit,
    onCancel: () -> Unit,
    onCopy: ((TableDocument) -> Unit)? = null,
) {
    var table by remember(initial) { mutableStateOf(initial) }
    var asking by remember { mutableStateOf(false) }
    val cancel = { if (table == initial) onCancel() else asking = true }
    val desktop = LocalShortcuts.current != null
    OnShortcut(Shortcut.Close, enabled = !asking) { cancel() }

    Dialog(
        onDismissRequest = cancel,
        properties = DialogProperties(dismissOnClickOutside = false).withFullWidth(),
    ) {
        Surface(
            shape = if (desktop) RoundedCornerShape(28.dp) else RoundedCornerShape(0.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier =
                if (desktop) {
                    Modifier.sizeIn(maxWidth = 960.dp, maxHeight = 680.dp).fillMaxWidth(0.9f).fillMaxSize(0.85f)
                } else {
                    Modifier.fillMaxSize()
                },
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp),
                ) {
                    val cancelLabel = stringResource(Res.string.table_cancel)
                    TooltipIconButton(label = cancelLabel, onClick = cancel) {
                        Icon(painterResource(Res.drawable.ic_close), contentDescription = cancelLabel)
                    }
                    TopBarTitle(
                        stringResource(Res.string.table_editor_title),
                        Modifier.weight(1f).padding(start = 8.dp),
                    )
                    if (onCopy != null) {
                        // A tick for a moment says it's copied.
                        var copied by remember { mutableStateOf(false) }
                        LaunchedEffect(copied) {
                            if (copied) {
                                delay(2000)
                                copied = false
                            }
                        }
                        val copyLabel =
                            stringResource(if (copied) Res.string.table_copied_csv else Res.string.table_copy_csv)
                        TooltipIconButton(label = copyLabel, onClick = {
                            onCopy(table)
                            copied = true
                        }) {
                            Icon(
                                painterResource(if (copied) Res.drawable.ic_check else Res.drawable.ic_copy),
                                contentDescription = copyLabel,
                            )
                        }
                    }
                    Button(onClick = { onDone(table) }, modifier = Modifier.padding(end = 8.dp)) {
                        Text(stringResource(Res.string.table_done))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TableGrid(table, onChange = { table = it }, modifier = Modifier.weight(1f))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                ) {
                    OutlinedButton(onClick = { table = table.withRowAt(table.rows.size) }) {
                        Icon(
                            painterResource(Res.drawable.ic_add),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(stringResource(Res.string.table_add_row), Modifier.padding(start = 8.dp))
                    }
                    OutlinedButton(onClick = { table = table.withColumnAt(table.columns) }) {
                        Icon(
                            painterResource(Res.drawable.ic_add),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(stringResource(Res.string.table_add_column), Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
    }

    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(Res.string.table_discard_title)) },
            confirmButton = {
                TextButton(onClick = {
                    asking = false
                    onCancel()
                }) { Text(stringResource(Res.string.table_discard)) }
            },
            dismissButton = {
                TextButton(onClick = { asking = false }) { Text(stringResource(Res.string.editor_keep_editing)) }
            },
            text = { DialogContent {} },
        )
    }
}

/** The cells, scrolling both ways: the columns' ⋯ on top, then the header, then the rows, each with its ⋯. */
@Composable
private fun TableGrid(
    table: TableDocument,
    onChange: (TableDocument) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState())) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.width(RowHandleWidth))
                for (column in 0 until table.columns) {
                    Box(Modifier.width(CellWidth), contentAlignment = Alignment.Center) {
                        ColumnMenu(table, column, onChange)
                    }
                }
            }
            CellRow(table, row = -1, cells = table.header, onChange = onChange)
            for ((row, cells) in table.rows.withIndex()) {
                CellRow(table, row, cells, onChange)
            }
        }
    }
}

@Composable
private fun CellRow(
    table: TableDocument,
    row: Int,
    cells: List<String>,
    onChange: (TableDocument) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(RowHandleWidth), contentAlignment = Alignment.Center) {
            if (row >= 0) RowMenu(table, row, onChange)
        }
        for ((column, text) in cells.withIndex()) {
            Cell(
                text = text,
                header = row < 0,
                alignment = table.alignments[column],
                label =
                    if (row < 0) {
                        stringResource(Res.string.table_header_cell, column + 1)
                    } else {
                        stringResource(Res.string.table_cell, row + 1, column + 1)
                    },
                onChange = { onChange(table.withCell(row, column, it)) },
            )
        }
    }
}

/** One cell: a one-line field, the header's bold on a tinted ground, its text lined up as its column is. */
@Composable
private fun Cell(
    text: String,
    header: Boolean,
    alignment: ColumnAlignment,
    label: String,
    onChange: (String) -> Unit,
) {
    val style =
        MaterialTheme.typography.bodyLarge.copy(
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = if (header) FontWeight.SemiBold else FontWeight.Normal,
            textAlign =
                when (alignment) {
                    ColumnAlignment.Start -> TextAlign.Start
                    ColumnAlignment.Center -> TextAlign.Center
                    ColumnAlignment.End -> TextAlign.End
                },
        )
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (header) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.width(CellWidth),
    ) {
        BasicTextField(
            value = text,
            onValueChange = onChange,
            singleLine = true,
            textStyle = style,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .semantics { contentDescription = label },
        )
    }
}

/** A column's ⋯: its alignment (ticked), a column inserted beside it, moved, or deleted. */
@Composable
private fun ColumnMenu(
    table: TableDocument,
    column: Int,
    onChange: (TableDocument) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val label = stringResource(Res.string.table_column_menu, column + 1)
    Box {
        TooltipIconButton(label = label, onClick = { open = true }, modifier = Modifier.size(32.dp)) {
            Icon(painterResource(Res.drawable.ic_more_horiz), contentDescription = label)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            fun pick(change: TableDocument) {
                open = false
                onChange(change)
            }
            for ((alignment, name) in listOf(
                ColumnAlignment.Start to Res.string.table_align_start,
                ColumnAlignment.Center to Res.string.table_align_center,
                ColumnAlignment.End to Res.string.table_align_end,
            )) {
                DropdownMenuItem(
                    text = { Text(stringResource(name)) },
                    leadingIcon = menuItemTick(table.alignments[column] == alignment),
                    onClick = { pick(table.withAlignment(column, alignment)) },
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            MenuAction(Res.string.table_insert_left, icon = true) { pick(table.withColumnAt(column)) }
            MenuAction(Res.string.table_insert_right, icon = true) { pick(table.withColumnAt(column + 1)) }
            MenuAction(Res.string.table_move_left, enabled = column > 0) {
                pick(table.withColumnMoved(column, column - 1))
            }
            MenuAction(Res.string.table_move_right, enabled = column < table.columns - 1) {
                pick(table.withColumnMoved(column, column + 1))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            MenuAction(Res.string.table_delete_column, delete = true, enabled = table.columns > 1) {
                pick(table.withoutColumn(column))
            }
        }
    }
}

/** A row's ⋯: a row inserted above or below it, moved, or deleted. */
@Composable
private fun RowMenu(
    table: TableDocument,
    row: Int,
    onChange: (TableDocument) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val label = stringResource(Res.string.table_row_menu, row + 1)
    Box {
        TooltipIconButton(label = label, onClick = { open = true }, modifier = Modifier.size(32.dp)) {
            Icon(painterResource(Res.drawable.ic_more_horiz), contentDescription = label)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            fun pick(change: TableDocument) {
                open = false
                onChange(change)
            }
            MenuAction(Res.string.table_insert_above, icon = true) { pick(table.withRowAt(row)) }
            MenuAction(Res.string.table_insert_below, icon = true) { pick(table.withRowAt(row + 1)) }
            MenuAction(Res.string.table_move_up, enabled = row > 0) { pick(table.withRowMoved(row, row - 1)) }
            MenuAction(Res.string.table_move_down, enabled = row < table.rows.size - 1) {
                pick(table.withRowMoved(row, row + 1))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            MenuAction(Res.string.table_delete_row, delete = true) { pick(table.withoutRow(row)) }
        }
    }
}

/** A menu item, with the add or delete icon in front, or the same space left blank so the names line up. */
@Composable
private fun MenuAction(
    name: org.jetbrains.compose.resources.StringResource,
    icon: Boolean = false,
    delete: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(stringResource(name)) },
        leadingIcon =
            when {
                delete -> menuItemIcon(Res.drawable.ic_delete)
                icon -> menuItemIcon(Res.drawable.ic_add)
                else -> menuItemTick(false)
            },
        enabled = enabled,
        onClick = onClick,
    )
}

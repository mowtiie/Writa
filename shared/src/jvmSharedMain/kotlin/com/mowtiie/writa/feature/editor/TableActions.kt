package com.mowtiie.writa.feature.editor

import com.mowtiie.writa.core.ui.markdown.ColumnAlignment
import com.mowtiie.writa.core.ui.markdown.TableAction
import com.mowtiie.writa.core.ui.markdown.TableCell
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_align_center
import com.mowtiie.writa.shared.generated.resources.ic_align_left
import com.mowtiie.writa.shared.generated.resources.ic_align_right
import com.mowtiie.writa.shared.generated.resources.ic_table_column_add
import com.mowtiie.writa.shared.generated.resources.ic_table_column_remove
import com.mowtiie.writa.shared.generated.resources.ic_table_row_add
import com.mowtiie.writa.shared.generated.resources.ic_table_row_remove
import com.mowtiie.writa.shared.generated.resources.table_align_center
import com.mowtiie.writa.shared.generated.resources.table_align_end
import com.mowtiie.writa.shared.generated.resources.table_align_start
import com.mowtiie.writa.shared.generated.resources.table_delete_column
import com.mowtiie.writa.shared.generated.resources.table_delete_row
import com.mowtiie.writa.shared.generated.resources.table_insert_above
import com.mowtiie.writa.shared.generated.resources.table_insert_below
import com.mowtiie.writa.shared.generated.resources.table_insert_left
import com.mowtiie.writa.shared.generated.resources.table_insert_right
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/** A table action as a button or menu item: its name and icon. */
internal class TableActionButton(
    val action: TableAction,
    val label: StringResource,
    val icon: DrawableResource,
)

internal object TableActionButtons {
    val rowAbove = TableActionButton(TableAction.RowAbove, Res.string.table_insert_above, Res.drawable.ic_table_row_add)
    val rowBelow = TableActionButton(TableAction.RowBelow, Res.string.table_insert_below, Res.drawable.ic_table_row_add)
    val columnLeft =
        TableActionButton(TableAction.ColumnLeft, Res.string.table_insert_left, Res.drawable.ic_table_column_add)
    val columnRight =
        TableActionButton(TableAction.ColumnRight, Res.string.table_insert_right, Res.drawable.ic_table_column_add)
    val deleteRow =
        TableActionButton(TableAction.DeleteRow, Res.string.table_delete_row, Res.drawable.ic_table_row_remove)
    val deleteColumn =
        TableActionButton(TableAction.DeleteColumn, Res.string.table_delete_column, Res.drawable.ic_table_column_remove)
    val alignments =
        listOf(
            TableActionButton(TableAction.AlignStart, Res.string.table_align_start, Res.drawable.ic_align_left),
            TableActionButton(TableAction.AlignCenter, Res.string.table_align_center, Res.drawable.ic_align_center),
            TableActionButton(TableAction.AlignEnd, Res.string.table_align_end, Res.drawable.ic_align_right),
        )

    /** Whether [button] can act on the table at [cell]: not deleting the header row nor a table's last column. */
    fun enabled(
        button: TableActionButton,
        cell: TableCell,
    ): Boolean =
        when (button.action) {
            TableAction.DeleteRow -> cell.row >= 0
            TableAction.DeleteColumn -> cell.columns > 1
            else -> true
        }

    /** Whether [button] is the alignment [cell]'s column has. */
    fun chosen(
        button: TableActionButton,
        cell: TableCell,
    ): Boolean =
        when (button.action) {
            TableAction.AlignStart -> cell.alignment == ColumnAlignment.Start
            TableAction.AlignCenter -> cell.alignment == ColumnAlignment.Center
            TableAction.AlignEnd -> cell.alignment == ColumnAlignment.End
            else -> false
        }
}

package com.mowtiie.writa.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** One row of a [WritaMenu]. */
class MenuEntry(
    val label: String,
    val leadingIcon: (@Composable () -> Unit)? = null,
    val trailingIcon: (@Composable () -> Unit)? = null,
    val enabled: Boolean = true,
    /** Not null for a choice or a toggle: whether it is the chosen one, or on. It then has a tick in front. */
    val selected: Boolean? = null,
    val textColor: Color = Color.Unspecified,
    val textStyle: TextStyle? = null,
    /** The room inside the row; a short row needs less than Material gives. */
    val contentPadding: PaddingValues? = null,
    val modifier: Modifier = Modifier,
    val onClick: () -> Unit,
)

/**
 * A drop-down menu in Material's expressive look: [groups] of rows, each group a rounded surface of its own with a gap
 * between them. [groups] is read only while the menu shows. Choosing a row does not close the menu by itself.
 */
@Composable
fun WritaMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    groups: @Composable () -> List<List<MenuEntry>>,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
) {
    MenuSurface(expanded, onDismissRequest, modifier, offset) {
        val shown = groups().filter { it.isNotEmpty() }
        shown.forEachIndexed { index, entries ->
            MenuGroup(index, shown.size) {
                entries.forEachIndexed { row, entry -> MenuRow(entry, row, entries.size) }
            }
        }
    }
}

/**
 * The popup the groups sit in, itself unseen. It is Material's ordinary menu and not its expressive popup, which has
 * no arrow keys, scrolling or offset on the desktop.
 */
@Composable
internal fun MenuSurface(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        // Room at the sides for the groups' shadows.
        Column(Modifier.padding(horizontal = 6.dp), content = content)
    }
}

/** The [index]th of [count] groups. */
@Composable
internal fun MenuGroup(
    index: Int,
    count: Int,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (index > 0) Spacer(Modifier.height(MenuDefaults.GroupSpacing))
    DropdownMenuGroup(
        shapes = MenuDefaults.groupShape(index, count),
        // An edge: the group is nearly the colour of the pane it opens over, and shadows are lost in the dark.
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content,
    )
}

/** The [index]th of a group's [count] rows. */
@Composable
internal fun MenuRow(
    entry: MenuEntry,
    index: Int,
    count: Int,
) {
    val text: @Composable () -> Unit = {
        if (entry.textStyle != null) {
            Text(entry.label, color = entry.textColor, style = entry.textStyle)
        } else {
            Text(entry.label, color = entry.textColor)
        }
    }
    val shapes = MenuDefaults.itemShape(index, count)
    val padding = entry.contentPadding ?: MenuDefaults.DropdownMenuSelectableItemContentPadding
    if (entry.selected != null) {
        SelectableDropdownMenuItem(
            selected = entry.selected,
            onClick = entry.onClick,
            text = text,
            shapes = shapes,
            modifier = entry.modifier,
            leadingIcon = entry.leadingIcon ?: menuItemTick(false),
            selectedLeadingIcon = entry.leadingIcon ?: menuItemTick(true),
            trailingContent = entry.trailingIcon,
            enabled = entry.enabled,
            contentPadding = padding,
            // The colour Writa marks what is chosen with everywhere else.
            colors =
                MenuDefaults.selectableItemColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    selectedTrailingContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
        )
    } else {
        DropdownMenuItem(
            onClick = entry.onClick,
            text = text,
            shape = shapes.shape,
            modifier = entry.modifier,
            leadingIcon = entry.leadingIcon,
            trailingContent = entry.trailingIcon,
            enabled = entry.enabled,
            contentPadding = padding,
        )
    }
}

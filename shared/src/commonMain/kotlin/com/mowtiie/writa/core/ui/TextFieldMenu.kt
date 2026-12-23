package com.mowtiie.writa.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_chevron_right
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** One entry of a text field's right-click menu: an action, or (with [submenu]) a menu of its own. */
class TextMenuItem(
    val label: String,
    val icon: DrawableResource? = null,
    /** The key that does the same ("Ctrl+B"), shown at the item's end. */
    val keys: String? = null,
    val enabled: Boolean = true,
    /** On where the cursor is (bold text, a heading's level): the name in the accent colour, or a tick in a submenu. */
    val checked: Boolean = false,
    /** Groups of items opened beside this one, on hover, a click or →. */
    val submenu: List<List<TextMenuItem>>? = null,
    /** The submenu is a choice of one (text styles): the chosen one has a tick, the others nothing, at their end. */
    val ticks: Boolean = false,
    val onClick: () -> Unit = {},
)

/**
 * [content], a text field, with [items] in its right-click menu after the platform's Cut, Copy, Paste and Select all
 * (the desktop's). [items] is read only while the menu is open. On the phone, [content] is unchanged: its selection
 * toolbar is the system's.
 */
@Composable
expect fun TextFieldMenu(
    items: @Composable () -> List<List<TextMenuItem>>,
    content: @Composable () -> Unit,
)

/**
 * The menu itself, open at [offset] from the bottom-left of the box it is in: [groups] with a line between them, each
 * item's icon in front and its keys at its end. Choosing an item, a click outside or Esc closes it ([onDismiss]); in a submenu, Esc
 * or ← closes the submenu only.
 */
@Composable
fun TextMenuPopup(
    groups: List<List<TextMenuItem>>,
    offset: DpOffset,
    onDismiss: () -> Unit,
) {
    MenuSurface(
        expanded = true,
        onDismissRequest = onDismiss,
        offset = offset,
        modifier = Modifier.onPreviewKeyEvent { event -> closeOn(event.key, event.type, Key.Escape, onDismiss) },
    ) {
        MenuGroups(groups, onChosen = onDismiss)
    }
}

/** Rows as compact as a desktop menu's, so the whole menu fits beside the pointer. */
private val MenuRowHeight = 36.dp
private val MenuRowPadding = PaddingValues(horizontal = 12.dp)

/** Handles [closeKey] (on its press) by [close]; true for that key's press and release. */
private fun closeOn(
    key: Key,
    type: KeyEventType,
    closeKey: Key,
    close: () -> Unit,
): Boolean {
    if (key != closeKey) return false
    if (type == KeyEventType.KeyDown) close()
    return true
}

@Composable
private fun MenuGroups(
    groups: List<List<TextMenuItem>>,
    onChosen: () -> Unit,
    ticks: Boolean = false,
) {
    // At most one submenu is open: the one of the item last hovered or chosen.
    var openSubmenu by remember { mutableStateOf<TextMenuItem?>(null) }
    for ((index, group) in groups.withIndex()) {
        MenuGroup(index, groups.size) {
            group.forEachIndexed { row, item ->
                val submenu = item.submenu
                if (submenu != null) {
                    SubmenuItem(
                        item = item,
                        shape = MenuDefaults.itemShape(row, group.size).shape,
                        groups = submenu,
                        open = openSubmenu == item,
                        onOpenChange = { open -> openSubmenu = if (open) item else null },
                        onChosen = onChosen,
                    )
                } else {
                    MenuRow(
                        MenuEntry(
                            item.label,
                            leadingIcon = { ItemFront(item, ticks) },
                            trailingIcon = menuItemKeys(item.keys),
                            enabled = item.enabled,
                            contentPadding = MenuRowPadding,
                            textColor =
                                if (item.checked && !ticks) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.Unspecified
                                },
                            modifier =
                                Modifier
                                    .height(MenuRowHeight)
                                    .hovered { openSubmenu = null }
                                    .semantics { if (item.checked) selected = true },
                        ) {
                            onChosen()
                            item.onClick()
                        },
                        row,
                        group.size,
                    )
                }
            }
        }
    }
}

/** An item's front: its icon; with [ticks] (a submenu of choices), a tick on the chosen one and a blank on the rest. */
@Composable
private fun ItemFront(
    item: TextMenuItem,
    ticks: Boolean,
) {
    if (ticks) {
        menuItemTick(item.checked)()
    } else {
        Box(Modifier.size(24.dp)) { item.icon?.let { Icon(painterResource(it), contentDescription = null) } }
    }
}

/** An item with a › that opens [groups] beside it; its choices close every menu. */
@Composable
private fun SubmenuItem(
    item: TextMenuItem,
    shape: Shape,
    groups: List<List<TextMenuItem>>,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onChosen: () -> Unit,
) {
    var width by remember { mutableIntStateOf(0) }
    var height by remember { mutableIntStateOf(0) }
    Box(
        Modifier.onSizeChanged {
            width = it.width
            height = it.height
        },
    ) {
        DropdownMenuItem(
            shape = shape,
            contentPadding = MenuRowPadding,
            text = { Text(item.label) },
            leadingIcon = { ItemFront(item, ticks = false) },
            trailingContent = {
                Icon(painterResource(Res.drawable.ic_chevron_right), contentDescription = null)
            },
            enabled = item.enabled,
            onClick = { onOpenChange(true) },
            modifier =
                Modifier
                    .height(MenuRowHeight)
                    .hovered { onOpenChange(true) }
                    .onPreviewKeyEvent { event ->
                        closeOn(event.key, event.type, Key.DirectionRight) { onOpenChange(true) }
                    },
        )
        // Beside the item, its top at the item's top (a menu opens below its anchor).
        val offset = with(LocalDensity.current) { DpOffset(width.toDp(), -height.toDp()) }
        MenuSurface(
            expanded = open,
            onDismissRequest = { onOpenChange(false) },
            offset = offset,
            modifier =
                Modifier.onPreviewKeyEvent { event ->
                    closeOn(event.key, event.type, Key.Escape) { onOpenChange(false) } ||
                        closeOn(event.key, event.type, Key.DirectionLeft) { onOpenChange(false) }
                },
        ) {
            MenuGroups(groups, onChosen = onChosen, ticks = item.ticks)
        }
    }
}

/** Runs [onEnter] when the pointer comes over this (a mouse's hover). */
@Composable
private fun Modifier.hovered(onEnter: () -> Unit): Modifier {
    val current by rememberUpdatedState(onEnter)
    return pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                if (awaitPointerEvent().type == PointerEventType.Enter) current()
            }
        }
    }
}

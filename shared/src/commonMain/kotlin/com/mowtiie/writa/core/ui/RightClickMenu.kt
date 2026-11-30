package com.mowtiie.writa.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** How far in from an item's start the keyboard opens its menu. */
private val KeyboardInset = 16.dp

/** One entry of a [RightClickMenu]. */
class RightClickItem(
    val label: String,
    val icon: DrawableResource? = null,
    /** The key that does the same, shown at the item's end ("Delete"). */
    val shortcut: String? = null,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/**
 * [content] with a menu of [items] that a right-click opens where the pointer is (the desktop's), and the Menu key or
 * Shift+F10 at the item's start while it has the focus. It is the desktop's one way to an item's actions (there is no
 * swipe there). Choosing an item, a click outside or Esc closes it. Where the desktop's keyboard and mouse conventions don't apply (the phone has no
 * [LocalShortcuts]), this is just [content], unchanged: there the same actions are on the swipe and the long press.
 */
@Composable
fun RightClickMenu(
    items: List<RightClickItem>,
    content: @Composable () -> Unit,
) {
    if (LocalShortcuts.current == null) {
        content()
        return
    }
    var open by remember { mutableStateOf(false) }
    var at by remember { mutableStateOf(Offset.Zero) }
    var height by remember { mutableIntStateOf(0) }
    val current by rememberUpdatedState(items)
    val keyboardAt = with(LocalDensity.current) { Offset(KeyboardInset.toPx(), height.toFloat()) }
    Box(
        Modifier
            .onSizeChanged { height = it.height }
            // From the keyboard, below the item's start (keys reach here from the item that has the focus).
            .onKeyEvent { event ->
                val menuKey =
                    event.key == Key.Menu || (event.key == Key.F10 && event.isShiftPressed && !event.isCtrlPressed)
                if (!menuKey || current.isEmpty()) return@onKeyEvent false
                if (event.type == KeyEventType.KeyDown) {
                    at = keyboardAt
                    open = true
                }
                true
            }.pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed &&
                            current.isNotEmpty()
                        ) {
                            at = event.changes.first().position
                            open = true
                            // Not a press on the content: a right-click is not a click or the start of a long press.
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            },
    ) {
        content()
        // The menu is placed below its anchor; moved up by the anchor's height, it opens at the pointer.
        val offset = with(LocalDensity.current) { DpOffset(at.x.toDp(), (at.y - height).toDp()) }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            offset = offset,
            // Esc closes it from any of its items, whether the platform's popup does or not.
            modifier =
                Modifier.onPreviewKeyEvent { event ->
                    if (event.key != Key.Escape) return@onPreviewKeyEvent false
                    if (event.type == KeyEventType.KeyDown) open = false
                    true
                },
        ) {
            for (item in current) {
                DropdownMenuItem(
                    text = { Text(item.label) },
                    leadingIcon = item.icon?.let { icon -> { Icon(painterResource(icon), contentDescription = null) } },
                    trailingIcon =
                        item.shortcut?.let { keys ->
                            {
                                Text(
                                    keys,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                    enabled = item.enabled,
                    onClick = {
                        open = false
                        item.onClick()
                    },
                )
            }
        }
    }
}

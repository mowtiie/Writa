// The platform text menu hook (LocalTextContextMenu) is still experimental in foundation 1.13.
@file:OptIn(ExperimentalFoundationApi::class)

package com.mowtiie.writa.core.ui

import androidx.compose.foundation.ContextMenuState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.LocalTextContextMenu
import androidx.compose.foundation.text.TextContextMenu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.editor_copy
import com.mowtiie.writa.shared.generated.resources.editor_cut
import com.mowtiie.writa.shared.generated.resources.editor_paste
import com.mowtiie.writa.shared.generated.resources.editor_select_all
import com.mowtiie.writa.shared.generated.resources.ic_copy
import com.mowtiie.writa.shared.generated.resources.ic_cut
import com.mowtiie.writa.shared.generated.resources.ic_paste
import com.mowtiie.writa.shared.generated.resources.ic_select_all
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * The text field's menu becomes [TextMenuPopup]: Cut, Copy, Paste and Select all (each there only when it would do
 * something), then [items]. A right-click selects the word under the pointer first, as the platform's menu did, so
 * formatting acts on it; the Menu key or Shift+F10 opens it at the field's start.
 */
@Composable
actual fun TextFieldMenu(
    items: @Composable () -> List<List<TextMenuItem>>,
    content: @Composable () -> Unit,
) {
    val current by rememberUpdatedState(items)
    val menu = remember { FormattingTextMenu { current } }
    CompositionLocalProvider(LocalTextContextMenu provides menu, content = content)
}

private class FormattingTextMenu(
    private val items: () -> @Composable () -> List<List<TextMenuItem>>,
) : TextContextMenu {
    @Composable
    override fun Area(
        textManager: TextContextMenu.TextManager,
        state: ContextMenuState,
        content: @Composable () -> Unit,
    ) {
        val keyboardAt = with(LocalDensity.current) { Offset(KEYBOARD_INSET.dp.toPx(), 0f) }
        Box(
            Modifier
                .onKeyEvent { event ->
                    val menuKey =
                        event.key == Key.Menu || (event.key == Key.F10 && event.isShiftPressed && !event.isCtrlPressed)
                    if (!menuKey) return@onKeyEvent false
                    if (event.type ==
                        KeyEventType.KeyDown
                    ) {
                        state.status = ContextMenuState.Status.Open(Rect(keyboardAt, 0f))
                    }
                    true
                }.pointerInput(state) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                val at = event.changes.first().position
                                textManager.selectWordAtPositionIfNotAlreadySelected(at)
                                state.status = ContextMenuState.Status.Open(Rect(at, 0f))
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                },
        ) {
            content()
            val status = state.status
            if (status is ContextMenuState.Status.Open) {
                val clipboard =
                    listOfNotNull(
                        textManager.cut.item(stringResource(Res.string.editor_cut), Res.drawable.ic_cut, "Ctrl+X"),
                        textManager.copy.item(stringResource(Res.string.editor_copy), Res.drawable.ic_copy, "Ctrl+C"),
                        textManager.paste.item(
                            stringResource(Res.string.editor_paste),
                            Res.drawable.ic_paste,
                            "Ctrl+V",
                        ),
                        textManager.selectAll.item(
                            stringResource(Res.string.editor_select_all),
                            Res.drawable.ic_select_all,
                            "Ctrl+A",
                        ),
                    )
                val groups = listOf(clipboard).filter { it.isNotEmpty() } + items()()
                // Anchored to the point clicked (not the whole field), so it opens there, or upward when there's no room.
                val at = status.rect.topLeft
                Box(Modifier.offset { IntOffset(at.x.roundToInt(), at.y.roundToInt()) }.size(0.dp)) {
                    TextMenuPopup(groups, DpOffset.Zero, onDismiss = { state.status = ContextMenuState.Status.Closed })
                }
            }
        }
    }
}

/** The field's [TextContextMenu.Action] as an item, greyed out while it can't run; none when the field has none. */
private fun TextContextMenu.Action?.item(
    label: String,
    icon: DrawableResource,
    keys: String,
) = this?.let { action -> TextMenuItem(label, icon, keys, enabled = action.enabled, onClick = action.execute) }

/** How far in from the field's start the keyboard opens the menu. */
private const val KEYBOARD_INSET = 16

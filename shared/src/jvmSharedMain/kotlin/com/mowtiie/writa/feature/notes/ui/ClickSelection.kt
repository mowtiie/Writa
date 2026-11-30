package com.mowtiie.writa.feature.notes.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import com.mowtiie.writa.core.ui.LocalShortcuts

/** How a click on a note asks to change the selection, from the keys held when it was pressed (the desktop's). */
internal enum class ClickSelect {
    /** A plain click: the list does what it does on the phone. */
    None,

    /** Ctrl+click: select or unselect this note. */
    Toggle,

    /** Shift+click: select every note from the last one clicked to this one. */
    Range,
}

/**
 * Remembers whether Ctrl or Shift was held when a note was pressed, for its click to read. Only where the desktop's
 * keyboard and mouse conventions apply (the desktop window provides [LocalShortcuts]); on the phone the click is
 * always [ClickSelect.None].
 */
internal class ClickKeys {
    private var pressed = ClickSelect.None

    /** What the press asked for; read once, so a later click from the keyboard (Enter) is a plain one. */
    fun take(): ClickSelect = pressed.also { pressed = ClickSelect.None }

    fun modifier(): Modifier =
        Modifier.pointerInput(this) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.type == PointerEventType.Press) {
                        val keys = event.keyboardModifiers
                        pressed =
                            when {
                                keys.isShiftPressed -> ClickSelect.Range
                                keys.isCtrlPressed -> ClickSelect.Toggle
                                else -> ClickSelect.None
                            }
                    }
                }
            }
        }
}

/** A [ClickKeys] for one note, or null on the phone. */
@Composable
internal fun rememberClickKeys(): ClickKeys? {
    val desktop = LocalShortcuts.current != null
    return remember(desktop) { if (desktop) ClickKeys() else null }
}

/**
 * [selection] with every note from [anchor] to [key] added, in [order] (the list's order). Without an anchor still
 * listed, just [key] is added.
 */
internal fun rangeSelection(
    order: List<Long>,
    selection: Set<Long>,
    anchor: Long?,
    key: Long,
): Set<Long> {
    val to = order.indexOf(key)
    if (to < 0) return selection
    val from = anchor?.let(order::indexOf)?.takeIf { it >= 0 } ?: return selection + key
    return selection + order.subList(minOf(from, to), maxOf(from, to) + 1)
}

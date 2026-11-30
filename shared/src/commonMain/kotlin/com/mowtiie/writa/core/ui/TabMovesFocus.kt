package com.mowtiie.writa.core.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/**
 * Tab and Shift+Tab move the focus to the next or the previous control instead of typing a tab. A field that takes
 * more than one line would otherwise type it and keep the focus, so a keyboard user could not leave it.
 */
fun Modifier.tabMovesFocus(focusManager: FocusManager): Modifier =
    onPreviewKeyEvent { event ->
        if (event.key != Key.Tab || event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) {
            return@onPreviewKeyEvent false
        }
        // Act on the press; swallow the release too, so the field never sees half of the key.
        if (event.type == KeyEventType.KeyDown) {
            focusManager.moveFocus(if (event.isShiftPressed) FocusDirection.Previous else FocusDirection.Next)
        }
        true
    }

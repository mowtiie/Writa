package com.mowtiie.writa.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** The widest a screen of rows (Tags, Settings) gets on the desktop. */
val ReadableWidth = 720.dp

/**
 * On the desktop ([LocalShortcuts]), a screen of rows, its top bar included, in a column no wider than
 * [ReadableWidth], centred in the window, so a toggle is not a window's width from its label. On the phone, the
 * screen as it is.
 */
@Composable
fun ReadableColumn(content: @Composable () -> Unit) {
    if (LocalShortcuts.current == null) {
        content()
        return
    }
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        Box(Modifier.widthIn(max = ReadableWidth).fillMaxWidth().fillMaxHeight()) { content() }
    }
}

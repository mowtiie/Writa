package com.mowtiie.writa.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** The widest a screen of rows (Notes, Tags, Settings) gets, on the desktop and on a tablet. */
val ReadableWidth = 720.dp

/** Whether this screen is in a column narrower than its window ([ReadableColumn]). */
val LocalNarrowedColumn = compositionLocalOf { false }

/**
 * A screen of rows, its top bar included, in a column no wider than [ReadableWidth], centred in the window, so a
 * toggle is not a window's width from its label. In a narrower window (a phone) it changes nothing.
 */
@Composable
fun ReadableColumn(content: @Composable () -> Unit) {
    BoxWithConstraints(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier.fillMaxSize().background(paneColor()),
    ) {
        CompositionLocalProvider(LocalNarrowedColumn provides (maxWidth > ReadableWidth)) {
            Box(Modifier.widthIn(max = ReadableWidth).fillMaxWidth().fillMaxHeight()) { content() }
        }
    }
}

/** The colours of a top bar in a [ReadableColumn]: narrowed, a tint when scrolled would be a box over the page. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun columnTopBarColors(): TopAppBarColors =
    if (LocalNarrowedColumn.current) {
        TopAppBarDefaults.topAppBarColors(containerColor = paneColor(), scrolledContainerColor = paneColor())
    } else {
        TopAppBarDefaults.topAppBarColors()
    }

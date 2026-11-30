package com.mowtiie.writa.core.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The background a list screen draws, when something other than the theme's: the desktop's list column beside the
 * editor is a tone darker than the editor, so the two read as separate panes (frame 01). Null on the phone.
 */
val LocalPaneColor = staticCompositionLocalOf<Color?> { null }

/** The background for a screen: [LocalPaneColor] where one is set, otherwise the theme's background. */
@Composable
@ReadOnlyComposable
fun paneColor(): Color = LocalPaneColor.current ?: MaterialTheme.colorScheme.background

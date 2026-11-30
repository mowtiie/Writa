package com.mowtiie.writa.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

/** The colours taken from the wallpaper, or null where the platform has none (desktop, Android before 12). */
@Composable
internal expect fun dynamicColorScheme(darkTheme: Boolean): ColorScheme?

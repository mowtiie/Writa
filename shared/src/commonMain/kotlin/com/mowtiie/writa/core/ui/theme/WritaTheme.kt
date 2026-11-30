package com.mowtiie.writa.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun WritaTheme(
    contrast: Contrast = Contrast.Low,
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = (if (dynamicColor) dynamicColorScheme(darkTheme) else null) ?: colorSchemeFor(contrast, darkTheme)
    MaterialTheme(colorScheme = colorScheme, content = content)
}

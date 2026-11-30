package com.mowtiie.writa.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily

@Composable
fun WritaTheme(
    contrast: Contrast = Contrast.Low,
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = (if (dynamicColor) dynamicColorScheme(darkTheme) else null) ?: colorSchemeFor(contrast, darkTheme)
    // The phone keeps Material's typography in the system's fonts; the desktop sets its bundled ones.
    val fonts = bundledFonts()
    val typography = remember(fonts) { fonts?.let { Typography().inFamily(it.text) } ?: Typography() }
    MaterialTheme(colorScheme = colorScheme, typography = typography) {
        CompositionLocalProvider(LocalSerifFont provides (fonts?.serif ?: FontFamily.Serif), content = content)
    }
}

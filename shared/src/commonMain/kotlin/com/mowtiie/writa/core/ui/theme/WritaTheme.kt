package com.mowtiie.writa.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.DisplayPrefs
import com.mowtiie.writa.core.ui.HeadingsFont
import com.mowtiie.writa.core.ui.platformMotionScheme

@Composable
fun WritaTheme(
    contrast: Contrast = Contrast.Low,
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    display: DisplayPrefs = DisplayPrefs(),
    content: @Composable () -> Unit,
) {
    val system = if (dynamicColor) dynamicColorScheme(darkTheme) else null
    val chosen =
        system ?: remember(contrast, darkTheme, display.accent) {
            colorSchemeFor(contrast, darkTheme).withAccent(display.accent)
        }
    val colorScheme = if (darkTheme && display.pureBlack) chosen.pureBlack() else chosen
    // The phone keeps Material's typography in the system's fonts; the desktop sets its bundled ones.
    val fonts = bundledFonts()
    val typography = remember(fonts) { fonts?.let { Typography().inFamily(it.text) } ?: Typography() }
    // "Serif" headings are the titles' serif; "Sans" sets them as the text is.
    val headings =
        when (display.headingsFont) {
            HeadingsFont.Serif -> fonts?.serif ?: FontFamily.Serif
            HeadingsFont.Sans -> fonts?.text ?: FontFamily.SansSerif
        }
    val density = LocalDensity.current
    val sized = Density(density.density, density.fontScale * display.interfaceSize.scale)
    MaterialTheme(
        colorScheme = colorScheme,
        motionScheme = platformMotionScheme(),
        shapes = shapesFor(display.corners.scale),
        typography = typography,
    ) {
        CompositionLocalProvider(LocalSerifFont provides headings, LocalDensity provides sized, content = content)
    }
}

/** Material's corners, each [scale] as round: 1 as they come, 0 square. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun shapesFor(scale: Float): Shapes =
    if (scale == 1f) {
        Shapes()
    } else {
        Shapes(
            extraSmall = RoundedCornerShape(4.dp * scale),
            small = RoundedCornerShape(8.dp * scale),
            medium = RoundedCornerShape(12.dp * scale),
            large = RoundedCornerShape(16.dp * scale),
            extraLarge = RoundedCornerShape(28.dp * scale),
            largeIncreased = RoundedCornerShape(20.dp * scale),
            extraLargeIncreased = RoundedCornerShape(32.dp * scale),
            extraExtraLarge = RoundedCornerShape(48.dp * scale),
        )
    }

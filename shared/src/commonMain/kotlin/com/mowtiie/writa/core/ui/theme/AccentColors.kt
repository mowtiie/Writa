package com.mowtiie.writa.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import com.mowtiie.writa.core.ui.Accent
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * These schemes, which are tuned by hand around blue, turned to [accent]: every colour but the errors' keeps its
 * lightness, and so its contrast, and has its hue turned by as much as the accent is from blue (in Oklab, where
 * equal lightness looks equal). Grounds and text, barely tinted to begin with, take the accent's tint.
 */
internal fun ColorScheme.withAccent(accent: Accent): ColorScheme {
    if (accent == Accent.Blue) return this
    val turn = (hueOf(accent) - BLUE_HUE) * (kotlin.math.PI.toFloat() / HALF_TURN)

    fun Color.turned() = rotated(turn)
    return copy(
        primary = primary.turned(),
        onPrimary = onPrimary.turned(),
        primaryContainer = primaryContainer.turned(),
        onPrimaryContainer = onPrimaryContainer.turned(),
        inversePrimary = inversePrimary.turned(),
        secondary = secondary.turned(),
        onSecondary = onSecondary.turned(),
        secondaryContainer = secondaryContainer.turned(),
        onSecondaryContainer = onSecondaryContainer.turned(),
        tertiary = tertiary.turned(),
        onTertiary = onTertiary.turned(),
        tertiaryContainer = tertiaryContainer.turned(),
        onTertiaryContainer = onTertiaryContainer.turned(),
        background = background.turned(),
        onBackground = onBackground.turned(),
        surface = surface.turned(),
        onSurface = onSurface.turned(),
        surfaceVariant = surfaceVariant.turned(),
        onSurfaceVariant = onSurfaceVariant.turned(),
        surfaceTint = surfaceTint.turned(),
        inverseSurface = inverseSurface.turned(),
        inverseOnSurface = inverseOnSurface.turned(),
        outline = outline.turned(),
        outlineVariant = outlineVariant.turned(),
        surfaceBright = surfaceBright.turned(),
        surfaceDim = surfaceDim.turned(),
        surfaceContainer = surfaceContainer.turned(),
        surfaceContainerHigh = surfaceContainerHigh.turned(),
        surfaceContainerHighest = surfaceContainerHighest.turned(),
        surfaceContainerLow = surfaceContainerLow.turned(),
        surfaceContainerLowest = surfaceContainerLowest.turned(),
    )
}

/** A true black behind everything, with the raised surfaces still a step above it. */
internal fun ColorScheme.pureBlack(): ColorScheme =
    copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF0B0B0D),
        surfaceContainer = Color(0xFF111114),
        surfaceContainerHigh = Color(0xFF1A1A1E),
        surfaceContainerHighest = Color(0xFF242429),
    )

/** The accent's hue in Oklab, in degrees. */
private fun hueOf(accent: Accent): Float =
    when (accent) {
        Accent.Blue -> BLUE_HUE
        Accent.Green -> 150f
        Accent.Purple -> 310f
        Accent.Red -> 25f
        Accent.Amber -> 70f
    }

private const val BLUE_HUE = 260f
private const val HALF_TURN = 180f
private const val CHROMA_STEP = 0.92f
private const val CHROMA_TRIES = 30

/** This colour with its Oklab hue turned by [turn] radians; less colourful where the screen cannot show it. */
private fun Color.rotated(turn: Float): Color {
    val lab = convert(ColorSpaces.Oklab)
    val lightness = lab.red
    var chroma = hypot(lab.green, lab.blue)
    val hue = atan2(lab.blue, lab.green) + turn
    repeat(CHROMA_TRIES) {
        val turned = oklab(lightness, chroma * cos(hue), chroma * sin(hue))
        if (turned != null) return turned
        chroma *= CHROMA_STEP
    }
    return oklab(lightness, 0f, 0f) ?: this
}

/** The sRGB colour of an Oklab one, or null if sRGB has none. */
private fun oklab(
    lightness: Float,
    a: Float,
    b: Float,
): Color? {
    val l = (lightness + 0.3963377774f * a + 0.2158037573f * b).let { it * it * it }
    val m = (lightness - 0.1055613458f * a - 0.0638541728f * b).let { it * it * it }
    val s = (lightness - 0.0894841775f * a - 1.2914855480f * b).let { it * it * it }
    val red = 4.0767416621f * l - 3.3077115913f * m + 0.2309699292f * s
    val green = -1.2684380046f * l + 2.6097574011f * m - 0.3413193965f * s
    val blue = -0.0041960863f * l - 0.7034186147f * m + 1.7076147010f * s
    val shown = -0.001f..1.001f
    if (red !in shown || green !in shown || blue !in shown) return null
    return Color(red.coerceIn(0f, 1f), green.coerceIn(0f, 1f), blue.coerceIn(0f, 1f), 1f, ColorSpaces.LinearSrgb)
        .convert(ColorSpaces.Srgb)
}

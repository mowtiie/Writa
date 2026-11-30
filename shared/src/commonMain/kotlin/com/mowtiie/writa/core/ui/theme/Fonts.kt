package com.mowtiie.writa.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily

/**
 * The titles' serif, Noto Serif: the phone's own serif already is, and the desktop bundles it (Windows' serif would be
 * Times New Roman). Set by [WritaTheme].
 */
val LocalSerifFont = staticCompositionLocalOf<FontFamily> { FontFamily.Serif }

/** Fonts that ship with the app: the desktop's. */
class BundledFonts(
    /** Noto Serif, for titles. */
    val serif: FontFamily,
    /** Roboto, for everything else. */
    val text: FontFamily,
)

/** The fonts the app brings with it, or null where the system's are the right ones (the phone). */
@Composable
internal expect fun bundledFonts(): BundledFonts?

/** Every style of this typography in [family]. */
internal fun Typography.inFamily(family: FontFamily): Typography =
    Typography(
        displayLarge = displayLarge.copy(fontFamily = family),
        displayMedium = displayMedium.copy(fontFamily = family),
        displaySmall = displaySmall.copy(fontFamily = family),
        headlineLarge = headlineLarge.copy(fontFamily = family),
        headlineMedium = headlineMedium.copy(fontFamily = family),
        headlineSmall = headlineSmall.copy(fontFamily = family),
        titleLarge = titleLarge.copy(fontFamily = family),
        titleMedium = titleMedium.copy(fontFamily = family),
        titleSmall = titleSmall.copy(fontFamily = family),
        bodyLarge = bodyLarge.copy(fontFamily = family),
        bodyMedium = bodyMedium.copy(fontFamily = family),
        bodySmall = bodySmall.copy(fontFamily = family),
        labelLarge = labelLarge.copy(fontFamily = family),
        labelMedium = labelMedium.copy(fontFamily = family),
        labelSmall = labelSmall.copy(fontFamily = family),
    )

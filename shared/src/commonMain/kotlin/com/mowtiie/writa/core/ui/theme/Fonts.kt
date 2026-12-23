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

/** Every style of this typography in [family], the emphasized ones too. */
internal fun Typography.inFamily(family: FontFamily): Typography =
    copy(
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
        displayLargeEmphasized = displayLargeEmphasized.copy(fontFamily = family),
        displayMediumEmphasized = displayMediumEmphasized.copy(fontFamily = family),
        displaySmallEmphasized = displaySmallEmphasized.copy(fontFamily = family),
        headlineLargeEmphasized = headlineLargeEmphasized.copy(fontFamily = family),
        headlineMediumEmphasized = headlineMediumEmphasized.copy(fontFamily = family),
        headlineSmallEmphasized = headlineSmallEmphasized.copy(fontFamily = family),
        titleLargeEmphasized = titleLargeEmphasized.copy(fontFamily = family),
        titleMediumEmphasized = titleMediumEmphasized.copy(fontFamily = family),
        titleSmallEmphasized = titleSmallEmphasized.copy(fontFamily = family),
        bodyLargeEmphasized = bodyLargeEmphasized.copy(fontFamily = family),
        bodyMediumEmphasized = bodyMediumEmphasized.copy(fontFamily = family),
        bodySmallEmphasized = bodySmallEmphasized.copy(fontFamily = family),
        labelLargeEmphasized = labelLargeEmphasized.copy(fontFamily = family),
        labelMediumEmphasized = labelMediumEmphasized.copy(fontFamily = family),
        labelSmallEmphasized = labelSmallEmphasized.copy(fontFamily = family),
    )

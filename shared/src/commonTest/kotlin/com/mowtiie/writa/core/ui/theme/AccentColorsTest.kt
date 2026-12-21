package com.mowtiie.writa.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.mowtiie.writa.core.ui.Accent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Turning the schemes to another accent must leave their text as readable as it was. */
class AccentColorsTest {
    private fun contrast(
        a: Color,
        b: Color,
    ): Float {
        val (low, high) = listOf(a.luminance(), b.luminance()).sorted()
        return (high + 0.05f) / (low + 0.05f)
    }

    private fun ColorScheme.textPairs() =
        listOf(
            onPrimary to primary,
            onPrimaryContainer to primaryContainer,
            onSecondaryContainer to secondaryContainer,
            onSurface to surface,
            onSurfaceVariant to surfaceContainerHighest,
            primary to surface,
        )

    @Test
    fun everyAccentKeepsItsTextReadable() {
        for (contrastLevel in Contrast.entries) {
            for (dark in listOf(false, true)) {
                val blue = colorSchemeFor(contrastLevel, dark)
                for (accent in Accent.entries) {
                    val turned = blue.withAccent(accent)
                    turned.textPairs().zip(blue.textPairs()).forEach { (now, before) ->
                        // Readable (4.5:1), or at least nearly as far apart as the blue pair it comes from.
                        val ratio = contrast(now.first, now.second)
                        assertTrue(
                            ratio >= minOf(4.5f, contrast(before.first, before.second) * 0.9f),
                            "$accent $contrastLevel dark=$dark: $ratio",
                        )
                    }
                }
            }
        }
    }

    @Test
    fun blueIsTheSchemesAsTheyAre() {
        val scheme = colorSchemeFor(Contrast.Low, false)
        assertEquals(scheme.primary, scheme.withAccent(Accent.Blue).primary)
    }
}

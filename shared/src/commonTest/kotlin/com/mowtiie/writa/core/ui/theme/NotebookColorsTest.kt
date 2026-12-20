package com.mowtiie.writa.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NotebookColorsTest {
    @Test
    fun aNotebookKeepsItsColour() {
        // Fixed values: a change here would repaint everyone's notebooks, differently on each version.
        assertEquals(4, NotebookColors.indexOf("a"))
        assertEquals(NotebookColors.indexOf("work"), NotebookColors.indexOf("work"))
    }

    @Test
    fun idsSpreadOverTheColours() {
        val used = (0 until 200).map { NotebookColors.indexOf("notebook-$it") }.toSet()

        assertEquals(NotebookColors.all.size, used.size)
    }

    @Test
    fun everyColourStandsOutFromWhereItIsDrawn() {
        for (contrast in Contrast.entries) {
            for (dark in listOf(false, true)) {
                val scheme = colorSchemeFor(contrast, dark)
                // The panel (docked, modal and the drawer), the list's header and the editor.
                val backgrounds = listOf(scheme.surfaceContainer, scheme.surfaceContainerLow, scheme.surface)
                for ((index, color) in NotebookColors.all.withIndex()) {
                    val shown = if (dark) color.pale else color.deep
                    for (background in backgrounds) {
                        val ratio = ratio(shown, background)
                        assertTrue(ratio >= 3f, "colour $index, $contrast, dark=$dark: $ratio")
                    }
                }
            }
        }
    }

    private fun ratio(
        a: Color,
        b: Color,
    ): Float {
        val (high, low) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (high + 0.05f) / (low + 0.05f)
    }
}

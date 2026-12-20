package com.mowtiie.writa.core.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A notebook colour: [deep] on a light theme, [pale] on a dark one. */
internal class NotebookColor(
    val deep: Color,
    val pale: Color,
)

/**
 * The colours of the top-level notebooks; the notebooks inside one share its colour. Picked from the notebook's id,
 * so every device shows the same one without storing or syncing anything. Never the only cue: the name is beside it.
 */
internal object NotebookColors {
    val all =
        listOf(
            NotebookColor(Color(0xFF415F91), Color(0xFFAAC7FF)), // indigo
            NotebookColor(Color(0xFF4F6B45), Color(0xFFA9CF9C)), // moss
            NotebookColor(Color(0xFF8C3F45), Color(0xFFF2A8AE)), // oxblood
            NotebookColor(Color(0xFF7A5C12), Color(0xFFE0C36C)), // ochre
            NotebookColor(Color(0xFF705575), Color(0xFFDDBCE0)), // plum
            NotebookColor(Color(0xFF1F6666), Color(0xFF8AD0D0)), // teal
            NotebookColor(Color(0xFF94461A), Color(0xFFFFB68E)), // rust
            NotebookColor(Color(0xFF8A3A6E), Color(0xFFF0A9D6)), // berry
        )

    /** Which of [all] the top-level notebook [topLevelId] has: FNV-1a over the id, so it never changes. */
    fun indexOf(topLevelId: String): Int {
        var hash = 0x811C9DC5.toInt()
        for (char in topLevelId) {
            hash = (hash xor char.code) * 0x01000193
        }
        return hash.mod(all.size)
    }
}

/**
 * A notebook's colour as a small bar, beside where it is named. It says nothing to a screen reader: the name is read.
 */
@Composable
internal fun NotebookMark(
    topLevelId: String,
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
) {
    Box(modifier.size(width = 4.dp, height = height).background(notebookColor(topLevelId), RoundedCornerShape(2.dp)))
}

/** The colour of the top-level notebook [topLevelId] on the current theme. */
@Composable
internal fun notebookColor(topLevelId: String): Color {
    val color = NotebookColors.all[NotebookColors.indexOf(topLevelId)]
    // By the surface, not the system's setting: the app's own light or dark choice counts.
    return if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) color.pale else color.deep
}

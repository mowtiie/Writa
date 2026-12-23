package com.mowtiie.writa.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import com.mowtiie.writa.core.ui.LocalDisplayPrefs
import com.mowtiie.writa.core.ui.NoteFont

/**
 * The theme a note's own text is written and read in, with the size, type and line spacing chosen in Settings. The
 * size reaches titles and headings too; the type and the spacing are the text's. Controls keep their labels as they are.
 */
@Composable
fun NoteTextTheme(content: @Composable () -> Unit) {
    val prefs = LocalDisplayPrefs.current
    val family =
        when (prefs.noteFont) {
            NoteFont.Sans -> null
            NoteFont.Serif -> bundledFonts()?.serif ?: FontFamily.Serif
            NoteFont.Mono -> FontFamily.Monospace
        }
    val size = prefs.textSize.scale
    val spacing = prefs.lineSpacing.scale

    fun TextStyle.heading() = copy(fontSize = fontSize * size, lineHeight = lineHeight * size)

    fun TextStyle.text() =
        copy(
            fontSize = fontSize * size,
            lineHeight = lineHeight * (size * spacing),
            fontFamily = family ?: fontFamily,
        )
    val base = MaterialTheme.typography
    val typography: Typography =
        base.copy(
            headlineMedium = base.headlineMedium.heading(),
            headlineSmall = base.headlineSmall.heading(),
            titleLarge = base.titleLarge.heading(),
            titleMedium = base.titleMedium.heading(),
            bodyLarge = base.bodyLarge.text(),
            bodyMedium = base.bodyMedium.text(),
        )
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        shapes = MaterialTheme.shapes,
        typography = typography,
        content = content,
    )
}

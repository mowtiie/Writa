package com.mowtiie.writa.core.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.noto_serif
import com.mowtiie.writa.shared.generated.resources.roboto
import com.mowtiie.writa.shared.generated.resources.roboto_italic
import org.jetbrains.compose.resources.Font

/** The weights the app uses, each taken from the variable fonts. */
private val Weights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

/**
 * Noto Serif and Roboto, bundled so Windows looks like the phone (licences in `font-licenses/`). Variable fonts: each
 * weight is an instance of the one file.
 */
@Composable
internal actual fun bundledFonts(): BundledFonts? {
    val serif = Weights.map { Font(Res.font.noto_serif, it) }
    val text =
        Weights.map { Font(Res.font.roboto, it) } + Weights.map { Font(Res.font.roboto_italic, it, FontStyle.Italic) }
    return remember(serif, text) { BundledFonts(FontFamily(serif), FontFamily(text)) }
}

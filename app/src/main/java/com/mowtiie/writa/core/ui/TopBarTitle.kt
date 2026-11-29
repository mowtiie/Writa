package com.mowtiie.writa.core.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily

/**
 * A top bar's title: in serif, like the note titles, and announced as the screen's heading. The size comes from the
 * top bar itself.
 */
@Composable
fun TopBarTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text, fontFamily = FontFamily.Serif, modifier = modifier.semantics { heading() })
}

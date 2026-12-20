package com.mowtiie.writa.core.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A notebook's colour as a small bar, beside where it is named. Every notebook has the same one, the theme's own, so
 * the bar marks "a notebook" and the names tell them apart. It says nothing to a screen reader: the name is read.
 */
@Composable
internal fun NotebookMark(
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
) {
    Box(modifier.size(width = 4.dp, height = height).background(notebookColor(), RoundedCornerShape(2.dp)))
}

/** The colour of a notebook's folder and mark: the theme's primary. */
@Composable
internal fun notebookColor(): Color = MaterialTheme.colorScheme.primary

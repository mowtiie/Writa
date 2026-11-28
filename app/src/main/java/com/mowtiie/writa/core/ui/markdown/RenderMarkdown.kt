package com.mowtiie.writa.core.ui.markdown

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Whether notes are formatted as Markdown, from the "Render Markdown" setting. When it is off, the editor has no
 * preview, toolbar or list continuation, and note cards show their text as written. Provided once for the whole app,
 * so every screen that shows a note follows it without passing it through each view model.
 */
val LocalRenderMarkdown = staticCompositionLocalOf { true }

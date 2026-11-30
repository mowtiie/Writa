package com.mowtiie.writa.core.ui

import androidx.compose.runtime.Composable

/**
 * Asks the keyboard not to learn from what is typed into the text fields inside [content]. For fields that hold note
 * text. On Android the flag is added when a field connects to the on-screen keyboard; where there is no such keyboard
 * (desktop), [content] is shown as it is.
 */
@Composable
expect fun WithoutPersonalizedLearning(content: @Composable () -> Unit)

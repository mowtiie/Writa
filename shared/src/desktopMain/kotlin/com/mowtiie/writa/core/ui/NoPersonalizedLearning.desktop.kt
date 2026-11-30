package com.mowtiie.writa.core.ui

import androidx.compose.runtime.Composable

/** A desktop keyboard does not learn from typing, so there is nothing to ask. */
@Composable
actual fun WithoutPersonalizedLearning(content: @Composable () -> Unit) {
    content()
}

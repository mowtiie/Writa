package com.mowtiie.writa.core.ui

import androidx.compose.ui.window.DialogProperties

internal actual fun DialogProperties.withFullWidth(): DialogProperties =
    DialogProperties(
        dismissOnBackPress = dismissOnBackPress,
        dismissOnClickOutside = dismissOnClickOutside,
        securePolicy = securePolicy,
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = decorFitsSystemWindows,
    )

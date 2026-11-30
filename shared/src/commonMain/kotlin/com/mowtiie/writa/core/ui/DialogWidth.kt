package com.mowtiie.writa.core.ui

import androidx.compose.ui.window.DialogProperties

/**
 * These properties without the platform's default dialog width, so [AlertDialog] can set its own margins (Samsung's
 * dialog window has no side insets). Everything else the caller set is kept, including the Android-only properties.
 */
internal expect fun DialogProperties.withFullWidth(): DialogProperties

package com.mowtiie.writa.core.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.AlertDialog as M3AlertDialog

/**
 * The Material 3 alert dialog with its own margins. By default the dialog takes its width from the platform's dialog
 * window, and some vendors (Samsung's One UI) give that window no side insets, so the dialog fills the whole screen
 * width. Here the dialog keeps the Material 3 width of 280–560dp and stays at least 48dp from the screen's edges.
 */
@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    M3AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier.padding(horizontal = 48.dp, vertical = 24.dp),
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = AlertDialogDefaults.shape,
        properties =
            DialogProperties(
                dismissOnBackPress = properties.dismissOnBackPress,
                dismissOnClickOutside = properties.dismissOnClickOutside,
                securePolicy = properties.securePolicy,
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = properties.decorFitsSystemWindows,
            ),
    )
}

package com.mowtiie.writa.core.ui

import androidx.compose.runtime.Composable

/** The phone's selection toolbar is the system's; formatting is on the toolbar above the keyboard. */
@Composable
actual fun TextFieldMenu(
    items: @Composable () -> List<List<TextMenuItem>>,
    content: @Composable () -> Unit,
) = content()

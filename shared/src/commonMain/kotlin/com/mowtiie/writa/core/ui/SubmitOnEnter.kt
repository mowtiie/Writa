package com.mowtiie.writa.core.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/**
 * Submits a form when the Enter key of a hardware keyboard goes down. The on-screen Done key is the field's
 * `ImeAction`; this is the other half. Only the key-down counts, so one press submits once.
 */
fun Modifier.submitOnHardwareEnter(onSubmit: () -> Unit): Modifier =
    onPreviewKeyEvent { event ->
        val submit = isHardwareSubmit(event.key, event.type)
        if (submit) onSubmit()
        submit
    }

/** The Enter key going down: what submits a form from a hardware keyboard. */
internal fun isHardwareSubmit(
    key: Key,
    type: KeyEventType,
): Boolean = key == Key.Enter && type == KeyEventType.KeyDown

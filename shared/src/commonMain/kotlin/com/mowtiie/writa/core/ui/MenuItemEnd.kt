package com.mowtiie.writa.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * The end of a menu item, for its `trailingIcon`: the label starts at the menu's edge, and its [shortcut] (quiet) and
 * [icon] sit at the other end, the icon last. Null when there is neither, so the item has no end at all.
 */
fun menuItemEnd(
    icon: DrawableResource?,
    shortcut: String? = null,
): (@Composable () -> Unit)? {
    if (icon == null && shortcut == null) return null
    return {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (shortcut != null) {
                Text(
                    shortcut,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (icon != null) Icon(painterResource(icon), contentDescription = null)
        }
    }
}

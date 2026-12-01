package com.mowtiie.writa.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_check
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** A menu item's icon, in front of its name (its `leadingIcon`); null when it has none. */
fun menuItemIcon(icon: DrawableResource?): (@Composable () -> Unit)? =
    icon?.let { { Icon(painterResource(it), contentDescription = null) } }

/**
 * A tick in front of the chosen item of a menu of choices (its `leadingIcon`); the others get the same space left
 * blank, so the names line up.
 */
fun menuItemTick(chosen: Boolean): @Composable () -> Unit =
    {
        Box(Modifier.size(24.dp)) {
            if (chosen) Icon(painterResource(Res.drawable.ic_check), contentDescription = null)
        }
    }

/** The key that does the same as a menu item ("Ctrl+B"), quiet, at its end (its `trailingIcon`); null for none. */
fun menuItemKeys(keys: String?): (@Composable () -> Unit)? =
    keys?.let {
        {
            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

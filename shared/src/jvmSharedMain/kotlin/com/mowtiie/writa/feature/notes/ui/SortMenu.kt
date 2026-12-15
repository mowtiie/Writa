package com.mowtiie.writa.feature.notes.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_check
import com.mowtiie.writa.shared.generated.resources.ic_sort
import com.mowtiie.writa.shared.generated.resources.notes_menu_sort
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The Sort button of a list's bar. It opens a menu under itself with one entry per [options], the [current] one
 * checked; choosing one calls [onSelected] and closes the menu. The phone and the desktop use the same one.
 */
@Composable
internal fun <T> SortMenuButton(
    options: List<T>,
    current: T,
    label: (T) -> StringResource,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    // The menu shares a box with its button so it opens under it.
    Box(modifier) {
        val sort = stringResource(Res.string.notes_menu_sort)
        TooltipIconButton(label = sort, onClick = { open = true }) {
            Icon(painterResource(Res.drawable.ic_sort), contentDescription = sort)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (option in options) {
                val checked = option == current
                DropdownMenuItem(
                    text = { Text(stringResource(label(option))) },
                    trailingIcon = {
                        if (checked) Icon(painterResource(Res.drawable.ic_check), contentDescription = null)
                    },
                    onClick = {
                        open = false
                        onSelected(option)
                    },
                    modifier = Modifier.semantics { selected = checked },
                )
            }
        }
    }
}

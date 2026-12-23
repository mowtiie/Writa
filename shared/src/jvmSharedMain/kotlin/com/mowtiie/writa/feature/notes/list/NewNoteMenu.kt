package com.mowtiie.writa.feature.notes.list

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_close
import com.mowtiie.writa.shared.generated.resources.ic_edit_square
import com.mowtiie.writa.shared.generated.resources.ic_format_checklist
import com.mowtiie.writa.shared.generated.resources.ic_new_notebook
import com.mowtiie.writa.shared.generated.resources.notes_add_note
import com.mowtiie.writa.shared.generated.resources.notes_new_checklist_item
import com.mowtiie.writa.shared.generated.resources.notes_new_close
import com.mowtiie.writa.shared.generated.resources.notes_new_note_item
import com.mowtiie.writa.shared.generated.resources.notes_new_notebook_item
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The phone's New note button: a tap opens a menu of the things that can be made. */
@Composable
internal fun NewNoteMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onNote: () -> Unit,
    onChecklist: () -> Unit,
    onNotebook: () -> Unit,
) {
    val label = stringResource(if (expanded) Res.string.notes_new_close else Res.string.notes_add_note)
    val items: List<Triple<StringResource, DrawableResource, () -> Unit>> =
        listOf(
            Triple(Res.string.notes_new_note_item, Res.drawable.ic_edit_square, onNote),
            Triple(Res.string.notes_new_checklist_item, Res.drawable.ic_format_checklist, onChecklist),
            Triple(Res.string.notes_new_notebook_item, Res.drawable.ic_new_notebook, onNotebook),
        )
    FloatingActionButtonMenu(
        expanded = expanded,
        // The menu brings its own 16dp margin, which the Scaffold has already given.
        modifier = Modifier.offset(x = 16.dp, y = 16.dp),
        button = {
            ToggleFloatingActionButton(
                checked = expanded,
                onCheckedChange = onExpandedChange,
                modifier = Modifier.semantics { contentDescription = label },
            ) {
                val icon = if (checkedProgress > 0.5f) Res.drawable.ic_close else Res.drawable.ic_edit_square
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.animateIcon({ checkedProgress }),
                )
            }
        },
    ) {
        for ((name, icon, action) in items) {
            FloatingActionButtonMenuItem(
                onClick = {
                    onExpandedChange(false)
                    action()
                },
                text = { Text(stringResource(name)) },
                icon = { Icon(painterResource(icon), contentDescription = null) },
            )
        }
    }
}

/** While [open], a tap on [content] only calls [onClose]. */
@Composable
internal fun CloseOnTap(
    open: Boolean,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box {
        content()
        if (open) TapCatcher(onTap = onClose)
    }
}

/** Takes the taps and drags meant for what is behind it. */
@Composable
internal fun BoxScope.TapCatcher(onTap: () -> Unit) {
    val tap by rememberUpdatedState(onTap)
    Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { tap() } })
}

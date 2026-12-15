package com.mowtiie.writa.desktop

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.shortcut_close
import com.mowtiie.writa.shared.generated.resources.shortcut_code
import com.mowtiie.writa.shared.generated.resources.shortcut_ctrl_click
import com.mowtiie.writa.shared.generated.resources.shortcut_delete
import com.mowtiie.writa.shared.generated.resources.shortcut_format
import com.mowtiie.writa.shared.generated.resources.shortcut_go_to_notebook
import com.mowtiie.writa.shared.generated.resources.shortcut_help
import com.mowtiie.writa.shared.generated.resources.shortcut_indent
import com.mowtiie.writa.shared.generated.resources.shortcut_lists
import com.mowtiie.writa.shared.generated.resources.shortcut_new_note
import com.mowtiie.writa.shared.generated.resources.shortcut_places
import com.mowtiie.writa.shared.generated.resources.shortcut_save
import com.mowtiie.writa.shared.generated.resources.shortcut_search
import com.mowtiie.writa.shared.generated.resources.shortcut_select_all
import com.mowtiie.writa.shared.generated.resources.shortcut_settings
import com.mowtiie.writa.shared.generated.resources.shortcut_shift_click
import com.mowtiie.writa.shared.generated.resources.shortcut_strikethrough
import com.mowtiie.writa.shared.generated.resources.shortcut_text_style
import com.mowtiie.writa.shared.generated.resources.shortcut_undo
import com.mowtiie.writa.shared.generated.resources.shortcut_view
import com.mowtiie.writa.shared.generated.resources.shortcuts_close
import com.mowtiie.writa.shared.generated.resources.shortcuts_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Every shortcut, as frame 00's keyboard map lists them. */
private val ShortcutList: List<Pair<String, StringResource>> =
    listOf(
        "Ctrl+N" to Res.string.shortcut_new_note,
        "Ctrl+F" to Res.string.shortcut_search,
        "Ctrl+S" to Res.string.shortcut_save,
        "Esc" to Res.string.shortcut_close,
        "Ctrl+Shift+P" to Res.string.shortcut_view,
        "Ctrl+B / I / K" to Res.string.shortcut_format,
        "Ctrl+Shift+X" to Res.string.shortcut_strikethrough,
        "Ctrl+E" to Res.string.shortcut_code,
        "Ctrl+Alt+0 … 3" to Res.string.shortcut_text_style,
        "Ctrl+Shift+7 / 8 / 9" to Res.string.shortcut_lists,
        "Ctrl+[ / ]" to Res.string.shortcut_indent,
        "Ctrl+Z / Ctrl+Shift+Z" to Res.string.shortcut_undo,
        "Ctrl+click" to Res.string.shortcut_ctrl_click,
        "Shift+click" to Res.string.shortcut_shift_click,
        "Ctrl+A" to Res.string.shortcut_select_all,
        "Delete" to Res.string.shortcut_delete,
        "Ctrl+1 … 4" to Res.string.shortcut_places,
        "Ctrl+P" to Res.string.shortcut_go_to_notebook,
        "Ctrl+," to Res.string.shortcut_settings,
        "Ctrl+/" to Res.string.shortcut_help,
    )

/** Ctrl+/: the keyboard map. Esc or Close closes it. */
@Composable
internal fun ShortcutsDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.shortcuts_title)) },
        text = {
            DialogContent {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for ((keys, what) in ShortcutList) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(KeysWidth)) {
                                Text(
                                    keys,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier =
                                        Modifier
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant,
                                                RoundedCornerShape(6.dp),
                                            ).padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Text(stringResource(what), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.shortcuts_close)) } },
    )
}

private val KeysWidth = 184.dp

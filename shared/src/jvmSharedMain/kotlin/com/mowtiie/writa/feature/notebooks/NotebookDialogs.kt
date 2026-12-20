package com.mowtiie.writa.feature.notebooks

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.ChoiceRow
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.notebook_delete
import com.mowtiie.writa.shared.generated.resources.notebook_delete_inside
import com.mowtiie.writa.shared.generated.resources.notebook_delete_title
import com.mowtiie.writa.shared.generated.resources.notebook_delete_trash
import com.mowtiie.writa.shared.generated.resources.notebook_delete_up_both
import com.mowtiie.writa.shared.generated.resources.notebook_delete_up_notes
import com.mowtiie.writa.shared.generated.resources.notebook_description_helper
import com.mowtiie.writa.shared.generated.resources.notebook_description_label
import com.mowtiie.writa.shared.generated.resources.notebook_merge
import com.mowtiie.writa.shared.generated.resources.notebook_merge_message
import com.mowtiie.writa.shared.generated.resources.notebook_merge_title
import com.mowtiie.writa.shared.generated.resources.notebook_name_label
import com.mowtiie.writa.shared.generated.resources.notebook_rename
import com.mowtiie.writa.shared.generated.resources.notebook_rename_failed
import com.mowtiie.writa.shared.generated.resources.notebook_rename_title
import com.mowtiie.writa.shared.generated.resources.notebook_save
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Renames a notebook. A name another notebook has in the same place asks whether to merge the two ([MergeNotebooksDialog]);
 * [onRename] is called again with `merge` true if so. The dialog stays open, saying so, when the change could not be
 * written.
 */
@Composable
fun RenameNotebookDialog(
    name: String,
    description: String,
    onRename: suspend (name: String, description: String, merge: Boolean) -> NotebookEdit,
    onDismiss: () -> Unit,
) {
    var described by rememberSaveable { mutableStateOf(description) }
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(name, TextRange(0, name.length)))
    }
    var merging by rememberSaveable { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val clean = NotebookTree.clean(field.text)

    fun submit(merge: Boolean) {
        if (clean.isEmpty() || busy) return
        busy = true
        scope.launch {
            when (val result = onRename(clean, NotebookTree.cleanDescription(described), merge)) {
                NotebookEdit.Done -> {
                    onDismiss()
                }

                is NotebookEdit.Clash -> {
                    merging = result.otherName
                    busy = false
                }

                NotebookEdit.Invalid -> {
                    failed = true
                    busy = false
                }
            }
        }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.notebook_rename_title)) },
        text = {
            DialogContent {
                OutlinedTextField(
                    value = field,
                    onValueChange = {
                        if (it.text.length <= NotebookTree.MAX_NAME_LENGTH) field = it
                        failed = false
                    },
                    label = { Text(stringResource(Res.string.notebook_name_label)) },
                    isError = failed,
                    supportingText =
                        if (failed) {
                            (
                                {
                                    Text(
                                        stringResource(Res.string.notebook_rename_failed),
                                    )
                                }
                            )
                        } else {
                            null
                        },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onDone = { submit(false) }),
                    modifier = Modifier.focusRequester(focus),
                )
                NotebookDescriptionField(described) { described = it }
            }
        },
        confirmButton = {
            TextButton(onClick = { submit(false) }, enabled = clean.isNotEmpty() && !busy) {
                Text(stringResource(Res.string.notebook_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
    merging?.let { other ->
        MergeNotebooksDialog(
            otherName = other,
            onMerge = {
                merging = null
                submit(true)
            },
            onDismiss = { merging = null },
        )
    }
}

/**
 * The optional description in the dialogs that make and edit a notebook: a few lines, up to the longest allowed. As
 * wide as the name field above it, which is Material's default like every field in the dialogs.
 */
@Composable
internal fun NotebookDescriptionField(
    value: String,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= NotebookTree.MAX_DESCRIPTION_LENGTH) onChange(it) },
        label = { Text(stringResource(Res.string.notebook_description_label)) },
        supportingText = { Text(stringResource(Res.string.notebook_description_helper)) },
        // One line high until there is more to show; Enter starts another, and it grows from there.
        minLines = 1,
        maxLines = 5,
        // The outlined field reserves 9dp above its border for its label, so this puts 16dp between the borders,
        // as Material 3 spaces text fields.
        modifier = Modifier.padding(top = 7.dp),
    )
}

/** Asks whether to put a notebook together with the one of the same name that is in the place it is going to. */
@Composable
fun MergeNotebooksDialog(
    otherName: String,
    onMerge: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.notebook_merge_title)) },
        text = { DialogContent { Text(stringResource(Res.string.notebook_merge_message, otherName)) } },
        confirmButton = { TextButton(onClick = onMerge) { Text(stringResource(Res.string.notebook_merge)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
}

/**
 * Asks what happens to the notes of a notebook before it goes: they move up a level (chosen to begin with), or go
 * to the trash. [notebooks] inside it move up a level either way, and the dialog says so.
 */
@Composable
fun DeleteNotebookDialog(
    name: String,
    notebooks: Int,
    onDelete: (DeleteMode) -> Unit,
    onDismiss: () -> Unit,
) {
    var mode by rememberSaveable { mutableStateOf(DeleteMode.MoveUp) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.notebook_delete_title, name)) },
        text = {
            DialogContent {
                Column(Modifier.selectableGroup()) {
                    ChoiceRow(
                        label =
                            if (notebooks > 0) {
                                pluralStringResource(Res.plurals.notebook_delete_up_both, notebooks, notebooks)
                            } else {
                                stringResource(Res.string.notebook_delete_up_notes)
                            },
                        selected = mode == DeleteMode.MoveUp,
                        onClick = { mode = DeleteMode.MoveUp },
                    )
                    ChoiceRow(
                        label = stringResource(Res.string.notebook_delete_trash),
                        selected = mode == DeleteMode.TrashNotes,
                        onClick = { mode = DeleteMode.TrashNotes },
                    )
                }
                if (notebooks > 0 && mode == DeleteMode.TrashNotes) {
                    Text(
                        stringResource(Res.string.notebook_delete_inside),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            // The caller closes the dialog once it has deleted: closing it here would end the work with it.
            TextButton(onClick = { onDelete(mode) }) { Text(stringResource(Res.string.notebook_delete)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
}

package com.mowtiie.writa.feature.tags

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
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.tag_change_failed
import com.mowtiie.writa.shared.generated.resources.tag_delete
import com.mowtiie.writa.shared.generated.resources.tag_delete_message
import com.mowtiie.writa.shared.generated.resources.tag_delete_title
import com.mowtiie.writa.shared.generated.resources.tag_merge_confirm
import com.mowtiie.writa.shared.generated.resources.tag_merge_message
import com.mowtiie.writa.shared.generated.resources.tag_merge_title
import com.mowtiie.writa.shared.generated.resources.tag_new
import com.mowtiie.writa.shared.generated.resources.tag_new_create
import com.mowtiie.writa.shared.generated.resources.tag_new_exists
import com.mowtiie.writa.shared.generated.resources.tag_new_message
import com.mowtiie.writa.shared.generated.resources.tag_rename
import com.mowtiie.writa.shared.generated.resources.tag_rename_label
import com.mowtiie.writa.shared.generated.resources.tag_rename_title
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Names a new tag, which exists with no note until it is put on one. A name that a tag in [existing] already has
 * (whatever its case) is that tag, and the dialog says so.
 */
@Composable
internal fun NewTagDialog(
    existing: List<String>,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
    /** Said above the field; null where the tag goes straight on a note. */
    message: StringResource? = Res.string.tag_new_message,
) {
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    val name = Tags.clean(field.text)
    val match = existing.firstOrNull { Tags.key(it) == Tags.key(name) }
    val canCreate = name.isNotEmpty()
    val submit = {
        onDismiss()
        onCreate(match ?: name)
    }

    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.tag_new)) },
        text = {
            DialogContent {
                message?.let { Text(stringResource(it)) }
                OutlinedTextField(
                    value = field,
                    onValueChange = { if (it.text.length <= Tags.MAX_TAG_LENGTH) field = it },
                    label = { Text(stringResource(Res.string.tag_rename_label)) },
                    prefix = { Text("#") },
                    supportingText = match?.let { { Text(stringResource(Res.string.tag_new_exists)) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (canCreate) submit() }),
                    modifier = Modifier.focusRequester(focus),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = submit, enabled = canCreate) { Text(stringResource(Res.string.tag_new_create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
}

/**
 * Renames [tag]. A name that another tag in [existing] already has (whatever its case) merges the two, after asking;
 * the merged tag keeps that tag's spelling. The dialog stays open, saying so, if [onRename] couldn't write the change.
 */
@Composable
internal fun RenameTagDialog(
    tag: String,
    existing: List<String>,
    onRename: suspend (String) -> Boolean,
    onDismiss: () -> Unit,
) {
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(tag, TextRange(0, tag.length)))
    }
    var merging by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val name = Tags.clean(field.text)

    val run: (String) -> Unit = { target ->
        busy = true
        failed = false
        scope.launch {
            if (onRename(target)) {
                onDismiss()
            } else {
                busy = false
                failed = true
            }
        }
    }
    val submit = {
        val other = existing.firstOrNull { Tags.key(it) == Tags.key(name) && Tags.key(it) != Tags.key(tag) }
        if (other != null) merging = other else run(name)
    }
    val canSave = !busy && name.isNotEmpty() && name != tag

    val target = merging
    if (target != null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(Res.string.tag_merge_title, target)) },
            text = {
                DialogContent {
                    Text(stringResource(Res.string.tag_merge_message, tag, target))
                    if (failed) FailedText()
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { run(target) },
                    enabled = !busy,
                ) { Text(stringResource(Res.string.tag_merge_confirm)) }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                ) { Text(stringResource(Res.string.notes_confirm_cancel)) }
            },
        )
        return
    }

    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.tag_rename_title)) },
        text = {
            DialogContent {
                OutlinedTextField(
                    value = field,
                    onValueChange = { if (it.text.length <= Tags.MAX_TAG_LENGTH) field = it },
                    label = { Text(stringResource(Res.string.tag_rename_label)) },
                    prefix = { Text("#") },
                    singleLine = true,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (canSave) submit() }),
                    modifier = Modifier.focusRequester(focus),
                )
                if (failed) FailedText()
            }
        },
        confirmButton = {
            TextButton(onClick = submit, enabled = canSave) { Text(stringResource(Res.string.tag_rename)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
}

/** Asks before removing [tag] from every note; the notes stay. Stays open, saying so, if [onDelete] fails. */
@Composable
internal fun DeleteTagDialog(
    tag: String,
    onDelete: suspend () -> Boolean,
    onDismiss: () -> Unit,
) {
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.tag_delete_title, tag)) },
        text = {
            DialogContent {
                Text(stringResource(Res.string.tag_delete_message))
                if (failed) FailedText()
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    busy = true
                    failed = false
                    scope.launch {
                        if (onDelete()) {
                            onDismiss()
                        } else {
                            busy = false
                            failed = true
                        }
                    }
                },
                enabled = !busy,
            ) { Text(stringResource(Res.string.tag_delete), color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
}

@Composable
private fun FailedText() {
    Text(
        stringResource(Res.string.tag_change_failed),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
    )
}

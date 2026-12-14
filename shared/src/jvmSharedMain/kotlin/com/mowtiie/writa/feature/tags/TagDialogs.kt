package com.mowtiie.writa.feature.tags

import androidx.compose.foundation.layout.Column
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
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.ChoiceRow
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.feature.notes.TagPath
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.tag_change_failed
import com.mowtiie.writa.shared.generated.resources.tag_delete
import com.mowtiie.writa.shared.generated.resources.tag_delete_branch
import com.mowtiie.writa.shared.generated.resources.tag_delete_branch_message
import com.mowtiie.writa.shared.generated.resources.tag_delete_level
import com.mowtiie.writa.shared.generated.resources.tag_delete_message
import com.mowtiie.writa.shared.generated.resources.tag_delete_title
import com.mowtiie.writa.shared.generated.resources.tag_merge_confirm
import com.mowtiie.writa.shared.generated.resources.tag_merge_message
import com.mowtiie.writa.shared.generated.resources.tag_merge_title
import com.mowtiie.writa.shared.generated.resources.tag_move_under_itself
import com.mowtiie.writa.shared.generated.resources.tag_new
import com.mowtiie.writa.shared.generated.resources.tag_new_create
import com.mowtiie.writa.shared.generated.resources.tag_new_exists
import com.mowtiie.writa.shared.generated.resources.tag_new_message
import com.mowtiie.writa.shared.generated.resources.tag_rename
import com.mowtiie.writa.shared.generated.resources.tag_rename_label
import com.mowtiie.writa.shared.generated.resources.tag_rename_title
import com.mowtiie.writa.shared.generated.resources.tag_rename_under
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Names a new tag. A tag lives on notes, so [onCreate] starts a note with it; a name that a tag in [existing] already
 * has (whatever its case) uses that tag's spelling, and the dialog says so.
 */
@Composable
internal fun NewTagDialog(
    existing: List<String>,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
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
                Text(stringResource(Res.string.tag_new_message))
                OutlinedTextField(
                    value = field,
                    onValueChange = { if (Tags.fits(it.text)) field = it },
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

/** Whether [tag] has tags under it and [name] is one of its own places, where it cannot move. */
internal fun movesUnderItself(
    tag: String,
    name: String,
    existing: List<String>,
): Boolean = Tags.countUnder(existing, tag) > 0 && Tags.key(name) != Tags.key(tag) && TagPath.isUnder(name, tag)

/** What renaming [tag] does to the tags under it, or why [name] can't be taken; null when there is nothing to say. */
@Composable
internal fun renameNote(
    tag: String,
    name: String,
    existing: List<String>,
): String? {
    val under = Tags.countUnder(existing, tag)
    return when {
        movesUnderItself(tag, name, existing) -> stringResource(Res.string.tag_move_under_itself)
        under > 0 -> pluralStringResource(Res.plurals.tag_rename_under, under, under)
        else -> null
    }
}

/**
 * Renames [tag], and the tags under it with it. A name that another tag in [existing] already has (whatever its case)
 * merges the two, after asking; the merged tag keeps that tag's spelling. The dialog stays open, saying so, if
 * [onRename] couldn't write the change.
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
    val refused = movesUnderItself(tag, name, existing)
    val canSave = !busy && name.isNotEmpty() && name != tag && !refused
    val note = renameNote(tag, name, existing)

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
                    onValueChange = { if (Tags.fits(it.text)) field = it },
                    label = { Text(stringResource(Res.string.tag_rename_label)) },
                    prefix = { Text("#") },
                    supportingText = note?.let { { Text(it) } },
                    isError = refused,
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

/**
 * Asks before removing [tag] from every note; the notes stay. With tags [under] it, asks too whether they go or move
 * up a level. Stays open, saying so, if [onDelete] fails.
 */
@Composable
internal fun DeleteTagDialog(
    tag: String,
    under: Int,
    onDelete: suspend (keepUnder: Boolean) -> Boolean,
    onDismiss: () -> Unit,
) {
    // Keeping the tags under it loses less, so it is the choice to start with.
    var keepUnder by rememberSaveable { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.tag_delete_title, tag)) },
        text = {
            DialogContent {
                if (under == 0) {
                    Text(stringResource(Res.string.tag_delete_message))
                } else {
                    Text(stringResource(Res.string.tag_delete_branch_message))
                    Column(Modifier.selectableGroup()) {
                        ChoiceRow(
                            label = stringResource(Res.string.tag_delete_level, tag),
                            selected = keepUnder,
                            onClick = { keepUnder = true },
                        )
                        ChoiceRow(
                            label = pluralStringResource(Res.plurals.tag_delete_branch, under, tag, under),
                            selected = !keepUnder,
                            onClick = { keepUnder = false },
                        )
                    }
                }
                if (failed) FailedText()
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    busy = true
                    failed = false
                    scope.launch {
                        if (onDelete(under > 0 && keepUnder)) {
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

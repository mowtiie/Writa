package com.mowtiie.writa.feature.notes.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.core.ui.TextButton
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.editor_tags_create
import com.mowtiie.writa.shared.generated.resources.editor_tags_search
import com.mowtiie.writa.shared.generated.resources.tags_dialog_done
import com.mowtiie.writa.shared.generated.resources.tags_dialog_title
import com.mowtiie.writa.shared.generated.resources.tags_dialog_title_many
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** How a list tags its notes: the tags in use, and adding one to notes or taking it off them. */
class NoteTagging(
    val known: List<String>,
    val onSet: (ids: Collection<Long>, tag: String, add: Boolean) -> Unit,
)

/**
 * "Tags…" for one note or several, without opening them: every tag in use, each ticked when all of [notes] have it,
 * dashed when some do; a click puts it on all of them, or takes it off all when every one has it. The field searches
 * the tags, and a name no tag has can be created (Enter takes it, or the first match). Each change is made at once.
 */
@Composable
internal fun TagNotesDialog(
    notes: List<Note>,
    tagging: NoteTagging,
    onDismiss: () -> Unit,
) {
    var typed by rememberSaveable { mutableStateOf("") }
    val ids = notes.map { it.id }
    val all = (notes.flatMap { it.tags } + tagging.known).distinctBy(Tags::key)
    val wanted = Tags.key(Tags.clean(typed))
    val shown = all.filter { Tags.key(it).contains(wanted) }.sortedByDescending { Tags.key(it) == wanted }
    val creatable = Tags.clean(typed).takeIf { it.isNotEmpty() && all.none { tag -> Tags.key(tag) == wanted } }
    val add = { tag: String ->
        tagging.onSet(ids, tag, true)
        typed = ""
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (notes.size == 1) {
                    stringResource(Res.string.tags_dialog_title)
                } else {
                    pluralStringResource(Res.plurals.tags_dialog_title_many, notes.size, notes.size)
                },
            )
        },
        text = {
            DialogContent {
                OutlinedTextField(
                    value = typed,
                    onValueChange = { if (it.length <= Tags.MAX_TAG_LENGTH) typed = it },
                    label = { Text(stringResource(Res.string.editor_tags_search)) },
                    prefix = { Text("#") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                    keyboardActions =
                        KeyboardActions(onDone = { (creatable ?: shown.firstOrNull())?.let(add) }),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                )
                creatable?.let { name ->
                    TagRow(stringResource(Res.string.editor_tags_create, "#$name"), ToggleableState.Off) { add(name) }
                }
                for (tag in shown) {
                    val having = notes.count { Tags.contains(it.tags, tag) }
                    val state =
                        when (having) {
                            0 -> ToggleableState.Off
                            notes.size -> ToggleableState.On
                            else -> ToggleableState.Indeterminate
                        }
                    TagRow("#$tag", state) { tagging.onSet(ids, tag, state != ToggleableState.On) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.tags_dialog_done)) } },
    )
}

/** A tag with its checkbox, the whole row the target. */
@Composable
private fun TagRow(
    label: String,
    state: ToggleableState,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .triStateToggleable(state = state, role = Role.Checkbox, onClick = onClick),
    ) {
        TriStateCheckbox(state = state, onClick = null)
        Text(label, modifier = Modifier.padding(start = 12.dp))
    }
}

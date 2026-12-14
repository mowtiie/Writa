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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.TagPath
import com.mowtiie.writa.feature.notes.TagTree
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
 * "Tags…" for one note or several, without opening them: every tag in use as a tree, each ticked when all of [notes] have it,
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
    val all = Tags.withAncestors(notes.flatMap { it.tags } + tagging.known)
    val wanted = Tags.clean(typed)
    val creatable = wanted.takeIf { it.isNotEmpty() && !Tags.contains(all, it) }
    // Open to begin with: the way to each tag the notes have.
    var open by rememberSaveable {
        mutableStateOf(
            ArrayList(
                notes
                    .flatMap { it.tags }
                    .flatMap(TagPath::ancestors)
                    .map(Tags::key)
                    .distinct(),
            ),
        )
    }
    val rows = TagTree.rows(all, typed) { Tags.key(it) in open }
    val toggleBranch = { tag: String ->
        val key = Tags.key(tag)
        open = ArrayList(if (key in open) open - key else open + key)
    }
    val add = { tag: String ->
        open = ArrayList(open + TagPath.ancestors(tag).map(Tags::key))
        tagging.onSet(ids, tag, true)
        typed = ""
    }
    // Enter takes the new name, or else the tag of that name, or the first one found.
    val submit = {
        val found = all.filter { Tags.matchesTyped(it, typed) }
        val exact = found.firstOrNull { Tags.key(it) == Tags.key(wanted) }
        (creatable ?: exact ?: found.firstOrNull())?.let(add)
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
                    onValueChange = { if (Tags.fits(it)) typed = it },
                    label = { Text(stringResource(Res.string.editor_tags_search)) },
                    prefix = { Text("#") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                )
                creatable?.let { name ->
                    TagRow(stringResource(Res.string.editor_tags_create, "#$name"), ToggleableState.Off) { add(name) }
                }
                for (row in rows) {
                    val tag = row.tag
                    val having = notes.count { Tags.contains(it.tags, tag) }
                    val state =
                        when (having) {
                            0 -> ToggleableState.Off
                            notes.size -> ToggleableState.On
                            else -> ToggleableState.Indeterminate
                        }
                    TagRow(
                        // A level below another reads as its own name, under its parent.
                        label = if (TagPath.depth(tag) == 0) "#$tag" else TagPath.name(tag),
                        state = state,
                        modifier =
                            Modifier.padding(start = tagIndent(tag)).tagTreeSemantics(row) { toggleBranch(tag) },
                        chevron = {
                            if (row.hasChildren) BranchChevron(row.isOpen, row.canToggle) { toggleBranch(tag) }
                        },
                    ) { tagging.onSet(ids, tag, state != ToggleableState.On) }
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
    modifier: Modifier = Modifier,
    chevron: @Composable () -> Unit = {},
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .triStateToggleable(state = state, role = Role.Checkbox, onClick = onClick),
    ) {
        TriStateCheckbox(state = state, onClick = null)
        Text(label, modifier = Modifier.padding(start = 12.dp).weight(1f))
        chevron()
    }
}

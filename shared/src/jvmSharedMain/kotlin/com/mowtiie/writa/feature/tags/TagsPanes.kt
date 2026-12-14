package com.mowtiie.writa.feature.tags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.core.ui.ListDetailPanes
import com.mowtiie.writa.core.ui.OnShortcut
import com.mowtiie.writa.core.ui.PaneHint
import com.mowtiie.writa.core.ui.Shortcut
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.TopBarTitle
import com.mowtiie.writa.feature.notes.TagPath
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.feature.notes.list.NoteDates
import com.mowtiie.writa.feature.notes.ui.NoteListItem
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_delete
import com.mowtiie.writa.shared.generated.resources.ic_edit
import com.mowtiie.writa.shared.generated.resources.ic_pin
import com.mowtiie.writa.shared.generated.resources.ic_pin_outline
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.tag_change_failed
import com.mowtiie.writa.shared.generated.resources.tag_delete
import com.mowtiie.writa.shared.generated.resources.tag_merge_confirm
import com.mowtiie.writa.shared.generated.resources.tag_merge_message
import com.mowtiie.writa.shared.generated.resources.tag_merge_title
import com.mowtiie.writa.shared.generated.resources.tag_move
import com.mowtiie.writa.shared.generated.resources.tag_note_count
import com.mowtiie.writa.shared.generated.resources.tag_notes_none
import com.mowtiie.writa.shared.generated.resources.tag_pin
import com.mowtiie.writa.shared.generated.resources.tag_rename
import com.mowtiie.writa.shared.generated.resources.tag_rename_label
import com.mowtiie.writa.shared.generated.resources.tag_show_in_notes
import com.mowtiie.writa.shared.generated.resources.tag_unpin
import com.mowtiie.writa.shared.generated.resources.tags_pane_empty
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The desktop's Tags page, as Evernote's: the tags on the left, and the one picked beside them, with its notes, where
 * it is renamed in place (F2, or Rename on the tag or its menu) and deleted (Delete, after asking). "Show in Notes",
 * or a click on one of its notes, opens Notes showing only that tag's notes.
 */
@Composable
internal fun TagsWithDetail(
    state: TagsUiState,
    actions: TagsActions,
    navigation: TagsNavigation,
    selection: TagSelection?,
    onSelect: (String?) -> Unit,
    onToggle: (tag: String, open: Boolean) -> Unit = { _, _ -> },
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    // The tag "Move to…" is asking about, and the move being made: the tag and its new name.
    var asking by rememberSaveable { mutableStateOf<String?>(null) }
    var moving by rememberSaveable { mutableStateOf<String?>(null) }
    var movingTo by rememberSaveable { mutableStateOf("") }
    val move = { tag: String, parent: String? ->
        movingTo = TagPath.movedTo(tag, parent)
        moving = tag
    }
    // A tag that has gone (deleted, renamed elsewhere) is no longer shown.
    val picked = selection?.takeIf { s -> state.allTags.any { Tags.key(it) == Tags.key(s.tag) } }
    ListDetailPanes(
        detailOpen = picked != null,
        list = {
            TagsScreen(
                state = state,
                actions = actions,
                navigation =
                    TagsNavigation(
                        onOpenTag = { tag ->
                            onSelect(tag)
                            editing = false
                        },
                        onOpenDrawer = navigation.onOpenDrawer,
                        onShowInNotes = navigation.onShowInNotes,
                        onNewTagNote = navigation.onNewTagNote,
                    ),
                selectedTag = picked?.tag,
                onToggle = onToggle,
                onMove = move,
                onAskMove = { asking = it },
                onRenameInPlace = { tag ->
                    onSelect(tag)
                    editing = true
                },
            )
        },
        detail = {
            if (picked != null) {
                TagDetail(
                    selection = picked,
                    allTags = state.allTags,
                    editing = editing,
                    onEditingChange = { editing = it },
                    rename = { to -> actions.rename(picked.tag, to).also { if (it) onSelect(to) } },
                    onDelete = { deleting = true },
                    pinned = Tags.key(picked.tag) in state.pinned,
                    onPin = { actions.onPin(picked.tag, it) },
                    onMove =
                        { asking = picked.tag }.takeIf { destinations(picked.tag, state.allTags).isNotEmpty() },
                    onShowInNotes = { noteId -> navigation.onShowInNotes(picked.tag, noteId) },
                )
            }
        },
        empty = { PaneHint(stringResource(Res.string.tags_pane_empty)) },
    )
    asking?.let { tag ->
        MoveTagDialog(tag, state.allTags, onMove = { move(tag, it) }, onDismiss = { asking = null })
    }
    moving?.let { tag ->
        MoveTag(
            tag = tag,
            target = movingTo,
            existing = state.allTags,
            rename = { to ->
                actions.rename(tag, to).also { moved ->
                    // The tag beside the list follows, when it moved.
                    val shown = picked?.tag
                    if (moved && shown != null && TagPath.isUnder(shown, tag)) {
                        onSelect(TagPath.rename(shown, tag, to))
                    }
                }
            },
            onDone = { moving = null },
        )
    }
    if (deleting && picked != null) {
        DeleteTagDialog(
            tag = picked.tag,
            under = Tags.countUnder(state.allTags, picked.tag),
            onDelete = { keepUnder -> actions.delete(picked.tag, keepUnder).also { if (it) onSelect(null) } },
            onDismiss = { deleting = false },
        )
    }
}

/**
 * A tag beside the tags: its name (a field while renaming), Rename, Delete and "Show in Notes" in its bar, how many
 * notes have it and where, then the notes in the list that have it.
 */
@Composable
private fun TagDetail(
    selection: TagSelection,
    allTags: List<String>,
    editing: Boolean,
    onEditingChange: (Boolean) -> Unit,
    rename: suspend (String) -> Boolean,
    onDelete: () -> Unit,
    onShowInNotes: (noteId: Long?) -> Unit,
    pinned: Boolean,
    onPin: (Boolean) -> Unit,
    /** "Move to…"; null when the tag has nowhere to go. */
    onMove: (() -> Unit)? = null,
) {
    val tag = selection.tag
    val summary = selection.summary
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp),
            ) {
                if (editing) {
                    RenameInPlace(tag, allTags, rename, onDone = { onEditingChange(false) }, Modifier.weight(1f))
                } else {
                    TopBarTitle("#$tag", Modifier.weight(1f))
                    val pinLabel = stringResource(if (pinned) Res.string.tag_unpin else Res.string.tag_pin)
                    TooltipIconButton(label = pinLabel, onClick = { onPin(!pinned) }) {
                        Icon(
                            painterResource(if (pinned) Res.drawable.ic_pin else Res.drawable.ic_pin_outline),
                            contentDescription = pinLabel,
                        )
                    }
                    val renameLabel = stringResource(Res.string.tag_rename)
                    TooltipIconButton(label = renameLabel, onClick = { onEditingChange(true) }) {
                        Icon(painterResource(Res.drawable.ic_edit), contentDescription = renameLabel)
                    }
                    val deleteLabel = stringResource(Res.string.tag_delete)
                    TooltipIconButton(label = deleteLabel, onClick = onDelete) {
                        Icon(painterResource(Res.drawable.ic_delete), contentDescription = deleteLabel)
                    }
                    Spacer(Modifier.width(4.dp))
                    onMove?.let { TextButton(onClick = it) { Text(stringResource(Res.string.tag_move)) } }
                    FilledTonalButton(onClick = { onShowInNotes(null) }) {
                        Text(stringResource(Res.string.tag_show_in_notes))
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val count = summary?.total ?: selection.notes.size
            val where = summary?.let { whereText(it) }
            Text(
                listOfNotNull(
                    pluralStringResource(Res.plurals.tag_note_count, count, count),
                    where,
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            )
            if (selection.notes.isEmpty()) {
                PaneHint(stringResource(Res.string.tag_notes_none))
            } else {
                val dates = remember { NoteDates() }
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(selection.notes, key = { _, note -> note.id }) { index, note ->
                        NoteListItem(
                            note = note,
                            dates = dates,
                            shapes = ListItemDefaults.segmentedShapes(index = index, count = selection.notes.size),
                            onClick = { onShowInNotes(note.id) },
                            onLongClick = { onShowInNotes(note.id) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * The tag's name as a field, everything selected: Enter renames (after asking, when another tag has the name, to
 * merge them), Esc or the same name leaves it as it was. It stays open, saying so, if the change could not be written.
 */
@Composable
private fun RenameInPlace(
    tag: String,
    allTags: List<String>,
    rename: suspend (String) -> Boolean,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var field by remember(tag) { mutableStateOf(TextFieldValue(tag, TextRange(0, tag.length))) }
    var merging by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    OnShortcut(Shortcut.Close) { onDone() }

    val run: (String) -> Unit = { target ->
        scope.launch {
            if (rename(target)) onDone() else failed = true
        }
    }
    val submit = submit@{
        val name = Tags.clean(field.text)
        if (movesUnderItself(tag, name, allTags)) return@submit
        val other = allTags.firstOrNull { Tags.key(it) == Tags.key(name) && Tags.key(it) != Tags.key(tag) }
        when {
            name.isEmpty() || name == tag -> onDone()
            other != null -> merging = other
            else -> run(name)
        }
    }
    Column(modifier) {
        OutlinedTextField(
            value = field,
            onValueChange = { if (Tags.fits(it.text)) field = it },
            label = { Text(stringResource(Res.string.tag_rename_label)) },
            prefix = { Text("#") },
            supportingText = renameNote(tag, Tags.clean(field.text), allTags)?.let { { Text(it) } },
            isError = movesUnderItself(tag, Tags.clean(field.text), allTags),
            singleLine = true,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).focusRequester(focus),
        )
        if (failed) {
            Text(
                stringResource(Res.string.tag_change_failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
    merging?.let { target ->
        AlertDialog(
            onDismissRequest = { merging = null },
            title = { Text(stringResource(Res.string.tag_merge_title, target)) },
            text = { DialogContent { Text(stringResource(Res.string.tag_merge_message, tag, target)) } },
            confirmButton = {
                TextButton(onClick = {
                    merging = null
                    run(target)
                }) { Text(stringResource(Res.string.tag_merge_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { merging = null }) { Text(stringResource(Res.string.notes_confirm_cancel)) }
            },
        )
    }
}

package com.mowtiie.writa.feature.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.R
import com.mowtiie.writa.core.ui.submitOnHardwareEnter
import com.mowtiie.writa.feature.notes.Tags
import kotlinx.coroutines.launch

/**
 * The note's tags as chips, each removed with a tap, and an Add tag chip that opens the [TagPicker]. Takes no room
 * beyond one row, so the title leads straight into the content.
 */
@Composable
internal fun TagRow(
    state: EditorUiState,
    actions: EditorActions,
    modifier: Modifier = Modifier,
) {
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        for (tag in state.draft.tags) {
            val remove = stringResource(R.string.editor_remove_tag, tag)
            InputChip(
                selected = false,
                onClick = { actions.onTagRemove(tag) },
                label = { Text(tag) },
                // Chip-sized, like the Add tag chip's plus.
                trailingIcon = {
                    Icon(Icons.Default.Close, contentDescription = null, Modifier.size(InputChipDefaults.IconSize))
                },
                modifier = Modifier.semantics { contentDescription = remove },
            )
        }
        AssistChip(
            onClick = {
                actions.onTagPickerOpened()
                pickerOpen = true
            },
            label = { Text(stringResource(R.string.editor_add_tag)) },
            leadingIcon = {
                Icon(
                    Icons.Default.Add,
                    contentDescription = null,
                    Modifier.size(AssistChipDefaults.IconSize),
                )
            },
        )
    }
    if (pickerOpen) {
        TagPicker(
            state = state,
            actions = actions,
            onClose = {
                pickerOpen = false
                actions.onTagPickerClosed()
            },
        )
    }
}

/**
 * Every tag in use, to tick on or off for this note, with a search that also creates a tag that does not exist yet.
 * The note's own tags come first, then the others most used first, in the order they had when the picker opened.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TagPicker(
    state: EditorUiState,
    actions: EditorActions,
    onClose: () -> Unit,
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { sheetState.hide() }.invokeOnCompletion { onClose() } }
    val count = state.draft.tags.size
    val full = count >= Tags.MAX_TAGS_PER_NOTE
    val limitError =
        if (state.tagLimitReached) {
            pluralStringResource(R.plurals.editor_error_tags_limit, Tags.MAX_TAGS_PER_NOTE, Tags.MAX_TAGS_PER_NOTE)
        } else {
            null
        }
    val countColor = if (full) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    val creatable = state.creatableTag
    // The order is fixed when the picker opens, so a row does not jump away from the finger that ticked it.
    val opened = rememberSaveable { ArrayList(TagEntry.choices(state.knownTags, state.draft.tags, "").map(Tags::key)) }
    // Unsaved tags go first (the note's own, then the ones made here) and keep their place whether ticked or not.
    val order = (state.pickerTags.map(Tags::key) + opened).distinct()
    val choices = TagEntry.inOrder(state.tagChoices, order)

    // A fixed height: the sheet does not grow and shrink as tags are typed, created or filtered away. It also keeps
    // the sheet on screen: a sheet that changed height while a back press closed the keyboard could end up placed
    // off screen, still open, with its empty window swallowing every tap on the editor (Material 3 1.4.0).
    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheetState) {
        Column(Modifier.fillMaxHeight(SHEET_HEIGHT_FRACTION)) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.editor_tags_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.editor_tags_count, count, Tags.MAX_TAGS_PER_NOTE),
                        style = MaterialTheme.typography.labelLarge,
                        color = countColor,
                    )
                }
                TextField(
                    value = state.tagInput,
                    onValueChange = actions.onTagInputChange,
                    placeholder = { Text(stringResource(R.string.editor_tags_search)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                    isError = limitError != null,
                    supportingText = limitError?.let { { Text(it) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { actions.onTagCommit() }),
                    modifier =
                        Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth()
                            .submitOnHardwareEnter(actions.onTagCommit)
                            .semantics { limitError?.let { error(it) } },
                )
            }
            LazyColumn(
                Modifier.weight(1f).padding(top = 8.dp).testTag(TAG_CHOICES),
                // Ticked rows are filled: a small gap keeps them apart, as in a segmented list.
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                if (creatable != null) {
                    item(key = "create") {
                        CreateTagRow(creatable, enabled = !full, onClick = actions.onTagCommit)
                    }
                }
                items(choices, key = { Tags.key(it) }) { tag ->
                    val checked = Tags.contains(state.draft.tags, tag)
                    TagChoiceRow(tag, checked, enabled = checked || !full, onToggle = { actions.onTagToggle(tag) })
                }
                if (choices.isEmpty() && creatable == null) {
                    item(key = "empty") {
                        Text(
                            text = stringResource(R.string.editor_tags_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = close) { Text(stringResource(R.string.editor_tags_done)) }
            }
        }
    }
}

/** Adds the typed text as a new tag: a single-action list item. */
@Composable
private fun CreateTagRow(
    tag: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    ListItem(
        onClick = onClick,
        enabled = enabled,
        colors = pickerColors().copy(contentColor = primary, leadingContentColor = primary),
        leadingContent = { Icon(Icons.Default.Add, contentDescription = null) },
        modifier = Modifier.padding(horizontal = RowMargin),
    ) { Text(stringResource(R.string.editor_tags_create, tag)) }
}

/**
 * A tag to tick on or off: a multi-select list item. It is read out as a checkbox, and a ticked tag shows it twice,
 * with its checkbox and a filled row, so the choice never depends on colour alone.
 */
@Composable
private fun TagChoiceRow(
    tag: String,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    ListItem(
        checked = checked,
        onCheckedChange = { onToggle() },
        enabled = enabled,
        colors = pickerColors(),
        leadingContent = { Checkbox(checked = checked, onCheckedChange = null, enabled = enabled) },
        modifier = Modifier.padding(horizontal = RowMargin),
    ) { Text(tag) }
}

/** The sheet's own colour behind the rows; a ticked row is filled as selected. */
@Composable
private fun pickerColors() = ListItemDefaults.colors(containerColor = Color.Transparent)

/** Lines a ticked row's rounded fill up with the search field above it. */
private val RowMargin = 16.dp

/** How much of the screen the tag picker takes, whatever it lists. */
private const val SHEET_HEIGHT_FRACTION = 0.7f

/** The tag picker's list, for tests that scroll it. */
internal const val TAG_CHOICES = "tag_choices"

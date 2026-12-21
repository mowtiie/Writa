package com.mowtiie.writa.feature.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.editor_tags_create
import com.mowtiie.writa.shared.generated.resources.editor_tags_empty
import com.mowtiie.writa.shared.generated.resources.editor_tags_search
import com.mowtiie.writa.shared.generated.resources.editor_tags_title
import com.mowtiie.writa.shared.generated.resources.ic_check
import com.mowtiie.writa.shared.generated.resources.ic_label
import com.mowtiie.writa.shared.generated.resources.ic_plus
import com.mowtiie.writa.shared.generated.resources.ic_search
import com.mowtiie.writa.shared.generated.resources.tags_dialog_done
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The desktop's "+ Tag": every tag in use as a chip, the note's own ticked, with a search on top. A click puts a tag on
 * the note or takes it off. Typing narrows the chips and outlines the one Enter would add; a name no tag has is offered
 * as a new one. Enter in the empty search is Done. The tags are part of the note's draft, saved with it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TagPickerDialog(
    state: EditorUiState,
    actions: EditorActions,
    onClose: () -> Unit,
) {
    // The order is fixed when the dialog opens, so a chip does not move away from the pointer that ticked it.
    val opened = remember { TagEntry.choices(state.knownTags, state.draft.tags, "").map(Tags::key) }
    val order = (state.pickerTags.map(Tags::key) + opened).distinct()
    val choices = TagEntry.inOrder(state.tagChoices, order)
    val creatable = state.creatableTag
    val typed = Tags.key(Tags.clean(state.tagInput))
    // What Enter adds: the tag of that very name, else the first match, else (below) the new one.
    val target =
        if (typed.isEmpty()) {
            null
        } else {
            choices.firstOrNull { Tags.key(it) == typed } ?: choices.firstOrNull()
        }
    val submit = {
        when {
            target != null -> {
                if (!Tags.contains(state.draft.tags, target)) actions.onTagToggle(target)
                actions.onTagInputChange("")
            }

            creatable != null -> {
                actions.onTagCommit()
            }

            else -> {
                onClose()
            }
        }
    }

    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val hint = stringResource(Res.string.editor_tags_search)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(Res.string.editor_tags_title)) },
        text = {
            DialogContent(Modifier.width(DialogWidth)) {
                OutlinedTextField(
                    value = state.tagInput,
                    onValueChange = actions.onTagInputChange,
                    placeholder = { Text(hint) },
                    leadingIcon = { Icon(painterResource(Res.drawable.ic_search), contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .focusRequester(focus)
                            .onPreviewKeyEvent { event ->
                                val enter = event.key == Key.Enter || event.key == Key.NumPadEnter
                                if (enter && event.type == KeyEventType.KeyDown) submit()
                                enter
                            },
                )
                // As tall as the chips, up to a limit; past it they scroll under the search, between two lines.
                val scroll = rememberScrollState()
                // The chip Enter takes is at the top: back there when the search changes.
                LaunchedEffect(state.tagInput) { scroll.scrollTo(0) }
                if (scroll.canScrollBackward) HorizontalDivider(Modifier.padding(top = 8.dp))
                Box(Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(max = ChipsMaxHeight)) {
                    if (choices.isEmpty() && creatable == null) {
                        NoTags()
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().verticalScroll(scroll),
                        ) {
                            for (tag in choices) {
                                PickerChip(
                                    tag = tag,
                                    selected = Tags.contains(state.draft.tags, tag),
                                    isTarget = tag == target,
                                    onClick = { actions.onTagToggle(tag) },
                                )
                            }
                            // After the matches, so what Enter takes comes first.
                            if (creatable != null) {
                                AssistChip(
                                    onClick = actions.onTagCommit,
                                    label = { Text(stringResource(Res.string.editor_tags_create, "#$creatable")) },
                                    leadingIcon = {
                                        Icon(painterResource(Res.drawable.ic_plus), null, Modifier.size(16.dp))
                                    },
                                )
                            }
                        }
                    }
                }
                if (scroll.canScrollForward) HorizontalDivider()
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(Res.string.tags_dialog_done)) } },
    )
}

@Composable
private fun PickerChip(
    tag: String,
    selected: Boolean,
    isTarget: Boolean,
    onClick: () -> Unit,
) {
    val outline = MaterialTheme.colorScheme.primary
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text("#$tag") },
        leadingIcon =
            if (selected) {
                { Icon(painterResource(Res.drawable.ic_check), null, Modifier.size(16.dp)) }
            } else {
                null
            },
        border =
            if (isTarget) {
                FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = outline,
                    selectedBorderColor = outline,
                    borderWidth = 2.dp,
                    selectedBorderWidth = 2.dp,
                )
            } else {
                FilterChipDefaults.filterChipBorder(enabled = true, selected = selected)
            },
    )
}

/** Before the first tag exists: the search above is how one is made. */
@Composable
private fun NoTags() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
    ) {
        Icon(
            painterResource(Res.drawable.ic_label),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp),
        )
        Text(
            stringResource(Res.string.editor_tags_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

private val DialogWidth = 400.dp
private val ChipsMaxHeight = 320.dp

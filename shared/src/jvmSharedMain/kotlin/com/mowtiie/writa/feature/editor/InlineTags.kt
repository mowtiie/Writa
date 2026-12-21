package com.mowtiie.writa.feature.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.mowtiie.writa.core.ui.OnShortcut
import com.mowtiie.writa.core.ui.Shortcut
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.editor_add_tag
import com.mowtiie.writa.shared.generated.resources.editor_tag_field
import com.mowtiie.writa.shared.generated.resources.editor_tag_remove
import com.mowtiie.writa.shared.generated.resources.editor_tags_create
import com.mowtiie.writa.shared.generated.resources.ic_close
import com.mowtiie.writa.shared.generated.resources.ic_plus
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Whether the desktop editor's tag field is open; the editor's Tags menu item opens it. */
internal class InlineTagField {
    var isOpen by mutableStateOf(false)
    val focus = FocusRequester()
}

/** The editor's tag field, when it has one (the desktop's); the phone opens the tags page instead. */
internal val LocalInlineTagField = staticCompositionLocalOf<InlineTagField?> { null }

/** One line of the tag field's suggestions: a tag in use, or the typed name as a new one. */
private class TagSuggestion(
    val tag: String,
    val isNew: Boolean,
)

/** How many tags in use the field suggests at once. */
private const val SUGGESTIONS_SHOWN = 8

/**
 * The desktop's note tags, in the footer at the bottom left (as Joplin has them), edited in place: each tag a chip
 * with × to take it off, then "+ Tag", which becomes a field. Typing suggests the tags in use, the one that matches
 * first, then "Create #name"; ↑ ↓ pick, Enter or a comma adds and the field stays for another, Backspace in the empty
 * field takes the last tag off, Esc or leaving the field closes it. The tags are part of the note's draft, saved with
 * it. A row that outgrows the room scrolls sideways, to the newest tag.
 */
@Composable
internal fun FooterTags(
    state: EditorUiState,
    actions: EditorActions,
    field: InlineTagField,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    LaunchedEffect(state.draft.tags.size, field.isOpen) { scroll.animateScrollTo(scroll.maxValue) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.horizontalScroll(scroll),
    ) {
        for (tag in state.draft.tags) {
            TagChip(tag, onRemove = { actions.onTagToggle(tag) })
        }
        if (field.isOpen) {
            TagInput(state, actions, field)
        } else {
            AddTagButton(
                onClick = {
                    actions.onTagPickerOpened()
                    field.isOpen = true
                },
            )
        }
    }
}

/** A tag on the note: its name, and × to take it off (the one stop for the keyboard, read "Remove #name"). */
@Composable
private fun TagChip(
    tag: String,
    onRemove: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp, end = 2.dp)) {
            Text("#$tag", style = MaterialTheme.typography.labelLarge)
            val remove = stringResource(Res.string.editor_tag_remove, tag)
            IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                Icon(
                    painterResource(Res.drawable.ic_close),
                    contentDescription = remove,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

/** "+ Tag", after the tags in the footer: it becomes the field. */
@Composable
internal fun AddTagButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        color = MaterialTheme.colorScheme.background,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Icon(painterResource(Res.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(Res.string.editor_add_tag), style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** The field "+ Tag" becomes, with its suggestions under it. */
@Composable
private fun TagInput(
    state: EditorUiState,
    actions: EditorActions,
    field: InlineTagField,
) {
    val suggestions = suggestionsFor(state)
    var highlight by remember(state.tagInput) { mutableIntStateOf(0) }
    val close = {
        actions.onTagPickerClosed()
        field.isOpen = false
    }
    val pick = { suggestion: TagSuggestion ->
        if (suggestion.isNew) {
            actions.onTagCommit()
        } else {
            actions.onTagToggle(suggestion.tag)
            actions.onTagInputChange("")
        }
    }
    // Esc closes the field, not the note (the field's answer is registered after the editor's).
    OnShortcut(Shortcut.Close) { close() }
    LaunchedEffect(Unit) { field.focus.requestFocus() }

    val label = stringResource(Res.string.editor_tag_field)
    Box {
        BasicTextField(
            value = state.tagInput,
            onValueChange = actions.onTagInputChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
            modifier =
                Modifier
                    .width(FieldWidth)
                    .focusRequester(field.focus)
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.DirectionDown -> {
                                highlight = (highlight + 1).coerceAtMost(suggestions.lastIndex.coerceAtLeast(0))
                            }

                            Key.DirectionUp -> {
                                highlight = (highlight - 1).coerceAtLeast(0)
                            }

                            Key.Enter, Key.NumPadEnter -> {
                                suggestions.getOrNull(highlight)?.let(pick)
                                    ?: if (state.tagInput.isNotBlank()) actions.onTagCommit() else close()
                            }

                            Key.Backspace -> {
                                val last = state.draft.tags.lastOrNull()
                                if (state.tagInput.isNotEmpty() || last == null) return@onPreviewKeyEvent false
                                actions.onTagToggle(last)
                            }

                            else -> {
                                return@onPreviewKeyEvent false
                            }
                        }
                        true
                    }.semantics { contentDescription = label },
            decorationBox = { inner ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            "#",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Box(Modifier.padding(start = 2.dp)) {
                            if (state.tagInput.isEmpty()) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            inner()
                        }
                    }
                }
            },
        )
        // Under the field, without taking the focus from it: typing goes on while the list shows.
        DropdownMenu(
            expanded = suggestions.isNotEmpty(),
            onDismissRequest = close,
            properties = PopupProperties(focusable = false),
            modifier = Modifier.widthIn(min = FieldWidth),
        ) {
            suggestions.forEachIndexed { index, suggestion ->
                val text =
                    if (suggestion.isNew) {
                        stringResource(Res.string.editor_tags_create, "#${suggestion.tag}")
                    } else {
                        "#${suggestion.tag}"
                    }
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = { pick(suggestion) },
                    modifier =
                        if (index == highlight) {
                            Modifier.background(MaterialTheme.colorScheme.secondaryContainer)
                        } else {
                            Modifier
                        },
                )
            }
        }
    }
}

/**
 * The tags in use that the note does not have, the one matching what was typed first, then the rest that contain it;
 * at the end, what was typed as a new tag when no tag has that name.
 */
private fun suggestionsFor(state: EditorUiState): List<TagSuggestion> {
    val typed = Tags.key(Tags.clean(state.tagInput))
    val existing =
        state.tagChoices
            .filterNot { Tags.contains(state.draft.tags, it) }
            .sortedByDescending { Tags.key(it) == typed }
            .take(SUGGESTIONS_SHOWN)
            .map { TagSuggestion(it, isNew = false) }
    return existing + listOfNotNull(state.creatableTag?.let { TagSuggestion(it, isNew = true) })
}

private val FieldWidth = 160.dp

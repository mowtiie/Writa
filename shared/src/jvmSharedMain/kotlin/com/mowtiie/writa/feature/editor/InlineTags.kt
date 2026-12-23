package com.mowtiie.writa.feature.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.IconButton
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.editor_add_tag
import com.mowtiie.writa.shared.generated.resources.editor_tag_remove
import com.mowtiie.writa.shared.generated.resources.ic_close
import com.mowtiie.writa.shared.generated.resources.ic_plus
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Whether the desktop editor's tag dialog is open; "+ Tag" and the editor's Tags menu item open it. */
internal class InlineTagField {
    var isOpen by mutableStateOf(false)
}

/** The editor's tag dialog, when it has one (the desktop's); the phone opens the tags page instead. */
internal val LocalInlineTagField = staticCompositionLocalOf<InlineTagField?> { null }

/**
 * The desktop's note tags, in the footer at the bottom left (as Joplin has them): each tag a chip with × to take it
 * off, then "+ Tag", which opens [TagPickerDialog]. A row that outgrows the room scrolls sideways, to the newest tag.
 */
@Composable
internal fun FooterTags(
    state: EditorUiState,
    actions: EditorActions,
    field: InlineTagField,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    LaunchedEffect(state.draft.tags.size) { scroll.animateScrollTo(scroll.maxValue) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.horizontalScroll(scroll),
    ) {
        for (tag in state.draft.tags) {
            TagChip(tag, onRemove = { actions.onTagToggle(tag) })
        }
        AddTagButton(
            onClick = {
                actions.onTagPickerOpened()
                field.isOpen = true
            },
        )
    }
    if (field.isOpen) {
        TagPickerDialog(state, actions) {
            actions.onTagPickerClosed()
            field.isOpen = false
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

/** "+ Tag", after the tags in the footer. */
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

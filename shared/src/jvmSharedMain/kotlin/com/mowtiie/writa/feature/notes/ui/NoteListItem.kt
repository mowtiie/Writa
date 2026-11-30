package com.mowtiie.writa.feature.notes.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.core.ui.LocalPaneColor
import com.mowtiie.writa.core.ui.RightClickItem
import com.mowtiie.writa.core.ui.ScrollToTopWhenFirstItemChanges
import com.mowtiie.writa.core.ui.WithoutPersonalizedLearning
import com.mowtiie.writa.core.ui.markdown.LocalRenderMarkdown
import com.mowtiie.writa.core.ui.markdown.MarkdownPlain
import com.mowtiie.writa.core.ui.theme.LocalSerifFont
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.RefreshFailure
import com.mowtiie.writa.feature.notes.Sort
import com.mowtiie.writa.feature.notes.SyncState
import com.mowtiie.writa.feature.notes.list.NoteDates
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_check_circle
import com.mowtiie.writa.shared.generated.resources.ic_pin
import com.mowtiie.writa.shared.generated.resources.notes_actions
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.notes_edited
import com.mowtiie.writa.shared.generated.resources.notes_more_tags
import com.mowtiie.writa.shared.generated.resources.notes_pinned
import com.mowtiie.writa.shared.generated.resources.notes_sync_failed
import com.mowtiie.writa.shared.generated.resources.notes_sync_pending
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { DialogContent { Text(message) } },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
}

/** The note open in the editor beside the list (the desktop's), highlighted there; null when none is. */
val LocalOpenNote = compositionLocalOf<Long?> { null }

/**
 * A note in a list, as a Material segmented list item: its tags as the overline, its title as the headline, and a
 * short preview with its date and sync state as supporting text, so it never takes more than three lines below the
 * title. A pinned note ends with a pin. Tapping calls [onClick]; a long press calls [onLongClick].
 *
 * While the list is selecting notes, [selected] is not null: the note starts with a check circle, is filled when
 * selected, and screen readers hear it as a checked or unchecked toggle; a tap still calls [onClick].
 *
 * [shapes] come from [ListItemDefaults.segmentedShapes], so the notes on a screen read as one group.
 */
@Composable
fun NoteListItem(
    note: Note,
    dates: NoteDates,
    shapes: ListItemShapes,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    // The notes list shows pinned notes under their own heading instead; the archive and the trash show the pin.
    showPinned: Boolean = true,
    selected: Boolean? = null,
    onLongClickLabel: String = stringResource(Res.string.notes_actions),
    /** Shown as icons at the note's end while the pointer is over it (the desktop's; the phone swipes instead). */
    hoverActions: List<RightClickItem> = emptyList(),
) {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    val renderMarkdown = LocalRenderMarkdown.current
    val snippet =
        remember(note.content, renderMarkdown) {
            val content = note.content.orEmpty()
            if (renderMarkdown) MarkdownPlain.snippet(content) else content
        }
    val overline: (@Composable () -> Unit)? =
        if (note.tags.isNotEmpty()) {
            {
                Text(
                    text = tagsLine(note.tags),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            null
        }
    val supporting: @Composable () -> Unit = {
        Column {
            if (snippet.isNotEmpty()) {
                Text(
                    text = snippet,
                    fontFamily = LocalSerifFont.current,
                    maxLines = SNIPPET_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // Regular weight and a step quieter than the text, so the title and the text lead.
            Text(
                text = footerOf(note, dates),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
    val trailing: (@Composable () -> Unit)? =
        if (note.pinned && showPinned) {
            {
                Icon(
                    painter = painterResource(Res.drawable.ic_pin),
                    contentDescription = stringResource(Res.string.notes_pinned),
                    modifier = Modifier.size(PinSize),
                )
            }
        } else {
            null
        }
    val title: @Composable () -> Unit = {
        Text(
            text = note.title,
            fontFamily = LocalSerifFont.current,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    if (selected == null) {
        // The note open beside the list stands out, and screen readers hear it as the selected one.
        val open = LocalOpenNote.current == note.id
        val shownTrailing =
            if (hovered && hoverActions.isNotEmpty()) {
                { HoverActions(hoverActions) }
            } else {
                trailing
            }
        SegmentedListItem(
            onClick = onClick,
            onLongClick = onLongClick,
            onLongClickLabel = onLongClickLabel,
            shapes = shapes,
            colors = if (open) openNoteListItemColors() else noteListItemColors(),
            modifier =
                modifier.fillMaxWidth().hoverable(hover).then(
                    if (open) {
                        Modifier.openMark(MaterialTheme.colorScheme.primary).semantics { this.selected = true }
                    } else {
                        Modifier
                    },
                ),
            overlineContent = overline,
            supportingContent = supporting,
            trailingContent = shownTrailing,
            content = title,
        )
    } else {
        SegmentedListItem(
            checked = selected,
            onCheckedChange = { onClick() },
            onLongClick = onLongClick,
            onLongClickLabel = onLongClickLabel,
            shapes = shapes,
            colors = noteListItemColors(),
            modifier = modifier.fillMaxWidth(),
            leadingContent = { SelectionMark(selected) },
            overlineContent = overline,
            supportingContent = supporting,
            trailingContent = trailing,
            content = title,
        )
    }
}

/** A filled check when selected, an empty ring when not. The item's own semantics say which, so it has no label. */
@Composable
private fun SelectionMark(selected: Boolean) {
    if (selected) {
        Icon(
            painterResource(Res.drawable.ic_check_circle),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(SelectionMarkSize),
        )
    } else {
        Box(
            Modifier
                .size(SelectionMarkSize)
                .padding(2.dp)
                .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape),
        )
    }
}

private val SelectionMarkSize = 24.dp

/** Filled rows that stand out from the screen's background, like the groups in the settings. */
@Composable
internal fun noteListItemColors() =
    ListItemDefaults.segmentedColors(
        // On the desktop's tinted list column, a step further from it, so the notes stand out (frame 01).
        containerColor =
            if (LocalPaneColor.current != null) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
    )

/**
 * The open note's mark: a short bar in [color] at the item's start, so the note beside the list is plain to see in
 * light themes too, where its container is close to the others'.
 */
private fun Modifier.openMark(color: Color): Modifier =
    drawWithContent {
        drawContent()
        val inset = OpenMarkInset.toPx()
        val width = OpenMarkWidth.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(0f, inset),
            size = Size(width, size.height - 2 * inset),
            cornerRadius = CornerRadius(width / 2),
        )
    }

private val OpenMarkWidth = 4.dp
private val OpenMarkInset = 16.dp

/** The hover actions: small icon buttons, each read out by its label. */
@Composable
private fun HoverActions(actions: List<RightClickItem>) {
    Row {
        for (action in actions) {
            IconButton(onClick = action.onClick, modifier = Modifier.size(HoverButtonSize)) {
                Icon(
                    painterResource(checkNotNull(action.icon)),
                    contentDescription = action.label,
                    modifier = Modifier.size(PinSize),
                )
            }
        }
    }
}

private val HoverButtonSize = 32.dp

/** The open note's colours: the same container as a selected note, without the selection's tick. */
@Composable
private fun openNoteListItemColors() =
    ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
    )

/** The space between a list of notes and the screen's edges, as in the settings. */
internal val NoteListMargin = 16.dp

private const val SNIPPET_LINES = 2

private val PinSize = 20.dp

@Composable
private fun tagsLine(tags: List<String>): String {
    val shown = tags.take(MAX_TAGS_SHOWN).joinToString("  ") { "#$it" }
    val hidden = tags.size - MAX_TAGS_SHOWN
    return if (hidden > 0) "$shown  ${stringResource(Res.string.notes_more_tags, hidden)}" else shown
}

private const val MAX_TAGS_SHOWN = 3

@Composable
private fun footerOf(
    note: Note,
    dates: NoteDates,
): String {
    val edited = stringResource(Res.string.notes_edited, dates.format(note.updatedAt).orEmpty())
    val date = if (note.isEdited) edited else dates.format(note.createdAt).orEmpty()
    val sync =
        when (note.syncState) {
            SyncState.Synced, SyncState.Local -> null
            SyncState.Pending -> stringResource(Res.string.notes_sync_pending)
            SyncState.Failed -> stringResource(Res.string.notes_sync_failed)
        }
    return listOfNotNull(date.takeIf { it.isNotEmpty() }, sync).joinToString(" · ")
}

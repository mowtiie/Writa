package com.mowtiie.writa.feature.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.LocalShortcuts
import com.mowtiie.writa.core.ui.Shortcut
import com.mowtiie.writa.core.ui.TextMenuItem
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.WithoutPersonalizedLearning
import com.mowtiie.writa.core.ui.markdown.FormatAction
import com.mowtiie.writa.core.ui.markdown.LocalRenderMarkdown
import com.mowtiie.writa.core.ui.markdown.LocalTableEdit
import com.mowtiie.writa.core.ui.markdown.MarkdownFormatting
import com.mowtiie.writa.core.ui.markdown.TableCell
import com.mowtiie.writa.core.ui.markdown.TableEditing
import com.mowtiie.writa.core.ui.markdown.format
import com.mowtiie.writa.core.ui.markdown.setHeading
import com.mowtiie.writa.core.ui.markdown.tableAction
import com.mowtiie.writa.core.ui.menuItemIcon
import com.mowtiie.writa.core.ui.menuItemKeys
import com.mowtiie.writa.core.ui.menuItemTick
import com.mowtiie.writa.feature.notes.list.NoteDates
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.editor_add_tag
import com.mowtiie.writa.shared.generated.resources.editor_format_bar
import com.mowtiie.writa.shared.generated.resources.editor_format_more
import com.mowtiie.writa.shared.generated.resources.editor_menu_list
import com.mowtiie.writa.shared.generated.resources.editor_menu_save
import com.mowtiie.writa.shared.generated.resources.editor_menu_tags
import com.mowtiie.writa.shared.generated.resources.editor_redo
import com.mowtiie.writa.shared.generated.resources.editor_saved
import com.mowtiie.writa.shared.generated.resources.editor_status_characters
import com.mowtiie.writa.shared.generated.resources.editor_status_characters_selected
import com.mowtiie.writa.shared.generated.resources.editor_status_edited
import com.mowtiie.writa.shared.generated.resources.editor_status_edited_hours
import com.mowtiie.writa.shared.generated.resources.editor_status_edited_minutes
import com.mowtiie.writa.shared.generated.resources.editor_status_edited_now
import com.mowtiie.writa.shared.generated.resources.editor_status_shortcuts_button
import com.mowtiie.writa.shared.generated.resources.editor_status_words
import com.mowtiie.writa.shared.generated.resources.editor_status_words_selected
import com.mowtiie.writa.shared.generated.resources.editor_style_heading
import com.mowtiie.writa.shared.generated.resources.editor_style_normal
import com.mowtiie.writa.shared.generated.resources.editor_text_style
import com.mowtiie.writa.shared.generated.resources.editor_undo
import com.mowtiie.writa.shared.generated.resources.editor_view
import com.mowtiie.writa.shared.generated.resources.ic_arrow_back
import com.mowtiie.writa.shared.generated.resources.ic_arrow_drop_down
import com.mowtiie.writa.shared.generated.resources.ic_check
import com.mowtiie.writa.shared.generated.resources.ic_check_circle
import com.mowtiie.writa.shared.generated.resources.ic_copy
import com.mowtiie.writa.shared.generated.resources.ic_edit
import com.mowtiie.writa.shared.generated.resources.ic_format_heading
import com.mowtiie.writa.shared.generated.resources.ic_format_paragraph
import com.mowtiie.writa.shared.generated.resources.ic_keyboard
import com.mowtiie.writa.shared.generated.resources.ic_more_horiz
import com.mowtiie.writa.shared.generated.resources.ic_plus
import com.mowtiie.writa.shared.generated.resources.ic_redo
import com.mowtiie.writa.shared.generated.resources.ic_save
import com.mowtiie.writa.shared.generated.resources.ic_undo
import com.mowtiie.writa.shared.generated.resources.navigate_up
import com.mowtiie.writa.shared.generated.resources.table_copy_csv
import com.mowtiie.writa.shared.generated.resources.table_edit
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import java.time.Instant

/** The writing column's widest: long lines stay readable on a wide window (frame 00). */
internal val WritingWidth = 720.dp

/**
 * The note's tags as chips under the title, then "+ Tag" (frames 01, 05b, 06). Any of them opens the tags page.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TagChips(
    tags: List<String>,
    onOpenTags: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tagsLabel = stringResource(Res.string.editor_menu_tags)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        for (tag in tags) {
            Surface(
                onClick = onOpenTags,
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.semantics { onClick(label = tagsLabel, action = null) },
            ) {
                Text(
                    "#$tag",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
        Surface(
            onClick = onOpenTags,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            color = MaterialTheme.colorScheme.background,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(painterResource(Res.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(Res.string.editor_add_tag), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/**
 * The line under the desktop's editor, in the editor's colour with a line above it: when the note was last edited
 * ("Edited 5 minutes ago", kept up to date), then at the end its words and characters ("12 of 340 words" while text is
 * selected) and a button for the keyboard shortcuts (Ctrl+/).
 */
@Composable
internal fun EditorStatusLine(
    state: EditorUiState,
    actions: EditorActions,
    content: TextFieldState?,
) {
    // The time moves on while the note stays open: once a minute is enough for "minutes ago".
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(STATUS_TICK_MS)
            now = Instant.now()
        }
    }
    val dates = remember { NoteDates() }
    val edited =
        state.updatedAt?.takeUnless { state.isNew }?.let { at ->
            when (val ago = EditedAgo.of(at, now)) {
                EditedAgo.JustNow -> {
                    stringResource(Res.string.editor_status_edited_now)
                }

                is EditedAgo.Minutes -> {
                    pluralStringResource(
                        Res.plurals.editor_status_edited_minutes,
                        ago.count,
                        ago.count,
                    )
                }

                is EditedAgo.Hours -> {
                    pluralStringResource(Res.plurals.editor_status_edited_hours, ago.count, ago.count)
                }

                EditedAgo.Earlier, null -> {
                    dates.format(at)?.let { stringResource(Res.string.editor_status_edited, it) }
                }
            }
        }
    val counts by remember(content, state.draft.content) {
        derivedStateOf {
            if (content != null) {
                TextCounts.of(content.text, content.selection.start, content.selection.end)
            } else {
                TextCounts.of(state.draft.content, 0, 0)
            }
        }
    }
    val words =
        counts.selectedWords?.let {
            pluralStringResource(Res.plurals.editor_status_words_selected, counts.words, it, counts.words)
        } ?: pluralStringResource(Res.plurals.editor_status_words, counts.words, counts.words)
    val characters =
        counts.selectedCharacters?.let {
            pluralStringResource(
                Res.plurals.editor_status_characters_selected,
                counts.characters,
                it,
                counts.characters,
            )
        } ?: pluralStringResource(Res.plurals.editor_status_characters, counts.characters, counts.characters)
    val shortcuts = LocalShortcuts.current
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp).padding(start = 16.dp, end = 8.dp),
            ) {
                // "+ Tag" first, at the bottom left: the tags themselves are under the title.
                LocalInlineTagField.current?.let { field ->
                    AddTagButton(
                        onClick = {
                            actions.onTagPickerOpened()
                            field.isOpen = true
                        },
                        modifier = Modifier.padding(end = 16.dp),
                    )
                }
                Text(edited.orEmpty(), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                Text("$words · $characters", style = MaterialTheme.typography.labelMedium)
                if (shortcuts != null) {
                    val label = stringResource(Res.string.editor_status_shortcuts_button)
                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                        TooltipIconButton(
                            label = label,
                            onClick = { shortcuts.dispatch(Shortcut.ShowShortcuts) },
                            modifier = Modifier.padding(start = 8.dp).size(28.dp),
                        ) {
                            Icon(
                                painterResource(Res.drawable.ic_keyboard),
                                contentDescription = label,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** How often the status line looks at the clock. */
private const val STATUS_TICK_MS = 30_000L

/**
 * The desktop's editor bar: only what is about the note. ← closes the note; Write / Preview / Split sit in the middle
 * of the bar as a connected button group, whatever the width of what is beside it; at the end the note's notebook,
 * the save state (a Save button while there are changes to save, "Saved" when there are none) and the overflow menu.
 * A bar too narrow for the notebook's name shortens it.
 */
@Composable
internal fun DesktopEditorTopBar(
    state: EditorUiState,
    actions: EditorActions,
    onNavigateUp: () -> Unit,
    onTrash: () -> Unit,
    onOpenTags: () -> Unit,
    onModeSelect: (EditorMode) -> Unit,
) {
    val editable = state.load == EditorLoad.Ready
    Column {
        Surface(color = MaterialTheme.colorScheme.background) {
            EditorBarLayout(Modifier.fillMaxWidth().height(BarHeight).padding(horizontal = 4.dp)) {
                val up = stringResource(Res.string.navigate_up)
                TooltipIconButton(label = up, onClick = onNavigateUp) {
                    Icon(painterResource(Res.drawable.ic_arrow_back), contentDescription = up)
                }
                // Plain-text notes have nothing to preview.
                Box { if (editable && LocalRenderMarkdown.current) ModeButtons(state.mode, onModeSelect) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (editable) {
                        NotebookChip(state, Modifier.weight(1f, fill = false).widthIn(max = ChipMaxWidth))
                        Spacer(Modifier.width(8.dp))
                        SaveState(state, actions.onSave)
                        Spacer(Modifier.width(8.dp))
                        EditorMoreMenu(state, actions, onTrash, onOpenTags)
                    }
                }
            }
        }
        // The line under the bar, between the note's controls and its text (frame 01).
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

private val BarHeight = 64.dp

/** The room kept between the group and what is beside it. */
private val BarGap = 16.dp

/** The widest the notebook chip grows; a longer path is cut with an ellipsis. */
private val ChipMaxWidth = 220.dp

/** How much the notebook chip may give up to keep the group in the middle of the bar. */
private val ChipMayGive = 72.dp

/** The least the end of the bar gets: the chip as its icon alone (38), Save and ⋮ (48 each), and the gaps between. */
private val EndFloor = 150.dp

/** The gap to the group in a bar too narrow for [BarGap]. */
private val MinBarGap = 4.dp

/**
 * The bar's three parts, in order: the back button, the Write / Preview / Split group, and what ends the bar. The
 * group is in the middle of the bar. When the end would crowd it (the chip may lose [ChipMayGive] before that
 * counts), the group moves left instead, and the end gets the room: the chip shortens, nothing is cut off. [BarGap]
 * stays between the group and its neighbours.
 */
@Composable
private fun EditorBarLayout(
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val gap = BarGap.roundToPx()
        val loose = Constraints(maxHeight = height)
        val back = measurables[0].measure(loose)
        val group = measurables[1].measure(loose)
        val naturalEnd = measurables[2].maxIntrinsicWidth(height)
        val floor = EndFloor.roundToPx()
        val centred = ((width - group.width) / 2).coerceAtLeast(back.width + gap)
        val roomWhenCentred = width - centred - group.width - gap
        val keepCentred = roomWhenCentred >= floor && naturalEnd - ChipMayGive.roundToPx() <= roomWhenCentred
        // Moved left, the gaps give a little before the chip is cut to less than its icon.
        val slideGap = ((width - back.width - group.width - floor) / 2).coerceIn(MinBarGap.roundToPx(), gap)
        val endMax = if (keepCentred) roomWhenCentred else width - back.width - group.width - 2 * slideGap
        val end = measurables[2].measure(Constraints(maxWidth = endMax.coerceAtLeast(floor), maxHeight = height))
        val groupX =
            if (keepCentred) {
                centred
            } else {
                (width - end.width - slideGap - group.width).coerceAtLeast(back.width + slideGap)
            }
        layout(width, height) {
            back.placeRelative(0, (height - back.height) / 2)
            group.placeRelative(groupX, (height - group.height) / 2)
            end.placeRelative(width - end.width, (height - end.height) / 2)
        }
    }
}

/** Write, Preview and Split as one connected group: one is always chosen, and screen readers hear them as choices. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ModeButtons(
    selected: EditorMode,
    onSelect: (EditorMode) -> Unit,
) {
    val groupLabel = stringResource(Res.string.editor_view)
    Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier =
            Modifier.semantics {
                isTraversalGroup = true
                contentDescription = groupLabel
            },
    ) {
        val modes = EditorMode.entries
        for ((index, mode) in modes.withIndex()) {
            ToggleButton(
                checked = mode == selected,
                onCheckedChange = { onSelect(mode) },
                shapes =
                    when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        modes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                modifier = Modifier.semantics { role = Role.RadioButton },
            ) {
                Text(stringResource(modeLabel(mode)))
            }
        }
    }
}

/**
 * A tick ("Saved") while the note on screen is the one stored; a Save icon button while it isn't (a new note,
 * or one with changes). The change is announced, so a screen reader hears that the save went through.
 */
@Composable
private fun SaveState(
    state: EditorUiState,
    onSave: () -> Unit,
) {
    Box(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        if (state.isNew || state.hasUnsavedChanges) {
            val save = stringResource(Res.string.editor_menu_save)
            TooltipIconButton(label = save, onClick = onSave, enabled = !state.isSaving) {
                Icon(painterResource(Res.drawable.ic_save), contentDescription = save)
            }
        } else {
            // The tick alone, in the 48dp an icon button takes: the notebook chip beside it stays where it is when the
            // note goes from saved to changed. "Saved" is what a screen reader hears.
            val saved = stringResource(Res.string.editor_saved)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(48.dp).semantics(mergeDescendants = true) { text = AnnotatedString(saved) },
            ) {
                Icon(
                    painterResource(Res.drawable.ic_check_circle),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/**
 * The desktop's pages: the fields, the formatted note, or both side by side. No pager: the bar picks. While the text
 * can be edited (Write and Split) the format bar sits above the pages; a plain-text note has none.
 */
@Composable
internal fun DesktopEditorPages(
    state: EditorUiState,
    actions: EditorActions,
    content: TextFieldState,
    onOpenTags: () -> Unit,
) {
    val contentFocus = remember { FocusRequester() }
    if (!LocalRenderMarkdown.current) {
        WithoutPersonalizedLearning {
            WritePage(
                state,
                actions,
                content,
                onOpenTags,
                markdown = false,
                desktop = true,
                contentFocus = contentFocus,
            )
        }
        return
    }
    val write: @Composable () -> Unit = {
        WithoutPersonalizedLearning {
            WritePage(state, actions, content, onOpenTags, desktop = true, contentFocus = contentFocus)
        }
    }
    Column(Modifier.fillMaxSize()) {
        if (state.mode != EditorMode.Preview) DesktopFormatBar(content, contentFocus)
        Box(Modifier.weight(1f)) {
            when (state.mode) {
                EditorMode.Write -> {
                    write()
                }

                EditorMode.Preview -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        NotePreview(state, content, Modifier.widthIn(max = WritingWidth))
                    }
                }

                EditorMode.Split -> {
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f)) { write() }
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Box(Modifier.weight(1f)) { NotePreview(state, content) }
                    }
                }
            }
        }
    }
}

/** One button of the format bar, and its item in the bar's ⋯ menu when the window is too narrow for it. */
private class BarItem(
    val label: String,
    val icon: DrawableResource,
    /** The key that does the same, shown in the tooltip and the menu ("Ctrl+B"). */
    val shortcut: String? = null,
    val enabled: Boolean = true,
    /** On or off for a toggle (bold, a list), lit while on; null for a plain button. */
    val checked: Boolean? = null,
    val onClick: () -> Unit,
)

/** A group of the bar: its buttons, or [content] of [width] drawn instead (the Text style menu); [items] in ⋯. */
private class BarGroup(
    val items: List<BarItem>,
    val width: Dp = BarButtonSize * items.size,
    val content: (@Composable () -> Unit)? = null,
)

private val BarButtonSize = 36.dp
private val StyleMenuWidth = 136.dp

/** A divider between groups: 1dp with 4dp either side (as [ToolbarDivider]). */
private val BarDividerWidth = 9.dp

/** The formatting that turns on and off, and lights up while on. */
internal val FormatToggles =
    setOf(
        FormatAction.Bold,
        FormatAction.Italic,
        FormatAction.Strikethrough,
        FormatAction.Code,
        FormatAction.BulletList,
        FormatAction.NumberedList,
        FormatAction.Checklist,
        FormatAction.Quote,
    )

/**
 * The desktop's formatting, docked under the editor's bar while the text can be edited: undo and redo | text style |
 * bold, italic, strikethrough | lists and their nesting | quote, code, link. Toggles are lit while the selection has
 * them. Each button has a tooltip with its name and key, works on the text's selection (kept while the title has the
 * focus) and hands the focus back to the text. When the window is too narrow, the groups that don't fit move, in
 * order, into a ⋯ menu at the end.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DesktopFormatBar(
    content: TextFieldState,
    contentFocus: FocusRequester,
) {
    val history = content.undoState
    val headingLevel by remember(content) {
        derivedStateOf { MarkdownFormatting.headingLevel(content.text, content.selection.start) }
    }
    val active by remember(content) {
        derivedStateOf {
            MarkdownFormatting.activeStyles(content.text, content.selection.start, content.selection.end)
        }
    }
    val canIndent by remember(content) {
        derivedStateOf { MarkdownFormatting.canIndent(content.text, content.selection.start, content.selection.end) }
    }
    val canOutdent by remember(content) {
        derivedStateOf { MarkdownFormatting.canOutdent(content.text, content.selection.start, content.selection.end) }
    }
    val editTable = LocalTableEdit.current
    val insertTable = LocalTableInsert.current
    val format: (FormatAction) -> Unit = { action ->
        content.formatOrEditTable(action, editTable, insertTable)
        contentFocus.requestFocus()
    }
    // The table the cursor is in, for the bar's table group.
    val tableCell by remember(content) {
        derivedStateOf { TableEditing.cellAt(content.text, content.selection.start) }
    }
    val setStyle: (Int) -> Unit = { level ->
        content.setHeading(level)
        contentFocus.requestFocus()
    }

    @Composable
    fun item(
        button: FormatButton,
        shortcut: String? = null,
        enabled: Boolean = true,
    ) = BarItem(
        label = stringResource(button.label),
        icon = button.icon,
        shortcut = shortcut,
        enabled = enabled,
        checked = if (button.action in FormatToggles) button.action in active else null,
    ) { format(button.action) }

    val styles =
        TextStyles.map { level ->
            BarItem(
                styleName(level),
                styleIcon(level),
                Shortcut.TextStyles[level].keys,
                checked = level == headingLevel,
            ) { setStyle(level) }
        }
    val groups =
        listOf(
            BarGroup(
                listOf(
                    BarItem(stringResource(Res.string.editor_undo), Res.drawable.ic_undo, "Ctrl+Z", history.canUndo) {
                        history.undo()
                        contentFocus.requestFocus()
                    },
                    BarItem(
                        stringResource(Res.string.editor_redo),
                        Res.drawable.ic_redo,
                        "Ctrl+Shift+Z",
                        history.canRedo,
                    ) {
                        history.redo()
                        contentFocus.requestFocus()
                    },
                ),
            ),
            BarGroup(styles, StyleMenuWidth) { TextStyleMenu(headingLevel, setStyle) },
            BarGroup(
                listOf(
                    item(FormatButton.Bold, Shortcut.Bold.keys),
                    item(FormatButton.Italic, Shortcut.Italic.keys),
                    item(FormatButton.Strikethrough, Shortcut.Strikethrough.keys),
                ),
            ),
            BarGroup(
                listOf(
                    item(FormatButton.BulletList, Shortcut.BulletList.keys),
                    item(FormatButton.NumberedList, Shortcut.NumberedList.keys),
                    item(FormatButton.Checklist, Shortcut.Checklist.keys),
                    item(FormatButton.Outdent, Shortcut.Outdent.keys, enabled = canOutdent),
                    item(FormatButton.Indent, Shortcut.Indent.keys, enabled = canIndent),
                ),
            ),
            BarGroup(
                listOf(
                    item(FormatButton.Quote),
                    item(FormatButton.Code, Shortcut.Code.keys),
                    item(FormatButton.Link, Shortcut.Link.keys),
                    item(FormatButton.Table),
                ),
            ),
        ).toMutableList().apply {
            // In a table, its group comes after the text style, so the later groups are the ones folded into ⋯.
            tableCell?.let { cell -> add(2, tableGroup(content, cell, contentFocus, editTable)) }
        }
    val barLabel = stringResource(Res.string.editor_format_bar)
    // Compact buttons for a mouse: the 48dp touch minimum is the phone's.
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Column {
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .semantics {
                        isTraversalGroup = true
                        contentDescription = barLabel
                    },
            ) {
                val shown = groupsThatFit(groups.map { it.width }, maxWidth)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    for ((index, group) in groups.take(shown).withIndex()) {
                        if (index > 0) ToolbarDivider()
                        val custom = group.content
                        if (custom != null) custom() else for (item in group.items) BarButton(item)
                    }
                    if (shown < groups.size) {
                        if (shown > 0) ToolbarDivider()
                        OverflowButton(groups.drop(shown).map { it.items })
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/**
 * The bar's group while the cursor is in a table: a row below, a column to the right, delete either, the column's
 * alignment (lit as it is), and Edit table for the grid.
 */
@Composable
private fun tableGroup(
    content: TextFieldState,
    cell: TableCell,
    contentFocus: FocusRequester,
    editTable: ((Int) -> Boolean)?,
): BarGroup {
    @Composable
    fun item(
        button: TableActionButton,
        checked: Boolean? = null,
    ) = BarItem(
        label = stringResource(button.label),
        icon = button.icon,
        enabled = TableActionButtons.enabled(button, cell),
        checked = checked,
    ) {
        content.tableAction(button.action)
        contentFocus.requestFocus()
    }
    val items =
        listOf(
            item(TableActionButtons.rowBelow),
            item(TableActionButtons.columnRight),
            item(TableActionButtons.deleteRow),
            item(TableActionButtons.deleteColumn),
        ) + TableActionButtons.alignments.map { item(it, checked = TableActionButtons.chosen(it, cell)) } +
            listOfNotNull(
                editTable?.let { edit ->
                    BarItem(stringResource(Res.string.table_edit), Res.drawable.ic_edit) {
                        edit(content.selection.start)
                    }
                },
            )
    return BarGroup(items)
}

/** How many groups, from the start, fit in [width] with dividers between them, leaving room for ⋯ when not all do. */
private fun groupsThatFit(
    widths: List<Dp>,
    width: Dp,
): Int {
    fun widthOf(count: Int): Dp =
        widths.take(count).fold(0.dp) { sum, it -> sum + it } + BarDividerWidth * (count - 1).coerceAtLeast(0)
    if (widthOf(widths.size) <= width) return widths.size
    val room = width - BarButtonSize - BarDividerWidth
    return (widths.size - 1 downTo 0).first { widthOf(it) <= room }
}

/** The Text style menu's choices: normal text, then headings 1 to 3 (deeper ones are typed by hand). */
private val TextStyles = 0..3

/** The text styles' keys, together. */
private const val TEXT_STYLE_KEYS = "Ctrl+Alt+0–3"

@Composable
private fun styleName(level: Int): String =
    if (level == 0) {
        stringResource(Res.string.editor_style_normal)
    } else {
        stringResource(Res.string.editor_style_heading, level)
    }

private fun styleIcon(level: Int) = if (level == 0) Res.drawable.ic_format_paragraph else headingIcons[level]

/**
 * The line's text style as a dropdown: "Normal text" or "Heading 2" (up to 6, as typed), and a menu of normal text and
 * headings 1 to 3, each in its own size, the current one ticked.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TextStyleMenu(
    level: Int,
    onPick: (Int) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val label = stringResource(Res.string.editor_text_style)
    val current = styleName(level)
    Box {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
            tooltip = { PlainTooltip { Text("$label ($TEXT_STYLE_KEYS)") } },
            state = rememberTooltipState(),
        ) {
            Surface(
                onClick = { open = true },
                shape = MaterialTheme.shapes.small,
                color = Color.Transparent,
                modifier =
                    Modifier.size(StyleMenuWidth, BarButtonSize).semantics(mergeDescendants = true) {
                        contentDescription = label
                        stateDescription = current
                        role = Role.DropdownList
                    },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 10.dp, end = 4.dp),
                ) {
                    Text(
                        current,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).clearAndSetSemantics {},
                    )
                    Icon(painterResource(Res.drawable.ic_arrow_drop_down), contentDescription = null)
                }
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (choice in TextStyles) {
                DropdownMenuItem(
                    text = { Text(styleName(choice), style = styleTypography(choice)) },
                    leadingIcon = menuItemTick(choice == level),
                    trailingIcon = menuItemKeys(Shortcut.TextStyles[choice].keys),
                    onClick = {
                        open = false
                        onPick(choice)
                    },
                    modifier = Modifier.semantics { selected = choice == level },
                )
            }
        }
    }
}

/** Each style's name in the menu, set in about the size the preview gives it. */
@Composable
private fun styleTypography(level: Int): TextStyle =
    when (level) {
        1 -> MaterialTheme.typography.titleLarge
        2 -> MaterialTheme.typography.titleMedium
        3 -> MaterialTheme.typography.titleSmall
        else -> MaterialTheme.typography.bodyLarge
    }

/** The colours of a lit toggle, on the desktop's bar and the phone's toolbar. */
@Composable
internal fun formatToggleColors() =
    IconButtonDefaults.iconToggleButtonColors(
        checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BarButton(item: BarItem) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { PlainTooltip { Text(item.shortcut?.let { "${item.label} ($it)" } ?: item.label) } },
        state = rememberTooltipState(),
    ) {
        val icon: @Composable () -> Unit = {
            Icon(painterResource(item.icon), contentDescription = item.label, modifier = Modifier.size(20.dp))
        }
        val checked = item.checked
        if (checked != null) {
            IconToggleButton(
                checked = checked,
                onCheckedChange = { item.onClick() },
                enabled = item.enabled,
                colors = formatToggleColors(),
                modifier = Modifier.size(BarButtonSize),
                content = icon,
            )
        } else {
            IconButton(
                onClick = item.onClick,
                enabled = item.enabled,
                modifier = Modifier.size(BarButtonSize),
                content = icon,
            )
        }
    }
}

/** ⋯ at the bar's end: the groups that didn't fit, as menu items with their keys, a line between groups. */
@Composable
private fun OverflowButton(groups: List<List<BarItem>>) {
    var open by remember { mutableStateOf(false) }
    Box {
        BarButton(BarItem(stringResource(Res.string.editor_format_more), Res.drawable.ic_more_horiz) { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for ((index, group) in groups.withIndex()) {
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                for (item in group) {
                    val on = item.checked == true
                    DropdownMenuItem(
                        text = {
                            Text(
                                item.label,
                                color = if (on) MaterialTheme.colorScheme.primary else Color.Unspecified,
                            )
                        },
                        leadingIcon = menuItemIcon(item.icon),
                        trailingIcon = menuItemKeys(item.shortcut),
                        enabled = item.enabled,
                        onClick = {
                            open = false
                            item.onClick()
                        },
                        modifier = Modifier.semantics { if (item.checked != null) selected = on },
                    )
                }
            }
        }
    }
}

/**
 * The formatting in the right-click menu of the note's text (the desktop's), after Cut, Copy, Paste and Select all:
 * bold, italic, strikethrough, code, link | Text style ›, List ›, quote. Each shows its keys, and what is on where
 * the cursor is: the name in the accent colour, or a tick on the text style.
 */
@Composable
internal fun formattingMenuItems(content: TextFieldState): List<List<TextMenuItem>> {
    val editTable = LocalTableEdit.current
    val insertTable = LocalTableInsert.current
    val tableCell = TableEditing.cellAt(content.text, content.selection.start)
    val start = content.selection.start
    val end = content.selection.end
    val active = MarkdownFormatting.activeStyles(content.text, start, end)
    val level = MarkdownFormatting.headingLevel(content.text, start)

    @Composable
    fun item(
        button: FormatButton,
        shortcut: Shortcut,
        enabled: Boolean = true,
    ) = TextMenuItem(
        label = stringResource(button.label),
        icon = button.icon,
        keys = shortcut.keys,
        enabled = enabled,
        checked = button.action in active,
    ) { content.format(button.action) }

    val styles =
        TextStyles.map { choice ->
            TextMenuItem(
                styleName(choice),
                keys = Shortcut.TextStyles[choice].keys,
                checked = choice == level,
            ) { content.setHeading(choice) }
        }
    return listOf(
        listOf(
            item(FormatButton.Bold, Shortcut.Bold),
            item(FormatButton.Italic, Shortcut.Italic),
            item(FormatButton.Strikethrough, Shortcut.Strikethrough),
            item(FormatButton.Code, Shortcut.Code),
            item(FormatButton.Link, Shortcut.Link),
        ),
        listOf(
            TextMenuItem(
                stringResource(Res.string.editor_text_style),
                Res.drawable.ic_format_heading,
                submenu = listOf(styles),
                ticks = true,
            ),
            TextMenuItem(
                stringResource(Res.string.editor_menu_list),
                FormatButton.BulletList.icon,
                submenu =
                    listOf(
                        listOf(
                            item(FormatButton.BulletList, Shortcut.BulletList),
                            item(FormatButton.NumberedList, Shortcut.NumberedList),
                            item(FormatButton.Checklist, Shortcut.Checklist),
                        ),
                        listOf(
                            item(
                                FormatButton.Outdent,
                                Shortcut.Outdent,
                                MarkdownFormatting.canOutdent(content.text, start, end),
                            ),
                            item(
                                FormatButton.Indent,
                                Shortcut.Indent,
                                MarkdownFormatting.canIndent(content.text, start, end),
                            ),
                        ),
                    ),
            ),
            TextMenuItem(
                stringResource(FormatButton.Quote.label),
                FormatButton.Quote.icon,
                checked = FormatAction.Quote in active,
            ) { content.format(FormatAction.Quote) },
            tableCell?.let { cell -> tableMenu(content, cell, editTable) }
                ?: TextMenuItem(stringResource(FormatButton.Table.label), FormatButton.Table.icon) {
                    content.formatOrEditTable(FormatAction.Table, editTable, insertTable)
                },
        ),
    )
}

/**
 * "Table ›" in the text's menu while the cursor is in a table: rows and columns inserted or deleted, the column's
 * alignment (the current one in the accent colour), and Edit table for the grid.
 */
@Composable
private fun tableMenu(
    content: TextFieldState,
    cell: TableCell,
    editTable: ((Int) -> Boolean)?,
): TextMenuItem {
    val copyTable = LocalTableCopy.current

    @Composable
    fun item(button: TableActionButton) =
        TextMenuItem(
            stringResource(button.label),
            button.icon,
            enabled = TableActionButtons.enabled(button, cell),
            checked = TableActionButtons.chosen(button, cell),
        ) { content.tableAction(button.action) }
    val groups =
        listOf(
            listOf(
                item(TableActionButtons.rowAbove),
                item(TableActionButtons.rowBelow),
                item(TableActionButtons.columnLeft),
                item(TableActionButtons.columnRight),
            ),
            listOf(item(TableActionButtons.deleteRow), item(TableActionButtons.deleteColumn)),
            TableActionButtons.alignments.map { item(it) },
        ) +
            listOfNotNull(
                listOfNotNull(
                    editTable?.let { edit ->
                        TextMenuItem(stringResource(Res.string.table_edit), Res.drawable.ic_edit) {
                            edit(content.selection.start)
                        }
                    },
                    copyTable?.let { copy ->
                        TextMenuItem(stringResource(Res.string.table_copy_csv), Res.drawable.ic_copy) {
                            copy(content.selection.start)
                        }
                    },
                ).takeIf { it.isNotEmpty() },
            )
    return TextMenuItem(stringResource(FormatButton.Table.label), FormatButton.Table.icon, submenu = groups)
}

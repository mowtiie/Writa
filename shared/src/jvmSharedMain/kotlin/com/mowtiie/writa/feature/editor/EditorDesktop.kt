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
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.WithoutPersonalizedLearning
import com.mowtiie.writa.core.ui.markdown.FormatAction
import com.mowtiie.writa.core.ui.markdown.LocalRenderMarkdown
import com.mowtiie.writa.core.ui.markdown.MarkdownFormatting
import com.mowtiie.writa.core.ui.markdown.format
import com.mowtiie.writa.core.ui.menuItemEnd
import com.mowtiie.writa.feature.notes.list.NoteDates
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.editor_add_tag
import com.mowtiie.writa.shared.generated.resources.editor_format_bar
import com.mowtiie.writa.shared.generated.resources.editor_format_more
import com.mowtiie.writa.shared.generated.resources.editor_heading_level
import com.mowtiie.writa.shared.generated.resources.editor_heading_none
import com.mowtiie.writa.shared.generated.resources.editor_menu_save
import com.mowtiie.writa.shared.generated.resources.editor_menu_tags
import com.mowtiie.writa.shared.generated.resources.editor_redo
import com.mowtiie.writa.shared.generated.resources.editor_saved
import com.mowtiie.writa.shared.generated.resources.editor_status_edited
import com.mowtiie.writa.shared.generated.resources.editor_status_markdown
import com.mowtiie.writa.shared.generated.resources.editor_status_plain
import com.mowtiie.writa.shared.generated.resources.editor_status_shortcuts
import com.mowtiie.writa.shared.generated.resources.editor_status_words
import com.mowtiie.writa.shared.generated.resources.editor_undo
import com.mowtiie.writa.shared.generated.resources.editor_view
import com.mowtiie.writa.shared.generated.resources.ic_arrow_back
import com.mowtiie.writa.shared.generated.resources.ic_check_circle
import com.mowtiie.writa.shared.generated.resources.ic_format_heading
import com.mowtiie.writa.shared.generated.resources.ic_more_horiz
import com.mowtiie.writa.shared.generated.resources.ic_plus
import com.mowtiie.writa.shared.generated.resources.ic_redo
import com.mowtiie.writa.shared.generated.resources.ic_undo
import com.mowtiie.writa.shared.generated.resources.navigate_up
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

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
 * The line under the desktop's editor: when the note was last edited, how many words it has, whether it is shown as
 * Markdown, and where the shortcuts are (frames 01, 05b, 06).
 */
@Composable
internal fun EditorStatusLine(state: EditorUiState) {
    val dates = remember { NoteDates() }
    val words = remember(state.draft.content) { WordPattern.findAll(state.draft.content).count() }
    val parts =
        listOfNotNull(
            state.updatedAt?.takeUnless { state.isNew }?.let(dates::format)?.let {
                stringResource(Res.string.editor_status_edited, it)
            },
            pluralStringResource(Res.plurals.editor_status_words, words, words),
            stringResource(
                if (LocalRenderMarkdown.current) Res.string.editor_status_markdown else Res.string.editor_status_plain,
            ),
            stringResource(Res.string.editor_status_shortcuts),
        )
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp),
        ) {
            for (part in parts) Text(part, style = MaterialTheme.typography.labelMedium)
        }
    }
}

private val WordPattern = Regex("\\S+")

/**
 * The desktop's editor bar (Option C): only what is about the note. Write / Preview / Split as a connected button
 * group, then the save state ("Saved", or a filled Save button while there are changes to save), then the overflow
 * menu. ← still closes the note.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
        TopAppBar(
            title = {
                // Plain-text notes have nothing to preview.
                if (editable && LocalRenderMarkdown.current) ModeButtons(state.mode, onModeSelect)
            },
            navigationIcon = {
                val up = stringResource(Res.string.navigate_up)
                TooltipIconButton(label = up, onClick = onNavigateUp) {
                    Icon(painterResource(Res.drawable.ic_arrow_back), contentDescription = up)
                }
            },
            actions = {
                if (!editable) return@TopAppBar
                SaveState(state, actions.onSave)
                Spacer(Modifier.width(8.dp))
                EditorMoreMenu(state, actions, onTrash, onOpenTags)
            },
            colors =
                TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
        )
        // The line under the bar, between the note's controls and its text (frame 01).
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
 * "Saved" with a tick while the note on screen is the one stored; a filled Save button while it isn't (a new note,
 * or one with changes). The change is announced, so a screen reader hears that the save went through.
 */
@Composable
private fun SaveState(
    state: EditorUiState,
    onSave: () -> Unit,
) {
    Box(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        if (state.isNew || state.hasUnsavedChanges) {
            Button(onClick = onSave, enabled = !state.isSaving) {
                Text(stringResource(Res.string.editor_menu_save))
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
                Icon(
                    painterResource(Res.drawable.ic_check_circle),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(Res.string.editor_saved),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    /** Shown in the accent colour (a heading line). */
    val active: Boolean = false,
    /** What the button's state is, for screen readers (the heading's level). */
    val state: String? = null,
    val onClick: () -> Unit,
)

private val BarButtonSize = 36.dp

/** A divider between groups: 1dp with 4dp either side (as [ToolbarDivider]). */
private val BarDividerWidth = 9.dp

/**
 * The desktop's formatting, docked under the editor's bar while the text can be edited: undo and redo | heading |
 * bold, italic, strikethrough | lists and their nesting | quote, code, link. Each button has a tooltip with its name and
 * key, works on the text's selection (kept while the title has the focus) and hands the focus back to the text. When
 * the window is too narrow, the groups that don't fit move, in order, into a ⋯ menu at the end.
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
    val canIndent by remember(content) {
        derivedStateOf { MarkdownFormatting.canIndent(content.text, content.selection.start, content.selection.end) }
    }
    val canOutdent by remember(content) {
        derivedStateOf { MarkdownFormatting.canOutdent(content.text, content.selection.start, content.selection.end) }
    }
    val format: (FormatAction) -> Unit = { action ->
        content.format(action)
        contentFocus.requestFocus()
    }

    @Composable
    fun item(
        button: FormatButton,
        shortcut: String? = null,
        enabled: Boolean = true,
    ) = BarItem(stringResource(button.label), button.icon, shortcut, enabled) { format(button.action) }

    val headingState =
        if (headingLevel == 0) {
            stringResource(Res.string.editor_heading_none)
        } else {
            stringResource(Res.string.editor_heading_level, headingLevel)
        }
    val groups =
        listOf(
            listOf(
                BarItem(stringResource(Res.string.editor_undo), Res.drawable.ic_undo, "Ctrl+Z", history.canUndo) {
                    history.undo()
                    contentFocus.requestFocus()
                },
                BarItem(stringResource(Res.string.editor_redo), Res.drawable.ic_redo, "Ctrl+Shift+Z", history.canRedo) {
                    history.redo()
                    contentFocus.requestFocus()
                },
            ),
            listOf(
                BarItem(
                    label = stringResource(FormatButton.Heading.label),
                    icon = headingIcons.getOrElse(headingLevel) { Res.drawable.ic_format_heading },
                    active = headingLevel != 0,
                    state = headingState,
                ) { format(FormatAction.Heading) },
            ),
            listOf(
                item(FormatButton.Bold, "Ctrl+B"),
                item(FormatButton.Italic, "Ctrl+I"),
                item(FormatButton.Strikethrough),
            ),
            listOf(
                item(FormatButton.BulletList),
                item(FormatButton.NumberedList),
                item(FormatButton.Checklist),
                item(FormatButton.Outdent, enabled = canOutdent),
                item(FormatButton.Indent, enabled = canIndent),
            ),
            listOf(
                item(FormatButton.Quote),
                item(FormatButton.Code),
                item(FormatButton.Link, "Ctrl+K"),
            ),
        )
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
                val shown = groupsThatFit(groups.map { it.size }, maxWidth)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    for ((index, group) in groups.take(shown).withIndex()) {
                        if (index > 0) ToolbarDivider()
                        for (item in group) BarButton(item)
                    }
                    if (shown < groups.size) {
                        if (shown > 0) ToolbarDivider()
                        OverflowButton(groups.drop(shown))
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** How many groups, from the start, fit in [width] with dividers between them, leaving room for ⋯ when not all do. */
internal fun groupsThatFit(
    sizes: List<Int>,
    width: Dp,
): Int {
    fun widthOf(count: Int): Dp =
        if (count == 0) 0.dp else BarButtonSize * sizes.take(count).sum() + BarDividerWidth * (count - 1)
    if (widthOf(sizes.size) <= width) return sizes.size
    val room = width - BarButtonSize - BarDividerWidth
    return (sizes.size - 1 downTo 0).first { widthOf(it) <= room }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BarButton(item: BarItem) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { PlainTooltip { Text(item.shortcut?.let { "${item.label} ($it)" } ?: item.label) } },
        state = rememberTooltipState(),
    ) {
        IconButton(
            onClick = item.onClick,
            enabled = item.enabled,
            modifier =
                Modifier.size(BarButtonSize).semantics {
                    item.state?.let { stateDescription = it }
                },
        ) {
            Icon(
                painterResource(item.icon),
                contentDescription = item.label,
                tint = if (item.active) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                modifier = Modifier.size(20.dp),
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
                    DropdownMenuItem(
                        text = { Text(item.label) },
                        trailingIcon = menuItemEnd(item.icon, item.shortcut),
                        enabled = item.enabled,
                        onClick = {
                            open = false
                            item.onClick()
                        },
                    )
                }
            }
        }
    }
}

package com.mowtiie.writa.feature.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.WithoutPersonalizedLearning
import com.mowtiie.writa.core.ui.markdown.FormatAction
import com.mowtiie.writa.core.ui.markdown.LocalRenderMarkdown
import com.mowtiie.writa.feature.notes.list.NoteDates
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.editor_add_tag
import com.mowtiie.writa.shared.generated.resources.editor_menu_save
import com.mowtiie.writa.shared.generated.resources.editor_menu_tags
import com.mowtiie.writa.shared.generated.resources.editor_saved
import com.mowtiie.writa.shared.generated.resources.editor_status_edited
import com.mowtiie.writa.shared.generated.resources.editor_status_markdown
import com.mowtiie.writa.shared.generated.resources.editor_status_plain
import com.mowtiie.writa.shared.generated.resources.editor_status_shortcuts
import com.mowtiie.writa.shared.generated.resources.editor_status_words
import com.mowtiie.writa.shared.generated.resources.editor_view
import com.mowtiie.writa.shared.generated.resources.ic_arrow_back
import com.mowtiie.writa.shared.generated.resources.ic_check_circle
import com.mowtiie.writa.shared.generated.resources.ic_plus
import com.mowtiie.writa.shared.generated.resources.navigate_up
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Space kept under the text so its last lines can scroll above the floating toolbar. */
internal val FloatingToolbarRoom = 88.dp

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

/** The desktop's pages: the fields, the formatted note, or both side by side. No pager: the bar picks. */
@Composable
internal fun DesktopEditorPages(
    state: EditorUiState,
    actions: EditorActions,
    content: TextFieldState,
    onOpenTags: () -> Unit,
) {
    if (!LocalRenderMarkdown.current) {
        WithoutPersonalizedLearning {
            WritePage(state, actions, content, onOpenTags, markdown = false, floatingToolbar = true)
        }
        return
    }
    val write: @Composable () -> Unit = {
        WithoutPersonalizedLearning { WritePage(state, actions, content, onOpenTags, floatingToolbar = true) }
    }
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

/** The groups of the floating toolbar, as decided for the desktop: heading | bold, italic | list, checklist | link, code. */
private val FloatingGroups =
    listOf(
        listOf(FormatButton.Heading),
        listOf(FormatButton.Bold, FormatButton.Italic),
        listOf(FormatButton.BulletList, FormatButton.Checklist),
        listOf(FormatButton.Link, FormatButton.Code),
    )

/**
 * Formatting floating over the text, centred near the bottom of the editor while the text is being edited. Each
 * button works on the content's selection.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun FloatingFormatToolbar(
    headingLevel: Int,
    onAction: (FormatAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    HorizontalFloatingToolbar(
        expanded = true,
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(),
        modifier = modifier.semantics { isTraversalGroup = true },
    ) {
        for ((index, group) in FloatingGroups.withIndex()) {
            if (index > 0) ToolbarDivider()
            for (button in group) {
                if (button == FormatButton.Heading) {
                    HeadingButton(headingLevel, onClick = { onAction(button.action) })
                } else {
                    IconButton(onClick = { onAction(button.action) }) {
                        Icon(painterResource(button.icon), contentDescription = stringResource(button.label))
                    }
                }
            }
        }
    }
}

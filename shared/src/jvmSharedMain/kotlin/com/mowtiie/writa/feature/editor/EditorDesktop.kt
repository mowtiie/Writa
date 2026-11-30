package com.mowtiie.writa.feature.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.WithoutPersonalizedLearning
import com.mowtiie.writa.core.ui.markdown.FormatAction
import com.mowtiie.writa.core.ui.markdown.LocalRenderMarkdown
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.editor_menu_save
import com.mowtiie.writa.shared.generated.resources.editor_saved
import com.mowtiie.writa.shared.generated.resources.editor_view
import com.mowtiie.writa.shared.generated.resources.ic_arrow_back
import com.mowtiie.writa.shared.generated.resources.ic_check_circle
import com.mowtiie.writa.shared.generated.resources.navigate_up
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Space kept under the text so its last lines can scroll above the floating toolbar. */
internal val FloatingToolbarRoom = 88.dp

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
            NotePreview(state, content)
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

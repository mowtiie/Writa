package com.mowtiie.writa.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.core.ui.RightClickItem
import com.mowtiie.writa.core.ui.RightClickMenu
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.feature.notebooks.DeleteMode
import com.mowtiie.writa.feature.notebooks.DeleteNotebookDialog
import com.mowtiie.writa.feature.notebooks.MergeNotebooksDialog
import com.mowtiie.writa.feature.notebooks.NewNotebook
import com.mowtiie.writa.feature.notebooks.Notebook
import com.mowtiie.writa.feature.notebooks.NotebookEdit
import com.mowtiie.writa.feature.notebooks.NotebookFinder
import com.mowtiie.writa.feature.notebooks.NotebookFinderList
import com.mowtiie.writa.feature.notebooks.NotebookMatch
import com.mowtiie.writa.feature.notebooks.NotebookNode
import com.mowtiie.writa.feature.notebooks.NotebookPickerDialog
import com.mowtiie.writa.feature.notebooks.NotebookRepository
import com.mowtiie.writa.feature.notebooks.NotebookTree
import com.mowtiie.writa.feature.notebooks.RenameNotebookDialog
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_chevron_right
import com.mowtiie.writa.shared.generated.resources.ic_delete
import com.mowtiie.writa.shared.generated.resources.ic_edit
import com.mowtiie.writa.shared.generated.resources.ic_folder
import com.mowtiie.writa.shared.generated.resources.ic_folder_filled
import com.mowtiie.writa.shared.generated.resources.ic_more_vert
import com.mowtiie.writa.shared.generated.resources.ic_pin
import com.mowtiie.writa.shared.generated.resources.ic_pin_outline
import com.mowtiie.writa.shared.generated.resources.ic_plus
import com.mowtiie.writa.shared.generated.resources.notebook_actions
import com.mowtiie.writa.shared.generated.resources.notebook_collapse
import com.mowtiie.writa.shared.generated.resources.notebook_create
import com.mowtiie.writa.shared.generated.resources.notebook_create_failed
import com.mowtiie.writa.shared.generated.resources.notebook_delete
import com.mowtiie.writa.shared.generated.resources.notebook_empty_hint
import com.mowtiie.writa.shared.generated.resources.notebook_exists
import com.mowtiie.writa.shared.generated.resources.notebook_expand
import com.mowtiie.writa.shared.generated.resources.notebook_go_to_title
import com.mowtiie.writa.shared.generated.resources.notebook_move_notebook
import com.mowtiie.writa.shared.generated.resources.notebook_move_notebook_title
import com.mowtiie.writa.shared.generated.resources.notebook_name_label
import com.mowtiie.writa.shared.generated.resources.notebook_new
import com.mowtiie.writa.shared.generated.resources.notebook_new_in
import com.mowtiie.writa.shared.generated.resources.notebook_new_sub
import com.mowtiie.writa.shared.generated.resources.notebook_notes
import com.mowtiie.writa.shared.generated.resources.notebook_path_separator
import com.mowtiie.writa.shared.generated.resources.notebook_pin
import com.mowtiie.writa.shared.generated.resources.notebook_pinned
import com.mowtiie.writa.shared.generated.resources.notebook_recent_heading
import com.mowtiie.writa.shared.generated.resources.notebook_rename
import com.mowtiie.writa.shared.generated.resources.notebook_row_description
import com.mowtiie.writa.shared.generated.resources.notebook_state_closed
import com.mowtiie.writa.shared.generated.resources.notebook_state_open
import com.mowtiie.writa.shared.generated.resources.notebook_top_level
import com.mowtiie.writa.shared.generated.resources.notebook_unpin
import com.mowtiie.writa.shared.generated.resources.notebooks_title
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import java.io.IOException
import java.security.GeneralSecurityException

/** What can be done with a notebook from its row in the navigation or from its own view's menu. */
enum class NotebookAction { NewInside, TogglePin, Rename, Move, Delete }

/** The notebooks in the navigation: the visible rows of the tree and what can be done with them. */
class NotebookNavState(
    val rows: List<NotebookNode> = emptyList(),
    val onToggle: (id: String, open: Boolean) -> Unit = { _, _ -> },
    /** Makes a notebook; the result says whether it was made, or the name is taken. */
    val onCreate: suspend (name: String, parentId: String?) -> NewNotebook = { _, _ -> NewNotebook.Invalid },
    /** Every notebook, and the notes directly in each, for the dialogs that rename, move and delete. */
    val all: List<Notebook> = emptyList(),
    val counts: Map<String, Int> = emptyMap(),
    val onRename: suspend (
        id: String,
        name: String,
        merge: Boolean,
    ) -> NotebookEdit = { _, _, _ -> NotebookEdit.Invalid },
    val onMove: suspend (
        id: String,
        parentId: String?,
        merge: Boolean,
    ) -> NotebookEdit = { _, _, _ -> NotebookEdit.Invalid },
    val onDelete: suspend (id: String, mode: DeleteMode) -> Unit = { _, _ -> },
    /** Files notes (by id) in a notebook: notes dropped on its row. */
    val onMoveNotes: suspend (ids: Collection<Long>, notebookId: String?) -> Unit = { _, _ -> },
    /** The ids of the pinned notebooks, in the order they were pinned, and the recent ones, latest first. */
    val pinned: List<String> = emptyList(),
    val recent: List<String> = emptyList(),
    val onPin: (id: String, pinned: Boolean) -> Unit = { _, _ -> },
    /** A notebook was opened from "Go to notebook": it counts as recent. */
    val onVisit: (id: String) -> Unit = {},
)

/** What the drawer and the rail show of the notebooks. */
internal class NotebookNav(
    val rows: List<NotebookNode> = emptyList(),
    /** The notebook whose view is showing, marked instead of its place. */
    val selectedId: String? = null,
    val onSelect: (String) -> Unit = {},
    val onToggle: (id: String, open: Boolean) -> Unit = { _, _ -> },
    /** Asks for a new top-level notebook (the + beside the heading). */
    val onNew: () -> Unit = {},
    /** Something to do with the notebook of a row: its menu (right-click, or a long press on the phone). */
    val onAction: (id: String, action: NotebookAction) -> Unit = { _, _ -> },
    /** The ids of the pinned notebooks, in the order they were pinned: their menus say Unpin. */
    val pinned: List<String> = emptyList(),
    /** The ids of the notebooks used last, the latest first. */
    val recent: List<String> = emptyList(),
    /** Every notebook, for the pinned and recent rows' paths. */
    val all: List<Notebook> = emptyList(),
)

class NotebookNavViewModel(
    private val notebooks: NotebookRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {
    /** The tree's rows with every notebook and the counts they come from, as one state so they never disagree. */
    val tree: StateFlow<NotebookTreeState> =
        combine(
            notebooks.observeNotebooks(),
            notebooks.observeNoteCounts(),
            settingsStore.settings,
        ) { all, counts, settings ->
            NotebookTreeState(
                NotebookTree.flatten(all, settings.openNotebooks, counts),
                all,
                counts,
                settings.pinnedNotebooks,
                settings.recentNotebooks,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), NotebookTreeState())

    suspend fun rename(
        id: String,
        name: String,
        merge: Boolean,
    ): NotebookEdit = attempt { notebooks.rename(id, name, merge) }

    suspend fun move(
        id: String,
        parentId: String?,
        merge: Boolean,
    ): NotebookEdit = attempt { notebooks.move(id, parentId, merge) }

    suspend fun moveNotes(
        ids: Collection<Long>,
        notebookId: String?,
    ) {
        try {
            notebooks.moveNotes(ids, notebookId)
        } catch (_: IOException) {
            // Nothing was moved.
        } catch (_: GeneralSecurityException) {
            // Likewise.
        }
    }

    suspend fun delete(
        id: String,
        mode: DeleteMode,
    ) {
        try {
            notebooks.delete(id, mode)
        } catch (_: IOException) {
            // Nothing was lost: the notebook is still there.
        } catch (_: GeneralSecurityException) {
            // Likewise.
        }
    }

    private suspend fun attempt(change: suspend () -> NotebookEdit): NotebookEdit =
        try {
            change()
        } catch (_: IOException) {
            NotebookEdit.Invalid
        } catch (_: GeneralSecurityException) {
            NotebookEdit.Invalid
        }

    fun onVisit(id: String) {
        viewModelScope.launch { settingsStore.noteRecentNotebook(id) }
    }

    fun onPin(
        id: String,
        pinned: Boolean,
    ) {
        viewModelScope.launch { settingsStore.setNotebookPinned(id, pinned) }
    }

    fun onToggle(
        id: String,
        open: Boolean,
    ) {
        viewModelScope.launch { settingsStore.setNotebookOpen(id, open) }
    }

    suspend fun create(
        name: String,
        parentId: String?,
    ): NewNotebook =
        try {
            notebooks.create(name, parentId).also { made ->
                // A new notebook inside another opens it, so the new one is in sight.
                if (made is NewNotebook.Created && parentId != null) settingsStore.setNotebookOpen(parentId, true)
            }
        } catch (_: IOException) {
            NewNotebook.Invalid
        } catch (_: GeneralSecurityException) {
            NewNotebook.Invalid
        }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

/** The notebooks' state for the navigation, kept as long as the window. */
@Composable
fun rememberNotebookNavState(): NotebookNavState {
    val viewModel: NotebookNavViewModel =
        appViewModel { app ->
            NotebookNavViewModel(app.notebookRepository, app.settingsStore)
        }
    val tree by viewModel.tree.collectAsStateWithLifecycle()
    return remember(tree, viewModel) {
        NotebookNavState(
            rows = tree.rows,
            onToggle = viewModel::onToggle,
            onCreate = viewModel::create,
            all = tree.all,
            counts = tree.counts,
            onRename = viewModel::rename,
            onMove = viewModel::move,
            onDelete = viewModel::delete,
            onMoveNotes = viewModel::moveNotes,
            pinned = tree.pinned,
            recent = tree.recent,
            onPin = viewModel::onPin,
            onVisit = viewModel::onVisit,
        )
    }
}

/** The tree's rows, every notebook and the note counts at one moment. */
class NotebookTreeState(
    val rows: List<NotebookNode> = emptyList(),
    val all: List<Notebook> = emptyList(),
    val counts: Map<String, Int> = emptyMap(),
    val pinned: List<String> = emptyList(),
    val recent: List<String> = emptyList(),
)

// ---------------------------- rows ----------------------------

/** "Notebooks" and the + that makes a top-level one, over the tree. */
@Composable
internal fun NotebooksHeading(onNew: () -> Unit) {
    val new = stringResource(Res.string.notebook_new)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 28.dp, end = 16.dp),
    ) {
        Text(
            text = stringResource(Res.string.notebooks_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        TooltipIconButton(label = new, onClick = onNew) {
            Icon(painterResource(Res.drawable.ic_plus), contentDescription = new)
        }
    }
}

/** What the tree shows while there is no notebook: a row that makes the first, and what notebooks are for. */
@Composable
internal fun NotebooksEmpty(
    onNew: () -> Unit,
    /** Where the row's content starts: under the tree's chevrons in the sidebar, at the page margin on a screen. */
    inset: Dp = 40.dp,
) {
    val new = stringResource(Res.string.notebook_new)
    Column(Modifier.padding(horizontal = if (inset == 40.dp) 12.dp else 0.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(RowHeight)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onNew)
                    .padding(start = inset, end = 16.dp),
        ) {
            Icon(painterResource(Res.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(24.dp))
            Text(new, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 12.dp))
        }
        Text(
            text = stringResource(Res.string.notebook_empty_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = if (inset == 40.dp) 28.dp else inset, end = 16.dp, bottom = 8.dp),
        )
    }
}

/**
 * A notebook in the drawer: a chevron that opens and closes it (none without notebooks inside), its icon (filled
 * while its view shows), name and how many notes are directly in it, indented by its depth. Screen readers get
 * "Work, notebook, level 1, collapsed, 3 notes".
 */
@Composable
internal fun NotebookDrawerRow(
    node: NotebookNode,
    selected: Boolean,
    onSelect: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onAction: (NotebookAction) -> Unit = {},
    pinned: Boolean = false,
) {
    val description = notebookDescription(node)
    val labels = actionLabels(pinned)
    val drag = LocalNotebookDrag.current
    var menuOpen by remember { mutableStateOf(false) }
    // Held over a closed notebook in a drag, it opens, so a notebook deep inside can be dropped on without letting go.
    val held = drag?.item != null && node.hasChildren && !node.isOpen && drag.isOver(node.id)
    LaunchedEffect(held) {
        if (held) {
            delay(SPRING_DELAY_MS)
            onToggle(true)
        }
    }
    val items =
        remember(labels, onAction, pinned) {
            NotebookAction.entries.map { action ->
                RightClickItem(labels.getValue(action), actionIcon(action, pinned)) { onAction(action) }
            }
        }
    RightClickMenu(items) {
        Box(
            modifier =
                Modifier
                    .padding(horizontal = 12.dp)
                    // The desktop drags a notebook by its row, onto another or onto the strip at the tree's foot.
                    .draggableToNotebook(drag) { DragItem.NotebookItem(node.id, node.name) }
                    .onLongPress { menuOpen = true }
                    .semantics {
                        customActions =
                            NotebookAction.entries.map { action ->
                                CustomAccessibilityAction(labels.getValue(action)) {
                                    onAction(action)
                                    true
                                }
                            }
                    }.notebookDropTarget(drag, node.id),
        ) {
            NotebookRow(
                node = node,
                selected = selected,
                // A tap goes into a notebook: it shows its view and opens what is inside it. The chevron only toggles.
                onSelect = {
                    onSelect()
                    if (node.hasChildren && !node.isOpen) onToggle(true)
                },
                onToggle = onToggle,
                description = description,
                // A finger has no right-click: the selected row offers its menu.
                onMore = if (drag == null) ({ menuOpen = true }) else null,
            )
            // The phone's long press: the same actions, in a menu under the row.
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                for (action in NotebookAction.entries) {
                    DropdownMenuItem(
                        text = { Text(labels.getValue(action)) },
                        leadingIcon = { Icon(painterResource(actionIcon(action, pinned)), contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onAction(action)
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun actionLabels(pinned: Boolean): Map<NotebookAction, String> =
    mapOf(
        NotebookAction.NewInside to stringResource(Res.string.notebook_new_sub),
        NotebookAction.TogglePin to stringResource(if (pinned) Res.string.notebook_unpin else Res.string.notebook_pin),
        NotebookAction.Rename to stringResource(Res.string.notebook_rename),
        NotebookAction.Move to stringResource(Res.string.notebook_move_notebook),
        NotebookAction.Delete to stringResource(Res.string.notebook_delete),
    )

internal fun actionIcon(
    action: NotebookAction,
    pinned: Boolean,
): DrawableResource =
    when (action) {
        NotebookAction.NewInside -> Res.drawable.ic_plus

        // Filled only for what is on: a pinned notebook's menu offers to unpin it.
        NotebookAction.TogglePin -> if (pinned) Res.drawable.ic_pin else Res.drawable.ic_pin_outline

        NotebookAction.Rename -> Res.drawable.ic_edit

        NotebookAction.Move -> Res.drawable.ic_folder

        NotebookAction.Delete -> Res.drawable.ic_delete
    }

/** A long press (a finger; a mouse has the right-click menu), ahead of the row, so the press is not also a click. */
private fun Modifier.onLongPress(onLongPress: () -> Unit): Modifier =
    pointerInput(onLongPress) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (down.type == PointerType.Mouse) return@awaitEachGesture
            var timedOut = true
            withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                waitForUpOrCancellation(PointerEventPass.Initial)
                timedOut = false
            }
            if (timedOut) {
                onLongPress()
                // The rest of this press is the long press's: the row must not take it for a tap.
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        }
    }

/**
 * One row of the tree: the notebook's chevron (room for one without notebooks inside, so icons line up), its folder
 * (filled while its view shows), name, and how many notes it holds. The highlight spans the row; only the content is
 * indented, and a faint line at each level above shows how deep the row sits.
 */
@Composable
private fun NotebookRow(
    node: NotebookNode,
    selected: Boolean,
    onSelect: () -> Unit,
    onToggle: (Boolean) -> Unit,
    description: String,
    /** Opens the row's menu: shown on the selected row, where there is no right-click (a finger). */
    onMore: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val guide = colors.outlineVariant
    val contentColor = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant
    val density = LocalDensity.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(RowHeight)
                .clip(CircleShape)
                .background(if (selected) colors.secondaryContainer else Color.Transparent)
                .drawBehind {
                    val step = with(density) { IndentStep.toPx() }
                    for (level in 1..node.depth) {
                        val x = step * level + with(density) { GuideOffset.toPx() }
                        drawLine(guide, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                    }
                }.selectable(selected = selected, role = Role.Tab, onClick = onSelect)
                // The name is read from its text; this adds the rest: "notebook, level 1, collapsed, 3 notes".
                .semantics { stateDescription = description }
                .padding(end = 16.dp),
    ) {
        Spacer(Modifier.width(IndentStep * node.depth))
        Chevron(node, onToggle)
        Icon(
            painterResource(if (selected) Res.drawable.ic_folder_filled else Res.drawable.ic_folder),
            contentDescription = null,
            tint = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = node.name,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.onSecondaryContainer else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 12.dp),
        )
        if (selected && onMore != null) {
            val more = stringResource(Res.string.notebook_actions)
            IconButton(onClick = onMore, modifier = Modifier.size(40.dp)) {
                Icon(
                    painterResource(Res.drawable.ic_more_vert),
                    contentDescription = more,
                    tint = colors.onSecondaryContainer,
                )
            }
        } else if (node.shownCount > 0) {
            // A closed notebook counts what is inside it too, so no count hides notes; an open one, only its own.
            Text(
                text = node.shownCount.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

private val RowHeight = 44.dp

/** How long a drag held over a closed notebook waits before it opens. */
private const val SPRING_DELAY_MS = 700L
private val IndentStep = 16.dp

/** Where a level's line runs, from the start of that level's row: just left of its chevron's icon. */
private val GuideOffset = 12.dp

/** The chevron of a notebook with notebooks inside, or room the width of one so the icons line up. */
@Composable
private fun Chevron(
    node: NotebookNode,
    onToggle: (Boolean) -> Unit,
) {
    if (!node.hasChildren) {
        Spacer(Modifier.width(40.dp))
        return
    }
    val label =
        stringResource(if (node.isOpen) Res.string.notebook_collapse else Res.string.notebook_expand, node.name)
    IconButton(onClick = { onToggle(!node.isOpen) }, modifier = Modifier.size(40.dp)) {
        Icon(
            painterResource(Res.drawable.ic_chevron_right),
            contentDescription = label,
            modifier = Modifier.size(20.dp).rotate(if (node.isOpen) 90f else 0f),
        )
    }
}

@Composable
private fun notebookDescription(node: NotebookNode): String {
    val state = stringResource(if (node.isOpen) Res.string.notebook_state_open else Res.string.notebook_state_closed)
    val base = stringResource(Res.string.notebook_row_description, node.depth + 1)
    val notes = pluralStringResource(Res.plurals.notebook_notes, node.shownCount, node.shownCount)
    return if (node.hasChildren) "$base, $state, $notes" else "$base, $notes"
}

/**
 * The notebooks in the sidebar, as the rest of its column: the pinned ones and the recent ones when there are any,
 * then "Notebooks" and the tree. The places above it stay; this is what scrolls.
 */
@Composable
internal fun SidebarNotebooks(
    nav: NotebookNav,
    onSelect: (String) -> Unit,
) {
    val pinned = remember(nav.all, nav.pinned) { NotebookFinder.existing(nav.all, nav.pinned) }
    // Recent leaves out the pinned ones, already above, and keeps to the last few.
    val recent =
        remember(nav.all, nav.recent, pinned) {
            NotebookFinder
                .existing(nav.all, nav.recent)
                .filter { match ->
                    pinned.none { it.id == match.id }
                }.take(RECENT_SHOWN)
        }
    Column {
        if (pinned.isNotEmpty()) {
            SidebarHeading(stringResource(Res.string.notebook_pinned))
            for (match in pinned) NotebookLink(match, match.id == nav.selectedId, onSelect)
            Spacer(Modifier.height(8.dp))
        }
        if (recent.isNotEmpty()) {
            SidebarHeading(stringResource(Res.string.notebook_recent_heading))
            for (match in recent) NotebookLink(match, match.id == nav.selectedId, onSelect)
            Spacer(Modifier.height(8.dp))
        }
        NotebooksHeading(nav.onNew)
        if (nav.rows.isEmpty()) NotebooksEmpty(nav.onNew)
        for (node in nav.rows) {
            NotebookDrawerRow(
                node = node,
                selected = node.id == nav.selectedId,
                onSelect = { onSelect(node.id) },
                onToggle = { open -> nav.onToggle(node.id, open) },
                onAction = { action -> nav.onAction(node.id, action) },
                pinned = node.id in nav.pinned,
            )
        }
    }
}

private const val RECENT_SHOWN = 3

/** A small heading in the sidebar, with no button. */
@Composable
private fun SidebarHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 28.dp, end = 16.dp, top = 4.dp, bottom = 4.dp).semantics { heading() },
    )
}

/**
 * A pinned or recent notebook: a flat row with its folder and name (where it sits is in its description), one tap
 * from its view. Not a place to drop on: the tree row of the same notebook is.
 */
@Composable
private fun NotebookLink(
    match: NotebookMatch,
    selected: Boolean,
    onSelect: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val separator = stringResource(Res.string.notebook_path_separator)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .padding(horizontal = 12.dp)
                .fillMaxWidth()
                .height(RowHeight)
                .clip(CircleShape)
                .background(if (selected) colors.secondaryContainer else Color.Transparent)
                .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(match.id) })
                .semantics { stateDescription = match.pathText(separator) }
                // Under the tree's chevrons, so its folders and these line up.
                .padding(start = 40.dp, end = 16.dp),
    ) {
        Icon(
            painterResource(if (selected) Res.drawable.ic_folder_filled else Res.drawable.ic_folder),
            contentDescription = null,
            tint = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = match.name,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.onSecondaryContainer else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

/**
 * "Go to notebook" (Ctrl+P): a search over every notebook; picking one opens it. With nothing typed it lists the
 * recent ones first.
 */
@Composable
internal fun GoToNotebookDialog(
    nav: NotebookNavState,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.notebook_go_to_title)) },
        text = {
            DialogContent {
                NotebookFinderList(
                    notebooks = nav.all,
                    recent = nav.recent,
                    onPick = { match ->
                        onPick(match.id)
                        onDismiss()
                    },
                    onEscape = onDismiss,
                )
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
}

// ---------------------------- the dialog ----------------------------

/**
 * Names a new notebook, inside [parentName] when given. [onCreate] answers whether it was made; a name already in
 * that place says so, and the dialog stays open.
 */
@Composable
fun NewNotebookDialog(
    parentName: String?,
    onCreate: suspend (String) -> NewNotebook,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var taken by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val clean = NotebookTree.clean(name)
    val problem =
        when {
            taken -> stringResource(Res.string.notebook_exists)
            failed -> stringResource(Res.string.notebook_create_failed)
            else -> null
        }
    val submit: () -> Unit = {
        if (clean.isNotEmpty() && !busy) {
            busy = true
            scope.launch {
                when (onCreate(clean)) {
                    is NewNotebook.Created -> {
                        onDismiss()
                    }

                    is NewNotebook.Exists -> {
                        taken = true
                        busy = false
                    }

                    NewNotebook.Invalid -> {
                        failed = true
                        busy = false
                    }
                }
            }
        }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.notebook_new)) },
        text = {
            DialogContent {
                parentName?.let { Text(stringResource(Res.string.notebook_new_in, it)) }
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= NotebookTree.MAX_NAME_LENGTH) name = it
                        taken = false
                        failed = false
                    },
                    label = { Text(stringResource(Res.string.notebook_name_label)) },
                    isError = taken || failed,
                    supportingText = problem?.let { text -> { Text(text) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.focusRequester(focus),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = submit, enabled = clean.isNotEmpty() && !busy) {
                Text(stringResource(Res.string.notebook_create))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
}

// ---------------------------- renaming, moving, deleting ----------------------------

/** A notebook and what is to be done with it, until its dialog is closed. */
internal class NotebookRequest(
    val id: String,
    val action: NotebookAction,
    /** For a Move: where it goes, when it was dragged there; no picker then. */
    val target: MoveTarget? = null,
)

/** The notebook a notebook was dragged onto ([parentId] null: the top level). */
internal class MoveTarget(
    val parentId: String?,
)

/** The Move of a notebook that [otherName] is in the way of, waiting for the answer to "Merge?". */
private class MoveMerge(
    val id: String,
    val parentId: String?,
    val otherName: String,
)

/**
 * The dialogs for what [request] asks of a notebook: its new name, the notebook to move it into, or what happens to
 * its notes when it is deleted (an empty notebook goes at once). [onDone] when the dialog is closed, [onGone] when
 * the notebook is deleted, so the screen that showed it can leave.
 */
@Composable
internal fun NotebookManagement(
    request: NotebookRequest?,
    nav: NotebookNavState,
    onDone: () -> Unit,
    onGone: (id: String) -> Unit,
) {
    val notebook = request?.let { asked -> nav.all.firstOrNull { it.id == asked.id } }
    if (request == null || notebook == null) {
        // The notebook went (deleted on another device) while its dialog was open.
        if (request != null) LaunchedEffect(request) { onDone() }
        return
    }
    val scope = rememberCoroutineScope()
    var merge by remember { mutableStateOf<MoveMerge?>(null) }
    // While a change is being written its dialog stays, so closing it does not end the work.
    var working by remember { mutableStateOf(false) }
    when (request.action) {
        NotebookAction.NewInside, NotebookAction.TogglePin -> {
            // Made by the host, with no dialog.
            LaunchedEffect(request) { onDone() }
        }

        NotebookAction.Rename -> {
            RenameNotebookDialog(
                name = notebook.name,
                onRename = { name, mergeThem -> nav.onRename(notebook.id, name, mergeThem) },
                onDismiss = onDone,
            )
        }

        NotebookAction.Move -> {
            val dropped = request.target
            if (dropped != null) {
                // Dragged onto a notebook: no question about where, only about a name in the way.
                LaunchedEffect(request) {
                    when (val result = nav.onMove(notebook.id, dropped.parentId, false)) {
                        is NotebookEdit.Clash -> merge = MoveMerge(notebook.id, dropped.parentId, result.otherName)
                        else -> onDone()
                    }
                }
            } else {
                NotebookPickerDialog(
                    title = stringResource(Res.string.notebook_move_notebook_title),
                    notebooks = nav.all,
                    selectedId = notebook.parentId,
                    excluded = setOf(notebook.id),
                    noneLabel = stringResource(Res.string.notebook_top_level),
                    onPick = { parentId ->
                        working = true
                        scope.launch {
                            when (val result = nav.onMove(notebook.id, parentId, false)) {
                                is NotebookEdit.Clash -> merge = MoveMerge(notebook.id, parentId, result.otherName)
                                else -> onDone()
                            }
                            working = false
                        }
                    },
                    // The merge question, if there is one, takes over; otherwise the picker is simply closed.
                    onDismiss = { if (!working && merge == null) onDone() },
                )
            }
        }

        NotebookAction.Delete -> {
            val inside = nav.all.count { it.parentId == notebook.id && it.deletedAt == null }
            val hasNotes = (nav.counts[notebook.id] ?: 0) > 0
            if (inside == 0 && !hasNotes) {
                // Nothing in it that could be lost: no question.
                LaunchedEffect(request) {
                    nav.onDelete(notebook.id, DeleteMode.MoveUp)
                    onGone(notebook.id)
                    onDone()
                }
            } else {
                DeleteNotebookDialog(
                    name = notebook.name,
                    notebooks = inside,
                    onDelete = { mode ->
                        scope.launch {
                            nav.onDelete(notebook.id, mode)
                            onGone(notebook.id)
                            onDone()
                        }
                    },
                    onDismiss = onDone,
                )
            }
        }
    }
    merge?.let { pending ->
        MergeNotebooksDialog(
            otherName = pending.otherName,
            onMerge = {
                merge = null
                scope.launch {
                    nav.onMove(pending.id, pending.parentId, true)
                    onDone()
                }
            },
            onDismiss = {
                merge = null
                onDone()
            },
        )
    }
}

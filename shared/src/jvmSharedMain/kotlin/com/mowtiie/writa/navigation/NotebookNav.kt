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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.core.ui.IconButton
import com.mowtiie.writa.core.ui.LocalDisplayPrefs
import com.mowtiie.writa.core.ui.MenuEntry
import com.mowtiie.writa.core.ui.RightClickItem
import com.mowtiie.writa.core.ui.RightClickMenu
import com.mowtiie.writa.core.ui.TextButton
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.WritaMenu
import com.mowtiie.writa.core.ui.menuItemIcon
import com.mowtiie.writa.core.ui.theme.LocalSerifFont
import com.mowtiie.writa.core.ui.theme.notebookColor
import com.mowtiie.writa.feature.notebooks.DeleteMode
import com.mowtiie.writa.feature.notebooks.DeleteNotebookDialog
import com.mowtiie.writa.feature.notebooks.MergeNotebooksDialog
import com.mowtiie.writa.feature.notebooks.NewNotebook
import com.mowtiie.writa.feature.notebooks.Notebook
import com.mowtiie.writa.feature.notebooks.NotebookDescriptionField
import com.mowtiie.writa.feature.notebooks.NotebookEdit
import com.mowtiie.writa.feature.notebooks.NotebookNode
import com.mowtiie.writa.feature.notebooks.NotebookPickerDialog
import com.mowtiie.writa.feature.notebooks.NotebookRepository
import com.mowtiie.writa.feature.notebooks.NotebookSort
import com.mowtiie.writa.feature.notebooks.NotebookTree
import com.mowtiie.writa.feature.notebooks.RenameNotebookDialog
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_chevron_right
import com.mowtiie.writa.shared.generated.resources.ic_delete
import com.mowtiie.writa.shared.generated.resources.ic_edit
import com.mowtiie.writa.shared.generated.resources.ic_more_vert
import com.mowtiie.writa.shared.generated.resources.ic_notebook
import com.mowtiie.writa.shared.generated.resources.ic_notebook_filled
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
import com.mowtiie.writa.shared.generated.resources.notebook_move_notebook
import com.mowtiie.writa.shared.generated.resources.notebook_move_notebook_title
import com.mowtiie.writa.shared.generated.resources.notebook_name_label
import com.mowtiie.writa.shared.generated.resources.notebook_new
import com.mowtiie.writa.shared.generated.resources.notebook_new_in
import com.mowtiie.writa.shared.generated.resources.notebook_new_sub
import com.mowtiie.writa.shared.generated.resources.notebook_notes
import com.mowtiie.writa.shared.generated.resources.notebook_pin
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
    val onCreate: suspend (name: String, parentId: String?, description: String) -> NewNotebook =
        { _, _, _ -> NewNotebook.Invalid },
    /** Every notebook, and the notes directly in each, for the dialogs that rename, move and delete. */
    val all: List<Notebook> = emptyList(),
    val counts: Map<String, Int> = emptyMap(),
    val onRename: suspend (
        id: String,
        name: String,
        description: String,
        merge: Boolean,
    ) -> NotebookEdit = { _, _, _, _ -> NotebookEdit.Invalid },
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
    val sort: NotebookSort = NotebookSort.NAME,
    val onSort: (NotebookSort) -> Unit = {},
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
                NotebookTree.flatten(
                    all,
                    settings.openNotebooks,
                    counts,
                    settings.pinnedNotebooks.toSet(),
                    settings.notebookSort,
                ),
                all,
                counts,
                settings.pinnedNotebooks,
                settings.recentNotebooks,
                settings.notebookSort,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), NotebookTreeState())

    suspend fun rename(
        id: String,
        name: String,
        description: String,
        merge: Boolean,
    ): NotebookEdit = attempt { notebooks.rename(id, name, merge, description) }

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

    fun onPin(
        id: String,
        pinned: Boolean,
    ) {
        viewModelScope.launch { settingsStore.setNotebookPinned(id, pinned) }
    }

    fun onSort(sort: NotebookSort) {
        viewModelScope.launch { settingsStore.setNotebookSort(sort) }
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
        description: String,
    ): NewNotebook =
        try {
            notebooks.create(name, parentId, description).also { made ->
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
            sort = tree.sort,
            onSort = viewModel::onSort,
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
    val sort: NotebookSort = NotebookSort.NAME,
)

// ---------------------------- rows ----------------------------

/**
 * A notebook on the Notebooks screen: its notebook icon in the notebook colour, its name, then a small pin when it
 * is pinned, how many notes it holds (the ones in the notebooks inside it too) and, at the end, a chevron that opens
 * and closes what is inside it (room for one without notebooks inside, so the counts line up). A tap opens its notes; a
 * right-click, a long press or a screen reader's custom actions offer pinning, renaming, moving and deleting.
 * Screen readers get "Work, notebook, level 1, collapsed, 3 notes".
 */
@Composable
internal fun NotebookTreeRow(
    node: NotebookNode,
    onOpen: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onAction: (NotebookAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pinned = node.pinned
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
                modifier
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
            NotebookRow(node = node, onOpen = onOpen, onToggle = onToggle, description = description)
            // The phone's long press: the same actions, in a menu under the row.
            WritaMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                groups =
                    {
                        listOf(
                            NotebookAction.entries.map { action ->
                                MenuEntry(labels.getValue(action), menuItemIcon(actionIcon(action, pinned))) {
                                    menuOpen = false
                                    onAction(action)
                                }
                            },
                        )
                    },
            )
        }
    }
}

@Composable
private fun actionLabels(pinned: Boolean): Map<NotebookAction, String> =
    mapOf(
        NotebookAction.NewInside to stringResource(Res.string.notebook_new_sub),
        NotebookAction.TogglePin to stringResource(if (pinned) Res.string.notebook_unpin else Res.string.notebook_pin),
        NotebookAction.Rename to stringResource(Res.string.notebook_rename),
        NotebookAction.Move to stringResource(Res.string.notebook_move_notebook),
        NotebookAction.Delete to stringResource(Res.string.notebook_delete),
    )

private fun actionIcon(
    action: NotebookAction,
    pinned: Boolean,
): DrawableResource =
    when (action) {
        NotebookAction.NewInside -> Res.drawable.ic_plus

        // Filled only for what is on: a pinned notebook's menu offers to unpin it.
        NotebookAction.TogglePin -> if (pinned) Res.drawable.ic_pin else Res.drawable.ic_pin_outline

        NotebookAction.Rename -> Res.drawable.ic_edit

        NotebookAction.Move -> Res.drawable.ic_notebook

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
 * One row of the tree: the notebook icon, name, pin, count and, at the end, the chevron. Only the content is indented,
 * and a faint line at each level above shows how deep the row sits.
 */
@Composable
private fun NotebookRow(
    node: NotebookNode,
    onOpen: () -> Unit,
    onToggle: (Boolean) -> Unit,
    description: String,
) {
    val colors = MaterialTheme.colorScheme
    val guide = colors.outlineVariant
    val density = LocalDensity.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(RowHeight)
                .clip(MaterialTheme.shapes.large)
                .drawBehind {
                    val step = with(density) { IndentStep.toPx() }
                    for (level in 1..node.depth) {
                        val x = step * (level - 1) + with(density) { GuideOffset.toPx() }
                        drawLine(guide, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                    }
                }.clickable(role = Role.Button, onClick = onOpen)
                // The name is read from its text; this adds the rest: "notebook, level 1, collapsed, 3 notes".
                .semantics { stateDescription = description }
                .padding(end = 8.dp),
    ) {
        Spacer(Modifier.width(RowStart + IndentStep * node.depth))
        Icon(
            painterResource(Res.drawable.ic_notebook),
            contentDescription = null,
            tint = notebookColor(),
            modifier = Modifier.size(24.dp),
        )
        // The name takes all the width the pin and the count leave, so they end at the row's edge. A second weighted
        // sibling in the Row (a spacer) would split the width with the name and leave the count short of the edge.
        Text(
            text = node.name,
            style = MaterialTheme.typography.bodyLarge,
            // The top level in the serif, as the titles are: the notebooks you named first.
            fontFamily = if (node.depth == 0) LocalSerifFont.current else null,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 12.dp),
        )
        if (node.pinned) {
            // Filled: it says the notebook is on. It sits just before the count.
            Icon(
                painterResource(Res.drawable.ic_pin),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp).size(16.dp),
            )
        }
        if (LocalDisplayPrefs.current.counts) {
            Text(
                text = node.subtreeCount.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Chevron(node, onToggle)
    }
}

/** How long a drag held over something closed waits before it opens. */
private const val SPRING_DELAY_MS = 700L

private val RowHeight = 56.dp
private val IndentStep = 24.dp

/** Where a top-level row's folder starts, from the row's edge. */
private val RowStart = 16.dp

/**
 * Where a level's line runs: under the middle of the folder of the notebook it belongs to (the one a level up), so it
 * stays clear of the folder of the row it is drawn in.
 */
private val GuideOffset = RowStart + 12.dp

/**
 * The chevron of a notebook with notebooks inside, at the row's end where the names have the room it would take at the
 * start: down while it is closed, up while it is open. A notebook without any has room the width of one, so the counts
 * line up.
 */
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
            modifier = Modifier.size(20.dp).rotate(if (node.isOpen) -90f else 90f),
        )
    }
}

@Composable
private fun notebookDescription(node: NotebookNode): String {
    val state = stringResource(if (node.isOpen) Res.string.notebook_state_open else Res.string.notebook_state_closed)
    val base = stringResource(Res.string.notebook_row_description, node.depth + 1)
    val count = pluralStringResource(Res.plurals.notebook_notes, node.subtreeCount, node.subtreeCount)
    // Not said when the counts are not shown.
    val notes = count.takeIf { LocalDisplayPrefs.current.counts }
    return listOfNotNull(base, state.takeIf { node.hasChildren }, notes).joinToString(", ")
}

// ---------------------------- the dialog ----------------------------

/**
 * Names a new notebook, inside [parentName] when given. [onCreate] answers whether it was made; a name already in
 * that place says so, and the dialog stays open.
 */
@Composable
fun NewNotebookDialog(
    parentName: String?,
    onCreate: suspend (name: String, description: String) -> NewNotebook,
    onDismiss: () -> Unit,
    /** Whether to offer the optional description (a quick "New notebook…" from a picker leaves it out). */
    withDescription: Boolean = true,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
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
                when (onCreate(clean, NotebookTree.cleanDescription(description))) {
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
                    keyboardOptions =
                        KeyboardOptions(
                            autoCorrectEnabled = false,
                            imeAction = if (withDescription) ImeAction.Next else ImeAction.Done,
                        ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.focusRequester(focus),
                )
                if (withDescription) NotebookDescriptionField(description) { description = it }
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
                description = notebook.description,
                onRename = { name, description, mergeThem -> nav.onRename(notebook.id, name, description, mergeThem) },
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

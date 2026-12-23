package com.mowtiie.writa.feature.notebooks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.Button
import com.mowtiie.writa.core.ui.ChoiceRow
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.core.ui.IconButton
import com.mowtiie.writa.core.ui.TextButton
import com.mowtiie.writa.core.ui.TopBarTitle
import com.mowtiie.writa.navigation.NewNotebookDialog
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_chevron_right
import com.mowtiie.writa.shared.generated.resources.ic_new_notebook
import com.mowtiie.writa.shared.generated.resources.notebook_collapse
import com.mowtiie.writa.shared.generated.resources.notebook_expand
import com.mowtiie.writa.shared.generated.resources.notebook_new
import com.mowtiie.writa.shared.generated.resources.notebook_new_ellipsis
import com.mowtiie.writa.shared.generated.resources.notebook_none
import com.mowtiie.writa.shared.generated.resources.notebook_path_separator
import com.mowtiie.writa.shared.generated.resources.notebook_pick_title
import com.mowtiie.writa.shared.generated.resources.notebook_recent
import com.mowtiie.writa.shared.generated.resources.notebook_search
import com.mowtiie.writa.shared.generated.resources.notebook_search_none
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The notebooks notes were last filed in on this device, for the picker's short list. */
class RecentNotebooksViewModel(
    private val settingsStore: SettingsStore,
) : ViewModel() {
    val recent: StateFlow<List<String>> =
        settingsStore.settings
            .map { it.recentNotebooks }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun picked(id: String) {
        viewModelScope.launch { settingsStore.noteRecentNotebook(id) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

/** How many notebooks it takes before the picker offers a search. */
private const val SEARCH_FROM = 6
private const val RECENT_SHOWN = 3

/**
 * Picks one notebook, or none, from the tree of [notebooks]: "No notebook" first, then the notebooks, whose branches
 * open and close with a chevron (the one holding [selectedId] starts open). Picking calls [onPick] and closes the
 * dialog. "New notebook…" makes one at the top level with [onCreate] and picks it; without [onCreate] there is none.
 */
@Composable
fun NotebookPickerDialog(
    title: String,
    notebooks: List<Notebook>,
    selectedId: String?,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit,
    onCreate: (suspend (String) -> NewNotebook)? = null,
    /** What the first row is called, for "no notebook" (the top level, when moving a notebook). */
    noneLabel: String = stringResource(Res.string.notebook_none),
    /** Notebooks that cannot be picked, nor can anything inside them (a notebook being moved). */
    excluded: Set<String> = emptySet(),
) {
    // The branches above the chosen notebook start open, so it is in sight.
    var open by rememberSaveable {
        mutableStateOf(
            NotebookTree
                .path(notebooks, selectedId)
                .dropLast(1)
                .map { it.id }
                .toSet()
                .toList(),
        )
    }
    var creating by rememberSaveable { mutableStateOf(false) }
    val hidden = excluded + excluded.flatMap { NotebookTree.descendantIds(notebooks, it) }
    val choices = notebooks.filter { it.id !in hidden }
    val rows = NotebookTree.flatten(choices, open.toSet())
    val recents: RecentNotebooksViewModel = appViewModel { app -> RecentNotebooksViewModel(app.settingsStore) }
    val recentIds by recents.recent.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val searching = query.isNotBlank()
    val separator = stringResource(Res.string.notebook_path_separator)
    val pick: (String?) -> Unit = { id ->
        id?.let(recents::picked)
        onPick(id)
        onDismiss()
    }
    // What a search finds, each with the path that tells it from the others of the same name.
    val found =
        if (searching) {
            choices
                .filter { it.deletedAt == null && it.name.contains(query.trim(), ignoreCase = true) }
                .map { it to (NotebookTree.pathText(choices, it.id, separator) ?: it.name) }
                .sortedBy { it.second.lowercase() }
        } else {
            emptyList()
        }
    val recentRows =
        if (searching) {
            emptyList()
        } else {
            recentIds
                .mapNotNull { id -> choices.firstOrNull { it.id == id && it.deletedAt == null } }
                .take(RECENT_SHOWN)
                .map { it to (NotebookTree.pathText(choices, it.id, separator) ?: it.name) }
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            DialogContent {
                if (choices.size >= SEARCH_FROM) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(stringResource(Res.string.notebook_search)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Column(
                    Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()).selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    if (searching) {
                        if (found.isEmpty()) {
                            Text(
                                stringResource(Res.string.notebook_search_none),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                        for ((notebook, path) in found) {
                            ChoiceRow(
                                label = path,
                                selected = notebook.id == selectedId,
                                onClick = { pick(notebook.id) },
                            )
                        }
                    } else {
                        // As wide as the notebooks' rows, which end with a chevron's room.
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ChoiceRow(
                                label = noneLabel,
                                selected = notebooks.none { it.id == selectedId && it.deletedAt == null },
                                onClick = { pick(null) },
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(40.dp))
                        }
                        if (recentRows.isNotEmpty()) {
                            Text(
                                stringResource(Res.string.notebook_recent),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                            )
                            for ((notebook, path) in recentRows) {
                                ChoiceRow(
                                    label = path,
                                    selected = notebook.id == selectedId,
                                    onClick = { pick(notebook.id) },
                                )
                            }
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        }
                        for (node in rows) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = (16 * node.depth).dp),
                            ) {
                                ChoiceRow(
                                    label = node.name,
                                    selected = node.id == selectedId,
                                    onClick = { pick(node.id) },
                                    modifier = Modifier.weight(1f),
                                )
                                PickerChevron(node) { opened ->
                                    open = if (opened) open + node.id else open - node.id
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (onCreate != null) {
                TextButton(onClick = { creating = true }) { Text(stringResource(Res.string.notebook_new_ellipsis)) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
    if (creating && onCreate != null) {
        NewNotebookDialog(
            parentName = null,
            onCreate = { name, _ ->
                onCreate(name).also { made -> if (made is NewNotebook.Created) pick(made.id) }
            },
            onDismiss = { creating = false },
            withDescription = false,
        )
    }
}

/** The height of the phone's sheet: fixed, so a list that changes length never moves the sheet (see `ui.md`). */
private val SheetHeight = 480.dp

/** The width of the desktop's side sheet. */
private val SideSheetWidth = 360.dp

/**
 * The editor's notebook picker as a sheet: from the bottom on the phone, from the right edge on the desktop
 * ([sideSheet]). "No notebook" first, then the tree of [notebooks] (the branches above [selectedId] start open), and a
 * New notebook button at the foot that makes one at the top level with [onCreate] and picks it. No search and no
 * recent list: the tree is the way in. Picking calls [onPick] and closes the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotebookPickerSheet(
    notebooks: List<Notebook>,
    selectedId: String?,
    onPick: (String?) -> Unit,
    onCreate: suspend (String) -> NewNotebook,
    onDismiss: () -> Unit,
    sideSheet: Boolean,
) {
    var creating by rememberSaveable { mutableStateOf(false) }
    val pick: (String?) -> Unit = { id ->
        onPick(id)
        onDismiss()
    }
    val content: @Composable (Modifier) -> Unit = { modifier ->
        PickerSheetContent(notebooks, selectedId, pick, onNew = { creating = true }, sideSheet, modifier)
    }
    if (sideSheet) {
        SideSheet(onDismiss) { content(Modifier.fillMaxSize()) }
    } else {
        // Open or closed, never halfway: halfway, the New notebook button at the foot would be below the screen.
        val sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            )
        ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
            content(Modifier.height(SheetHeight))
        }
    }
    if (creating) {
        NewNotebookDialog(
            parentName = null,
            onCreate = { name, _ ->
                onCreate(name).also { made -> if (made is NewNotebook.Created) pick(made.id) }
            },
            onDismiss = { creating = false },
            withDescription = false,
        )
    }
}

/** The sheet's title, its tree of notebooks (scrolling), and the New notebook button that stays at the foot. */
@Composable
private fun PickerSheetContent(
    notebooks: List<Notebook>,
    selectedId: String?,
    onPick: (String?) -> Unit,
    onNew: () -> Unit,
    sideSheet: Boolean,
    modifier: Modifier = Modifier,
) {
    // The branches above the chosen notebook start open, so it is in sight.
    var open by rememberSaveable {
        mutableStateOf(NotebookTree.path(notebooks, selectedId).dropLast(1).map { it.id })
    }
    val rows = NotebookTree.flatten(notebooks, open.toSet())
    Column(modifier) {
        // The side sheet has no handle above its title, so the title keeps clear of the window's top edge itself.
        ProvideTextStyle(MaterialTheme.typography.titleLarge) {
            TopBarTitle(
                stringResource(Res.string.notebook_pick_title),
                Modifier.padding(start = 24.dp, end = 24.dp, top = if (sideSheet) 24.dp else 8.dp, bottom = 8.dp),
            )
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .selectableGroup()
                .padding(horizontal = 16.dp),
        ) {
            // As wide as the notebooks' rows, which end with a chevron's room.
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChoiceRow(
                    label = stringResource(Res.string.notebook_none),
                    selected = notebooks.none { it.id == selectedId && it.deletedAt == null },
                    onClick = { onPick(null) },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(40.dp))
            }
            for (node in rows) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = (16 * node.depth).dp),
                ) {
                    ChoiceRow(
                        label = node.name,
                        selected = node.id == selectedId,
                        onClick = { onPick(node.id) },
                        modifier = Modifier.weight(1f),
                    )
                    PickerChevron(node) { opened ->
                        open = if (opened) open + node.id else open - node.id
                    }
                }
            }
        }
        // With a pointer the button is not given a 48dp box to be tapped in, which would put 4dp more round it than
        // the 16dp margin says.
        CompositionLocalProvider(
            LocalMinimumInteractiveComponentSize provides if (sideSheet) Dp.Unspecified else 48.dp,
        ) {
            Button(onClick = onNew, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Icon(
                    painterResource(Res.drawable.ic_new_notebook),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.notebook_new))
            }
        }
    }
}

/**
 * A sheet from the right edge, for the desktop (material3 has none): the window dims behind it, it slides in, and a
 * click outside it or Esc closes it. It is a dialog, so the focus stays inside it until it closes.
 */
@Composable
private fun SideSheet(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        ) {
            // An effects spring, which does not overshoot: an overshoot would show a gap at the window's edge.
            val slide = MaterialTheme.motionScheme.defaultEffectsSpec<IntOffset>()
            AnimatedVisibility(
                visibleState = shown,
                enter = slideInHorizontally(slide) { it },
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    // A click on the sheet itself is not a click outside it.
                    modifier =
                        Modifier
                            .width(
                                SideSheetWidth,
                            ).fillMaxHeight()
                            .pointerInput(Unit) { detectTapGestures { } },
                    content = content,
                )
            }
        }
    }
}

/** The chevron at the end of a picker row: down while the notebook is closed, up while it is open. */
@Composable
private fun PickerChevron(
    node: NotebookNode,
    onToggle: (Boolean) -> Unit,
) {
    if (!node.hasChildren) {
        Spacer(Modifier.width(40.dp))
        return
    }
    val label =
        stringResource(if (node.isOpen) Res.string.notebook_collapse else Res.string.notebook_expand, node.name)
    Box(Modifier.size(40.dp)) {
        IconButton(onClick = { onToggle(!node.isOpen) }, modifier = Modifier.size(40.dp)) {
            Icon(
                painterResource(Res.drawable.ic_chevron_right),
                contentDescription = label,
                modifier = Modifier.rotate(if (node.isOpen) -90f else 90f),
            )
        }
    }
}

package com.mowtiie.writa.navigation

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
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
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.feature.notebooks.NewNotebook
import com.mowtiie.writa.feature.notebooks.NotebookNode
import com.mowtiie.writa.feature.notebooks.NotebookRepository
import com.mowtiie.writa.feature.notebooks.NotebookTree
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_chevron_right
import com.mowtiie.writa.shared.generated.resources.ic_folder
import com.mowtiie.writa.shared.generated.resources.ic_folder_filled
import com.mowtiie.writa.shared.generated.resources.ic_plus
import com.mowtiie.writa.shared.generated.resources.notebook_collapse
import com.mowtiie.writa.shared.generated.resources.notebook_create
import com.mowtiie.writa.shared.generated.resources.notebook_create_failed
import com.mowtiie.writa.shared.generated.resources.notebook_exists
import com.mowtiie.writa.shared.generated.resources.notebook_expand
import com.mowtiie.writa.shared.generated.resources.notebook_name_label
import com.mowtiie.writa.shared.generated.resources.notebook_new
import com.mowtiie.writa.shared.generated.resources.notebook_new_in
import com.mowtiie.writa.shared.generated.resources.notebook_notes
import com.mowtiie.writa.shared.generated.resources.notebook_row_description
import com.mowtiie.writa.shared.generated.resources.notebook_state_closed
import com.mowtiie.writa.shared.generated.resources.notebook_state_open
import com.mowtiie.writa.shared.generated.resources.notebooks_title
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import java.io.IOException
import java.security.GeneralSecurityException

/** The notebooks in the navigation: the visible rows of the tree and what can be done with them. */
class NotebookNavState(
    val rows: List<NotebookNode> = emptyList(),
    val onToggle: (id: String, open: Boolean) -> Unit = { _, _ -> },
    /** Makes a notebook; the result says whether it was made, or the name is taken. */
    val onCreate: suspend (name: String, parentId: String?) -> NewNotebook = { _, _ -> NewNotebook.Invalid },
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
)

class NotebookNavViewModel(
    private val notebooks: NotebookRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {
    val rows: StateFlow<List<NotebookNode>> =
        combine(
            notebooks.observeNotebooks(),
            notebooks.observeNoteCounts(),
            settingsStore.settings.map { it.openNotebooks },
        ) { all, counts, open -> NotebookTree.flatten(all, open, counts) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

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
    val rows by viewModel.rows.collectAsStateWithLifecycle()
    return remember(rows, viewModel) { NotebookNavState(rows, viewModel::onToggle, viewModel::create) }
}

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
) {
    val description = notebookDescription(node)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = (12 + 16 * node.depth).dp, end = 12.dp),
    ) {
        Chevron(node, onToggle)
        NavigationDrawerItem(
            label = { Text(node.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            icon = {
                Icon(
                    painterResource(if (selected) Res.drawable.ic_folder_filled else Res.drawable.ic_folder),
                    contentDescription = null,
                )
            },
            badge = { if (node.noteCount > 0) Text(node.noteCount.toString()) },
            selected = selected,
            onClick = onSelect,
            // The name is read from its text; this adds the rest: "notebook, level 1, collapsed, 3 notes".
            modifier = Modifier.weight(1f).semantics { stateDescription = description },
            colors = NavigationDrawerItemDefaults.colors(),
        )
    }
}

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
            modifier = Modifier.rotate(if (node.isOpen) 90f else 0f),
        )
    }
}

@Composable
private fun notebookDescription(node: NotebookNode): String {
    val state = stringResource(if (node.isOpen) Res.string.notebook_state_open else Res.string.notebook_state_closed)
    val base = stringResource(Res.string.notebook_row_description, node.depth + 1)
    val notes = pluralStringResource(Res.plurals.notebook_notes, node.noteCount, node.noteCount)
    return if (node.hasChildren) "$base, $state, $notes" else "$base, $notes"
}

/**
 * The notebooks in the rail: expanded, as rows with a chevron under a "Notebooks" heading; icon-only, the top-level
 * notebooks as items with their own name under the icon. They scroll within the room left below the places.
 */
@Composable
internal fun NotebookRailItems(
    nav: NotebookNav,
    railExpanded: Boolean,
    /** Where the rail ends, in the window's pixels. */
    bottom: () -> Float,
    onSelect: (String) -> Unit,
) {
    var top by remember { mutableFloatStateOf(0f) }
    val room = with(LocalDensity.current) { (bottom() - top).coerceAtLeast(0f).toDp() }
    Column(
        // The rail offers each child its whole height, so the tree is held to what is left below the places.
        Modifier
            .onGloballyPositioned { top = it.positionInWindow().y }
            .heightIn(max = room)
            .verticalScroll(rememberScrollState()),
    ) {
        Spacer(Modifier.height(12.dp))
        if (railExpanded) {
            NotebooksHeading(nav.onNew)
            for (node in nav.rows) {
                NotebookDrawerRow(
                    node = node,
                    selected = node.id == nav.selectedId,
                    onSelect = { onSelect(node.id) },
                    onToggle = { open -> nav.onToggle(node.id, open) },
                )
            }
        } else {
            val new = stringResource(Res.string.notebook_new)
            WideNavigationRailItem(
                selected = false,
                onClick = nav.onNew,
                icon = { Icon(painterResource(Res.drawable.ic_plus), contentDescription = null) },
                label = { Text(new, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                railExpanded = false,
            )
            for (node in nav.rows.filter { it.depth == 0 }) {
                val description = notebookDescription(node)
                WideNavigationRailItem(
                    selected = node.id == nav.selectedId,
                    onClick = { onSelect(node.id) },
                    icon = {
                        Icon(
                            painterResource(
                                if (node.id ==
                                    nav.selectedId
                                ) {
                                    Res.drawable.ic_folder_filled
                                } else {
                                    Res.drawable.ic_folder
                                },
                            ),
                            contentDescription = null,
                        )
                    },
                    label = { Text(node.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    railExpanded = false,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = "${node.name}, $description" },
                )
            }
        }
    }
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

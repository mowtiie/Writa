package com.mowtiie.writa.feature.notebooks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.ChoiceRow
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.navigation.NewNotebookDialog
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_chevron_right
import com.mowtiie.writa.shared.generated.resources.notebook_collapse
import com.mowtiie.writa.shared.generated.resources.notebook_expand
import com.mowtiie.writa.shared.generated.resources.notebook_new_ellipsis
import com.mowtiie.writa.shared.generated.resources.notebook_none
import com.mowtiie.writa.shared.generated.resources.notebook_path_separator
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
                        ChoiceRow(
                            label = noneLabel,
                            selected = notebooks.none { it.id == selectedId && it.deletedAt == null },
                            onClick = { pick(null) },
                        )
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
                                PickerChevron(node) { opened ->
                                    open = if (opened) open + node.id else open - node.id
                                }
                                ChoiceRow(
                                    label = node.name,
                                    selected = node.id == selectedId,
                                    onClick = { pick(node.id) },
                                    modifier = Modifier.weight(1f),
                                )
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
                modifier = Modifier.rotate(if (node.isOpen) 90f else 0f),
            )
        }
    }
}

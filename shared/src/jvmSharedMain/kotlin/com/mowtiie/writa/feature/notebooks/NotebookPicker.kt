package com.mowtiie.writa.feature.notebooks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            DialogContent {
                Column(
                    Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()).selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    ChoiceRow(
                        label = noneLabel,
                        selected = notebooks.none { it.id == selectedId && it.deletedAt == null },
                        onClick = {
                            onPick(null)
                            onDismiss()
                        },
                    )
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
                                onClick = {
                                    onPick(node.id)
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                            )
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
            onCreate = { name ->
                onCreate(name).also { made ->
                    if (made is NewNotebook.Created) {
                        onPick(made.id)
                        onDismiss()
                    }
                }
            },
            onDismiss = { creating = false },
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

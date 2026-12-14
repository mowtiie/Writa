package com.mowtiie.writa.feature.tags

import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.ChoiceRow
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.feature.notes.TagPath
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.tag_change_failed
import com.mowtiie.writa.shared.generated.resources.tag_merge_confirm
import com.mowtiie.writa.shared.generated.resources.tag_merge_message
import com.mowtiie.writa.shared.generated.resources.tag_merge_title
import com.mowtiie.writa.shared.generated.resources.tag_move_title
import com.mowtiie.writa.shared.generated.resources.tag_move_top
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Where [tag] can move to: null (the top level) and tags of [all], by name. */
internal fun destinations(
    tag: String,
    all: List<String>,
): List<String?> {
    val top = if (TagPath.canMove(tag, null)) listOf(null) else emptyList()
    return top + all.filter { TagPath.canMove(tag, it) }.sortedWith(String.CASE_INSENSITIVE_ORDER)
}

/** "Move to…": where [tag] should go. A click moves it there. */
@Composable
internal fun MoveTagDialog(
    tag: String,
    all: List<String>,
    onMove: (parent: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.tag_move_title, tag)) },
        text = {
            DialogContent(Modifier.selectableGroup()) {
                for (parent in destinations(tag, all)) {
                    ChoiceRow(
                        label = parent?.let { "#$it" } ?: stringResource(Res.string.tag_move_top),
                        selected = false,
                        onClick = {
                            onDismiss()
                            onMove(parent)
                        },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
}

/**
 * Moves [tag] to [target], its new full name: at once, or after asking when another tag has that name and the two
 * would merge. Says so if the change could not be written.
 */
@Composable
internal fun MoveTag(
    tag: String,
    target: String,
    existing: List<String>,
    rename: suspend (String) -> Boolean,
    onDone: () -> Unit,
) {
    val other = remember(tag, target) { existing.firstOrNull { Tags.key(it) == Tags.key(target) } }
    var confirmed by remember(tag, target) { mutableStateOf(other == null) }
    var failed by remember(tag, target) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val move = {
        scope.launch { if (rename(other ?: target)) onDone() else failed = true }
        Unit
    }
    LaunchedEffect(tag, target) { if (other == null) move() }

    if (!failed && confirmed) return
    AlertDialog(
        onDismissRequest = onDone,
        title = { if (other != null) Text(stringResource(Res.string.tag_merge_title, other)) },
        text = {
            DialogContent {
                if (other != null) Text(stringResource(Res.string.tag_merge_message, tag, other))
                if (failed) {
                    Text(
                        stringResource(Res.string.tag_change_failed),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            if (!failed) {
                TextButton(
                    onClick = {
                        confirmed = true
                        move()
                    },
                ) { Text(stringResource(Res.string.tag_merge_confirm)) }
            }
        },
        dismissButton = { TextButton(onClick = onDone) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
}

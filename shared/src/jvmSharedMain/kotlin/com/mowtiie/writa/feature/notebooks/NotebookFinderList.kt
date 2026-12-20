package com.mowtiie.writa.feature.notebooks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_notebook
import com.mowtiie.writa.shared.generated.resources.ic_search
import com.mowtiie.writa.shared.generated.resources.notebook_path_separator
import com.mowtiie.writa.shared.generated.resources.notebook_search
import com.mowtiie.writa.shared.generated.resources.notebook_search_none
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * A search field over the notebooks that match it ([NotebookFinder]): with nothing typed, the [recent] ones first.
 * Each result is the notebook's name and, when it sits inside another, the path above it. A click, or ↓ ↑ and Enter
 * from the field, calls [onPick]; Esc calls [onEscape]. Used by "Go to notebook" and the Notebooks screen.
 */
@Composable
fun NotebookFinderList(
    notebooks: List<Notebook>,
    recent: List<String>,
    onPick: (NotebookMatch) -> Unit,
    modifier: Modifier = Modifier,
    onEscape: (() -> Unit)? = null,
    /** Puts the cursor in the field when it appears (not on a phone, where that raises the keyboard). */
    focusOnStart: Boolean = true,
    maxListHeight: Dp = 360.dp,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var index by remember { mutableIntStateOf(0) }
    val results = remember(notebooks, query, recent) { NotebookFinder.find(notebooks, query, recent) }
    // A new search starts at its best match; a list that shrank keeps the choice inside it.
    LaunchedEffect(query) { index = 0 }
    val chosen = index.coerceIn(0, (results.size - 1).coerceAtLeast(0))
    val listState = rememberLazyListState()
    LaunchedEffect(chosen) { if (results.isNotEmpty()) listState.animateScrollToItem(chosen) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(focusOnStart) { if (focusOnStart) focus.requestFocus() }
    val separator = stringResource(Res.string.notebook_path_separator)
    Column(modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(Res.string.notebook_search)) },
            leadingIcon = { Icon(painterResource(Res.drawable.ic_search), contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { results.getOrNull(chosen)?.let(onPick) }),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.DirectionDown -> {
                                index = (chosen + 1).coerceAtMost(results.size - 1)
                                true
                            }

                            Key.DirectionUp -> {
                                index = (chosen - 1).coerceAtLeast(0)
                                true
                            }

                            Key.Escape -> {
                                onEscape?.invoke()
                                onEscape != null
                            }

                            else -> {
                                false
                            }
                        }
                    },
        )
        if (results.isEmpty()) {
            Text(
                stringResource(Res.string.notebook_search_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        } else {
            LazyColumn(state = listState, modifier = Modifier.heightIn(max = maxListHeight).padding(top = 8.dp)) {
                itemsIndexed(results, key = { _, match -> match.id }) { position, match ->
                    FinderRow(match, separator, highlighted = position == chosen, onClick = { onPick(match) })
                }
            }
        }
    }
}

@Composable
private fun FinderRow(
    match: NotebookMatch,
    separator: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(if (highlighted) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Icon(
            painterResource(Res.drawable.ic_notebook),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                match.name,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // Where it sits, for a notebook inside another: the same name can be in two places.
            if (match.path.size > 1) {
                Text(
                    match.path.dropLast(1).joinToString(separator),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

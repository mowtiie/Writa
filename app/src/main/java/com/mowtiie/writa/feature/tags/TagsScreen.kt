package com.mowtiie.writa.feature.tags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mowtiie.writa.R
import com.mowtiie.writa.core.ui.DrawerButton
import com.mowtiie.writa.core.ui.TopBarTitle
import com.mowtiie.writa.feature.notes.ui.NoteListMargin
import com.mowtiie.writa.feature.notes.ui.RevealAction
import com.mowtiie.writa.feature.notes.ui.SwipeToReveal
import com.mowtiie.writa.feature.notes.ui.noteListItemColors

/** Where the Tags screen can lead. */
class TagsNavigation(
    val onOpenTag: (String) -> Unit = {},
    val onOpenDrawer: () -> Unit = {},
)

/** Renaming and deleting a tag across every note. Each answers false if the change could not be written. */
class TagsActions(
    val rename: suspend (from: String, to: String) -> Boolean = { _, _ -> true },
    val delete: suspend (tag: String) -> Boolean = { true },
)

@Composable
fun TagsDestination(
    navigation: TagsNavigation,
    viewModel: TagsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel) { TagsActions(viewModel::rename, viewModel::delete) }
    TagsScreen(state, actions, navigation)
}

/**
 * Every tag, each with how many notes have it. Tapping a tag shows its notes; swiping it towards its start reveals
 * Rename and Delete, as swiping a note does, and screen readers get them as the tag's custom actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagsScreen(
    state: TagsUiState,
    actions: TagsActions,
    navigation: TagsNavigation,
) {
    // At most one tag is swiped open.
    var openTag by remember { mutableStateOf<String?>(null) }
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { TopBarTitle(stringResource(R.string.tags_title)) },
                navigationIcon = { DrawerButton(navigation.onOpenDrawer) },
                scrollBehavior = scrollBehavior,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            LazyColumn(
                contentPadding =
                    PaddingValues(start = NoteListMargin, end = NoteListMargin, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(state.tags, key = { _, tag -> tag.name.lowercase() }) { index, tag ->
                    TagRow(
                        tag = tag,
                        shapes = ListItemDefaults.segmentedShapes(index = index, count = state.tags.size),
                        closeRequested = openTag != tag.name,
                        onOpened = { openTag = tag.name },
                        onOpen = { navigation.onOpenTag(tag.name) },
                        onRename = {
                            openTag = null
                            renaming = tag.name
                        },
                        onDelete = {
                            openTag = null
                            deleting = tag.name
                        },
                    )
                }
            }
            if (state.isLoaded && state.tags.isEmpty()) EmptyTags()
        }
    }

    renaming?.let { tag ->
        RenameTagDialog(
            tag = tag,
            existing = state.tags.map { it.name },
            onRename = { to -> actions.rename(tag, to) },
            onDismiss = { renaming = null },
        )
    }
    deleting?.let { tag ->
        DeleteTagDialog(tag = tag, onDelete = { actions.delete(tag) }, onDismiss = { deleting = null })
    }
}

/**
 * A tag: its name, the notes that have it ("home, 5 notes" for screen readers), and where they are when some are
 * archived or trashed. Swiped, it narrows to show Rename and Delete; a tap on it then closes it.
 */
@Composable
private fun TagRow(
    tag: TagSummary,
    shapes: ListItemShapes,
    closeRequested: Boolean,
    onOpened: () -> Unit,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val rename = stringResource(R.string.tag_rename)
    val delete = stringResource(R.string.tag_delete)
    val where = whereText(tag)
    val count = pluralStringResource(R.plurals.drawer_item_with_count, tag.total, tag.name, tag.total)
    val description = if (where == null) count else "$count, $where"
    SwipeToReveal(
        actions = listOf(RevealAction(rename, R.drawable.ic_edit, onRename)),
        primary = RevealAction(delete, R.drawable.ic_delete, onDelete),
        closeRequested = closeRequested,
        onOpened = onOpened,
        inPlace = true,
    ) { moved, close ->
        SegmentedListItem(
            onClick = { if (moved) close() else onOpen() },
            // While swiped, the tag is rounded all round, as a swiped note is.
            shapes = if (moved) ListItemDefaults.shapes(shape = MaterialTheme.shapes.large) else shapes,
            colors = noteListItemColors(),
            leadingContent = { Icon(painterResource(R.drawable.ic_label), contentDescription = null) },
            supportingContent = where?.let { { Text(it) } },
            trailingContent = { Text(tag.total.toString(), style = MaterialTheme.typography.labelLarge) },
            modifier =
                Modifier.fillMaxWidth().semantics {
                    contentDescription = description
                    customActions =
                        listOf(
                            CustomAccessibilityAction(rename) {
                                onRename()
                                true
                            },
                            CustomAccessibilityAction(delete) {
                                onDelete()
                                true
                            },
                        )
                },
        ) {
            Text(tag.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** "2 archived · 1 in the trash", or null when every note with the tag is in the list. */
@Composable
private fun whereText(tag: TagSummary): String? {
    val parts =
        listOfNotNull(
            tag.archived.takeIf { it > 0 }?.let { stringResource(R.string.tags_archived, it) },
            tag.trashed.takeIf { it > 0 }?.let { stringResource(R.string.tags_trashed, it) },
        )
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

@Composable
private fun EmptyTags() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(36.dp),
    ) {
        Icon(
            painterResource(R.drawable.ic_label),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp),
        )
        Text(
            text = stringResource(R.string.tags_empty),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}

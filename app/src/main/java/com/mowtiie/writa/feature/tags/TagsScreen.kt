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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.ChoiceRow
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.core.ui.DrawerButton
import com.mowtiie.writa.core.ui.TopBarTitle
import com.mowtiie.writa.feature.notes.list.SearchTopBar
import com.mowtiie.writa.feature.notes.ui.NoteListMargin
import com.mowtiie.writa.feature.notes.ui.RevealAction
import com.mowtiie.writa.feature.notes.ui.SwipeToReveal
import com.mowtiie.writa.feature.notes.ui.noteListItemColors

/** Where the Tags screen can lead. */
class TagsNavigation(
    val onOpenTag: (String) -> Unit = {},
    val onOpenDrawer: () -> Unit = {},
)

/**
 * What the user can do on the Tags screen. Renaming and deleting change every note with the tag; each answers false
 * if the change could not be written.
 */
class TagsActions(
    val rename: suspend (from: String, to: String) -> Boolean = { _, _ -> true },
    val delete: suspend (tag: String) -> Boolean = { true },
    val onSearchOpen: () -> Unit = {},
    val onSearchChange: (String) -> Unit = {},
    val onSearchClose: () -> Unit = {},
    val onFilterToggle: (TagFilter) -> Unit = {},
    val onSortSelected: (TagSort) -> Unit = {},
)

@Composable
fun TagsDestination(
    navigation: TagsNavigation,
    viewModel: TagsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions =
        remember(viewModel) {
            TagsActions(
                rename = viewModel::rename,
                delete = viewModel::delete,
                onSearchOpen = viewModel::onSearchOpen,
                onSearchChange = viewModel::onSearchChange,
                onSearchClose = viewModel::onSearchClose,
                onFilterToggle = viewModel::onFilterToggle,
                onSortSelected = viewModel::onSortSelected,
            )
        }
    TagsScreen(state, actions, navigation)
}

/**
 * Every tag, each with how many notes have it, to search, filter by where its notes are, and sort. Tapping a tag
 * shows its notes; swiping it towards its start reveals Rename and Delete, as swiping a note does, and screen readers
 * get them as the tag's custom actions.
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
    var showSort by rememberSaveable { mutableStateOf(false) }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Column {
                if (state.isSearchOpen) {
                    SearchTopBar(
                        search = state.search,
                        onChange = actions.onSearchChange,
                        onClose = actions.onSearchClose,
                        scrollBehavior = scrollBehavior,
                        hint = stringResource(R.string.tags_search_hint),
                    )
                } else {
                    TopAppBar(
                        title = { TopBarTitle(stringResource(R.string.tags_title)) },
                        navigationIcon = { DrawerButton(navigation.onOpenDrawer) },
                        actions = {
                            IconButton(onClick = actions.onSearchOpen) {
                                Icon(
                                    painterResource(R.drawable.ic_search),
                                    contentDescription = stringResource(R.string.notes_menu_search),
                                )
                            }
                            IconButton(onClick = { showSort = true }) {
                                Icon(
                                    painterResource(R.drawable.ic_sort),
                                    contentDescription = stringResource(R.string.notes_menu_sort),
                                )
                            }
                        },
                        scrollBehavior = scrollBehavior,
                    )
                }
                // Nothing to narrow without tags.
                if (state.allTags.isNotEmpty()) FilterBar(state.filter, actions.onFilterToggle)
            }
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
            state.empty?.let { EmptyTags(it) }
        }
    }

    if (showSort) {
        SortDialog(current = state.sort, onSelected = actions.onSortSelected, onDismiss = { showSort = false })
    }
    renaming?.let { tag ->
        RenameTagDialog(
            tag = tag,
            existing = state.allTags,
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

/** The filter chips: one at a time, and tapping the one that is on turns it off. */
@Composable
private fun FilterBar(
    selected: TagFilter?,
    onToggle: (TagFilter) -> Unit,
) {
    val description = stringResource(R.string.tags_filter)
    LazyRow(
        contentPadding = PaddingValues(horizontal = NoteListMargin),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().selectableGroup().semantics { contentDescription = description },
    ) {
        items(TagFilter.entries) { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onToggle(filter) },
                label = { Text(stringResource(filterLabel(filter))) },
            )
        }
    }
}

private fun filterLabel(filter: TagFilter): Int =
    when (filter) {
        TagFilter.IN_NOTES -> R.string.tags_filter_in_notes
        TagFilter.ARCHIVED -> R.string.tags_filter_archived
        TagFilter.TRASHED_ONLY -> R.string.tags_filter_trashed
    }

@Composable
private fun SortDialog(
    current: TagSort,
    onSelected: (TagSort) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tags_sort_title)) },
        text = {
            DialogContent(Modifier.selectableGroup()) {
                for (sort in TagSort.entries) {
                    ChoiceRow(
                        label = stringResource(sortLabel(sort)),
                        selected = sort == current,
                        onClick = {
                            onSelected(sort)
                            onDismiss()
                        },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.notes_confirm_cancel)) } },
    )
}

private fun sortLabel(sort: TagSort): Int =
    when (sort) {
        TagSort.MOST_USED -> R.string.tags_sort_most_used
        TagSort.NAME_AZ -> R.string.tags_sort_name_az
        TagSort.NAME_ZA -> R.string.tags_sort_name_za
        TagSort.LEAST_USED -> R.string.tags_sort_least_used
    }

@Composable
private fun EmptyTags(reason: TagsEmpty) {
    val text =
        when (reason) {
            TagsEmpty.NoTags -> {
                stringResource(R.string.tags_empty)
            }

            is TagsEmpty.NoMatchForSearch -> {
                stringResource(R.string.tags_empty_search, reason.search)
            }

            is TagsEmpty.NoMatchForFilter -> {
                stringResource(
                    when (reason.filter) {
                        TagFilter.IN_NOTES -> R.string.tags_empty_in_notes
                        TagFilter.ARCHIVED -> R.string.tags_empty_archived
                        TagFilter.TRASHED_ONLY -> R.string.tags_empty_trashed
                    },
                )
            }
        }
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
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}

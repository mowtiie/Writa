package com.mowtiie.writa.feature.tags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.ChoiceRow
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.core.ui.DrawerButton
import com.mowtiie.writa.core.ui.LocalShortcuts
import com.mowtiie.writa.core.ui.OnShortcut
import com.mowtiie.writa.core.ui.ReadableColumn
import com.mowtiie.writa.core.ui.RightClickItem
import com.mowtiie.writa.core.ui.RightClickMenu
import com.mowtiie.writa.core.ui.Shortcut
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.TopBarTitle
import com.mowtiie.writa.core.ui.paneColor
import com.mowtiie.writa.feature.editor.LocalDesktopEditor
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.feature.notes.list.DesktopListHeader
import com.mowtiie.writa.feature.notes.list.SearchTopBar
import com.mowtiie.writa.feature.notes.ui.NoteListMargin
import com.mowtiie.writa.feature.notes.ui.RevealAction
import com.mowtiie.writa.feature.notes.ui.SwipeToReveal
import com.mowtiie.writa.feature.notes.ui.noteListItemColors
import com.mowtiie.writa.feature.notes.ui.openNoteListItemColors
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.drawer_item_with_count
import com.mowtiie.writa.shared.generated.resources.ic_delete
import com.mowtiie.writa.shared.generated.resources.ic_edit
import com.mowtiie.writa.shared.generated.resources.ic_label
import com.mowtiie.writa.shared.generated.resources.ic_new_label
import com.mowtiie.writa.shared.generated.resources.ic_search
import com.mowtiie.writa.shared.generated.resources.ic_sort
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.notes_menu_search
import com.mowtiie.writa.shared.generated.resources.notes_menu_sort
import com.mowtiie.writa.shared.generated.resources.tag_delete
import com.mowtiie.writa.shared.generated.resources.tag_new
import com.mowtiie.writa.shared.generated.resources.tag_rename
import com.mowtiie.writa.shared.generated.resources.tags_archived
import com.mowtiie.writa.shared.generated.resources.tags_empty
import com.mowtiie.writa.shared.generated.resources.tags_empty_search
import com.mowtiie.writa.shared.generated.resources.tags_search_hint
import com.mowtiie.writa.shared.generated.resources.tags_sort_least_used
import com.mowtiie.writa.shared.generated.resources.tags_sort_most_used
import com.mowtiie.writa.shared.generated.resources.tags_sort_name_az
import com.mowtiie.writa.shared.generated.resources.tags_sort_name_za
import com.mowtiie.writa.shared.generated.resources.tags_sort_title
import com.mowtiie.writa.shared.generated.resources.tags_title
import com.mowtiie.writa.shared.generated.resources.tags_trashed
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Where the Tags screen can lead. */
class TagsNavigation(
    val onOpenTag: (String) -> Unit = {},
    val onOpenDrawer: () -> Unit = {},
    /** The desktop's Tags page: Notes showing only [tag]'s notes, with a note open when given. */
    val onShowInNotes: (tag: String, noteId: Long?) -> Unit = { _, _ -> },
    /** Starts a note with a new tag (tags live on notes). */
    val onNewTagNote: (String) -> Unit = {},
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
    val onSortSelected: (TagSort) -> Unit = {},
)

@Composable
fun TagsDestination(
    navigation: TagsNavigation,
    viewModel: TagsViewModel =
        appViewModel { app ->
            TagsViewModel(createSavedStateHandle(), app.noteRepository, app.settingsStore)
        },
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
                onSortSelected = viewModel::onSortSelected,
            )
        }
    // The desktop's: the tags beside the one picked, its notes and its rename in place.
    if (LocalDesktopEditor.current) {
        val selection by viewModel.selection.collectAsStateWithLifecycle()
        TagsWithDetail(state, actions, navigation, selection, viewModel::onSelect)
    } else {
        TagsScreen(state, actions, navigation)
    }
}

/**
 * Every tag, each with how many notes have it and where those are, to search and sort. Tapping a tag
 * shows its notes; swiping it towards its start reveals Rename and Delete, as swiping a note does, and screen readers
 * get them as the tag's custom actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagsScreen(
    state: TagsUiState,
    actions: TagsActions,
    navigation: TagsNavigation,
    /** The tag shown beside the list (the desktop's), marked in it. */
    selectedTag: String? = null,
    /** Renames in place beside the list (the desktop's) instead of in a dialog. */
    onRenameInPlace: ((String) -> Unit)? = null,
) {
    // At most one tag is swiped open.
    var openTag by remember { mutableStateOf<String?>(null) }
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    var showSort by rememberSaveable { mutableStateOf(false) }
    var naming by rememberSaveable { mutableStateOf(false) }
    // The desktop has New tag in the bar, beside search and sort; the phone, as a floating button.
    val desktop = LocalShortcuts.current != null
    // Ctrl+F: into the search field (the desktop's; the field itself answers once the search is open).
    OnShortcut(Shortcut.Search, enabled = !state.isSearchOpen) { actions.onSearchOpen() }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    ReadableColumn {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                Column {
                    if (desktop) {
                        // As Notes, Archive and Trash: the title, sort and New tag, the search field under them.
                        DesktopListHeader(
                            title = stringResource(Res.string.tags_title),
                            navigationIcon = { DrawerButton(navigation.onOpenDrawer) },
                            search = state.search,
                            searchOpen = state.isSearchOpen,
                            onSearchOpen = actions.onSearchOpen,
                            onSearchChange = actions.onSearchChange,
                            onSearchClose = actions.onSearchClose,
                            onSort = { showSort = true },
                            hint = stringResource(Res.string.tags_search_hint),
                            actions = {
                                val newTag = stringResource(Res.string.tag_new)
                                TooltipIconButton(label = newTag, onClick = { naming = true }) {
                                    Icon(painterResource(Res.drawable.ic_new_label), contentDescription = newTag)
                                }
                            },
                        )
                    } else if (state.isSearchOpen) {
                        SearchTopBar(
                            search = state.search,
                            onChange = actions.onSearchChange,
                            onClose = actions.onSearchClose,
                            scrollBehavior = scrollBehavior,
                            hint = stringResource(Res.string.tags_search_hint),
                        )
                    } else {
                        TopAppBar(
                            title = { TopBarTitle(stringResource(Res.string.tags_title)) },
                            navigationIcon = { DrawerButton(navigation.onOpenDrawer) },
                            actions = {
                                val search = stringResource(Res.string.notes_menu_search)
                                TooltipIconButton(label = search, onClick = actions.onSearchOpen) {
                                    Icon(painterResource(Res.drawable.ic_search), contentDescription = search)
                                }
                                val sort = stringResource(Res.string.notes_menu_sort)
                                TooltipIconButton(label = sort, onClick = { showSort = true }) {
                                    Icon(painterResource(Res.drawable.ic_sort), contentDescription = sort)
                                }
                            },
                            scrollBehavior = scrollBehavior,
                        )
                    }
                }
            },
            floatingActionButton = {
                if (!desktop) {
                    FloatingActionButton(onClick = { naming = true }) {
                        Icon(
                            painterResource(Res.drawable.ic_new_label),
                            contentDescription = stringResource(Res.string.tag_new),
                        )
                    }
                }
            },
            containerColor = paneColor(),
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
                            selected = selectedTag?.let { Tags.key(it) == Tags.key(tag.name) } == true,
                            onRename = {
                                openTag = null
                                if (onRenameInPlace != null) onRenameInPlace(tag.name) else renaming = tag.name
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
    if (naming) {
        NewTagDialog(
            existing = state.allTags,
            onCreate = navigation.onNewTagNote,
            onDismiss = { naming = false },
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
    selected: Boolean = false,
) {
    val rename = stringResource(Res.string.tag_rename)
    val delete = stringResource(Res.string.tag_delete)
    val where = whereText(tag)
    val count = pluralStringResource(Res.plurals.drawer_item_with_count, tag.total, tag.name, tag.total)
    val description = if (where == null) count else "$count, $where"
    val menu =
        listOf(
            RightClickItem(rename, Res.drawable.ic_edit, onClick = onRename),
            RightClickItem(delete, Res.drawable.ic_delete, onClick = onDelete),
        )
    RightClickMenu(menu) {
        SwipeToReveal(
            actions = listOf(RevealAction(rename, Res.drawable.ic_edit, onRename)),
            primary = RevealAction(delete, Res.drawable.ic_delete, onDelete),
            closeRequested = closeRequested,
            onOpened = onOpened,
            inPlace = true,
        ) { moved, close ->
            SegmentedListItem(
                onClick = { if (moved) close() else onOpen() },
                // While swiped, the tag is rounded all round, as a swiped note is.
                shapes = if (moved) ListItemDefaults.shapes(shape = MaterialTheme.shapes.large) else shapes,
                colors = if (selected) openNoteListItemColors() else noteListItemColors(),
                leadingContent = { Icon(painterResource(Res.drawable.ic_label), contentDescription = null) },
                supportingContent = where?.let { { Text(it) } },
                trailingContent = { Text(tag.total.toString(), style = MaterialTheme.typography.labelLarge) },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        // F2 renames and Delete deletes the focused tag (a hardware keyboard's).
                        .onKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                            when (event.key) {
                                Key.F2 -> onRename()
                                Key.Delete -> onDelete()
                                else -> return@onKeyEvent false
                            }
                            true
                        }.semantics {
                            if (selected) this.selected = true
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
}

/** "2 archived · 1 in the trash", or null when every note with the tag is in the list. */
@Composable
internal fun whereText(tag: TagSummary): String? {
    val parts =
        listOfNotNull(
            tag.archived.takeIf { it > 0 }?.let { stringResource(Res.string.tags_archived, it) },
            tag.trashed.takeIf { it > 0 }?.let { stringResource(Res.string.tags_trashed, it) },
        )
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

@Composable
private fun SortDialog(
    current: TagSort,
    onSelected: (TagSort) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.tags_sort_title)) },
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
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.notes_confirm_cancel)) } },
    )
}

private fun sortLabel(sort: TagSort): StringResource =
    when (sort) {
        TagSort.MOST_USED -> Res.string.tags_sort_most_used
        TagSort.NAME_AZ -> Res.string.tags_sort_name_az
        TagSort.NAME_ZA -> Res.string.tags_sort_name_za
        TagSort.LEAST_USED -> Res.string.tags_sort_least_used
    }

@Composable
private fun EmptyTags(reason: TagsEmpty) {
    val text =
        when (reason) {
            TagsEmpty.NoTags -> {
                stringResource(Res.string.tags_empty)
            }

            is TagsEmpty.NoMatchForSearch -> {
                stringResource(Res.string.tags_empty_search, reason.search)
            }
        }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(36.dp),
    ) {
        Icon(
            painterResource(Res.drawable.ic_label),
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

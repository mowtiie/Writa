package com.mowtiie.writa.feature.notebooks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.DrawerButton
import com.mowtiie.writa.core.ui.EmptyIcon
import com.mowtiie.writa.core.ui.LargeTopBar
import com.mowtiie.writa.core.ui.LocalDisplayPrefs
import com.mowtiie.writa.core.ui.LocalShortcuts
import com.mowtiie.writa.core.ui.OnShortcut
import com.mowtiie.writa.core.ui.ReadableColumn
import com.mowtiie.writa.core.ui.Shortcut
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.movingItem
import com.mowtiie.writa.core.ui.paneColor
import com.mowtiie.writa.core.ui.theme.notebookColor
import com.mowtiie.writa.feature.notes.list.DesktopListHeader
import com.mowtiie.writa.feature.notes.list.SearchTopBar
import com.mowtiie.writa.feature.notes.ui.NoteListMargin
import com.mowtiie.writa.feature.notes.ui.SortMenuButton
import com.mowtiie.writa.navigation.LocalNotebookDrag
import com.mowtiie.writa.navigation.NotebookAction
import com.mowtiie.writa.navigation.NotebookNavState
import com.mowtiie.writa.navigation.NotebookTreeRow
import com.mowtiie.writa.navigation.TopLevelDropStrip
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_new_notebook
import com.mowtiie.writa.shared.generated.resources.ic_notebook
import com.mowtiie.writa.shared.generated.resources.ic_search
import com.mowtiie.writa.shared.generated.resources.notebook_new
import com.mowtiie.writa.shared.generated.resources.notebook_notes
import com.mowtiie.writa.shared.generated.resources.notebook_search
import com.mowtiie.writa.shared.generated.resources.notebooks_empty
import com.mowtiie.writa.shared.generated.resources.notebooks_empty_search
import com.mowtiie.writa.shared.generated.resources.notebooks_sort_most_notes
import com.mowtiie.writa.shared.generated.resources.notebooks_sort_name
import com.mowtiie.writa.shared.generated.resources.notebooks_title
import com.mowtiie.writa.shared.generated.resources.notes_menu_search
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Where the Notebooks screen can lead. */
class NotebooksNavigation(
    /** Shows a notebook's own notes. */
    val onOpenNotebook: (String) -> Unit = {},
    val onOpenDrawer: () -> Unit = {},
    /** Asks for a new top-level notebook. */
    val onNew: () -> Unit = {},
    /** Asks for something to be done with a notebook: pinning, renaming, moving, deleting, a notebook inside it. */
    val onAction: (id: String, action: NotebookAction) -> Unit = { _, _ -> },
)

/**
 * The notebooks as a tree you open and close in place, each with how many notes it holds (the notebooks inside it
 * included), to search and sort; pinned ones come first in their level. Tapping a notebook shows its own notes; its
 * menu (a right-click, or a long press) has the rest. The desktop has New notebook in the bar beside sort and a
 * search field under it, as the Tags screen does; the phone has a floating button and a search in the bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotebooksScreen(
    state: NotebookNavState,
    navigation: NotebooksNavigation,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val desktop = LocalShortcuts.current != null
    // Ctrl+F: into the search field (the desktop's; the field itself answers once the search is open).
    OnShortcut(Shortcut.Search, enabled = !searchOpen) { searchOpen = true }
    val query = search.trim()
    val matches =
        remember(state.all, query) { if (query.isEmpty()) emptyList() else NotebookFinder.find(state.all, query) }
    val newNotebook = stringResource(Res.string.notebook_new)
    val hint = stringResource(Res.string.notebook_search)
    val closeSearch = {
        searchOpen = false
        search = ""
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    // The large title folds as the list scrolls; search and selection keep the pinned bar's behaviour.
    val largeScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val largeShown = !desktop && !searchOpen
    ReadableColumn {
        Scaffold(
            modifier = Modifier.nestedScroll((if (largeShown) largeScroll else scrollBehavior).nestedScrollConnection),
            topBar = {
                if (desktop) {
                    // As Notes, Archive, Trash and Tags: the title, sort and New notebook, the search field under them.
                    DesktopListHeader(
                        title = stringResource(Res.string.notebooks_title),
                        navigationIcon = { DrawerButton(navigation.onOpenDrawer) },
                        search = search,
                        searchOpen = searchOpen,
                        onSearchOpen = { searchOpen = true },
                        onSearchChange = { search = it },
                        onSearchClose = closeSearch,
                        sort = { SortMenuButton(NotebookSort.entries, state.sort, ::sortLabel, state.onSort) },
                        hint = hint,
                        actions = {
                            TooltipIconButton(label = newNotebook, onClick = navigation.onNew) {
                                Icon(painterResource(Res.drawable.ic_new_notebook), contentDescription = newNotebook)
                            }
                        },
                    )
                } else if (searchOpen) {
                    SearchTopBar(
                        search = search,
                        onChange = { search = it },
                        onClose = closeSearch,
                        scrollBehavior = scrollBehavior,
                        hint = hint,
                    )
                } else {
                    LargeTopBar(
                        title = stringResource(Res.string.notebooks_title),
                        navigationIcon = { DrawerButton(navigation.onOpenDrawer) },
                        actions = {
                            val searchLabel = stringResource(Res.string.notes_menu_search)
                            TooltipIconButton(label = searchLabel, onClick = { searchOpen = true }) {
                                Icon(painterResource(Res.drawable.ic_search), contentDescription = searchLabel)
                            }
                            SortMenuButton(NotebookSort.entries, state.sort, ::sortLabel, state.onSort)
                        },
                        scrollBehavior = largeScroll,
                    )
                }
            },
            floatingActionButton = {
                if (!desktop) {
                    FloatingActionButton(onClick = navigation.onNew) {
                        Icon(painterResource(Res.drawable.ic_new_notebook), contentDescription = newNotebook)
                    }
                }
            },
            containerColor = paneColor(),
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                LazyColumn(
                    contentPadding =
                        PaddingValues(start = NoteListMargin, end = NoteListMargin, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (query.isEmpty()) {
                        items(state.rows, key = { it.id }) { node ->
                            Box(movingItem()) {
                                NotebookTreeRow(
                                    node = node,
                                    onOpen = { navigation.onOpenNotebook(node.id) },
                                    onToggle = { open -> state.onToggle(node.id, open) },
                                    onAction = { action -> navigation.onAction(node.id, action) },
                                )
                            }
                        }
                        // Shown while a notebook is dragged: dropped on it, the notebook goes to the top level.
                        item(key = "top-level-strip") { LocalNotebookDrag.current?.let { TopLevelDropStrip(it) } }
                    } else {
                        items(matches, key = { it.id }) { match ->
                            val total =
                                (state.counts[match.id] ?: 0) +
                                    NotebookTree.descendantIds(state.all, match.id).sumOf { state.counts[it] ?: 0 }
                            Box(movingItem()) {
                                NotebookMatchRow(
                                    match = match,
                                    count = total,
                                    onOpen = { navigation.onOpenNotebook(match.id) },
                                )
                            }
                        }
                    }
                }
                when {
                    query.isNotEmpty() && matches.isEmpty() -> {
                        EmptyNotebooks(stringResource(Res.string.notebooks_empty_search, query))
                    }

                    query.isEmpty() && state.rows.isEmpty() -> {
                        EmptyNotebooks(stringResource(Res.string.notebooks_empty))
                    }
                }
            }
        }
    }
}

/** A notebook a search found: its name, the path above it when it sits inside another, and how many notes it holds. */
@Composable
private fun NotebookMatchRow(
    match: NotebookMatch,
    count: Int,
    onOpen: () -> Unit,
) {
    val counts = LocalDisplayPrefs.current.counts
    val notes = pluralStringResource(Res.plurals.notebook_notes, count, count)
    val above = match.path.dropLast(1)
    ListItem(
        supportingContent =
            above.takeIf { it.isNotEmpty() }?.let { path ->
                { Text(path.joinToString(" › "), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
        leadingContent = {
            Icon(painterResource(Res.drawable.ic_notebook), contentDescription = null, tint = notebookColor())
        },
        trailingContent =
            if (counts) {
                { Text(count.toString(), style = MaterialTheme.typography.labelLarge) }
            } else {
                null
            },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier =
            Modifier
                .clip(MaterialTheme.shapes.large)
                .clickable(role = Role.Button, onClick = onOpen)
                .semantics {
                    contentDescription = listOfNotNull(match.pathText(), notes.takeIf { counts }).joinToString(", ")
                },
    ) {
        Text(match.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun sortLabel(sort: NotebookSort): StringResource =
    when (sort) {
        NotebookSort.NAME -> Res.string.notebooks_sort_name
        NotebookSort.MOST_NOTES -> Res.string.notebooks_sort_most_notes
    }

/** The folder above what there is to say, as the other lists' empty states have their drawer item's icon. */
@Composable
private fun EmptyNotebooks(text: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(36.dp),
    ) {
        EmptyIcon(Res.drawable.ic_notebook)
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

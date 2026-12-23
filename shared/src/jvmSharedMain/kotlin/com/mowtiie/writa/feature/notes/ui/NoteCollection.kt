package com.mowtiie.writa.feature.notes.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.BackHandler
import com.mowtiie.writa.core.ui.DrawerButton
import com.mowtiie.writa.core.ui.EmptyIcon
import com.mowtiie.writa.core.ui.FadeBetween
import com.mowtiie.writa.core.ui.LargeTopBar
import com.mowtiie.writa.core.ui.LocalDisplayPrefs
import com.mowtiie.writa.core.ui.LocalShortcuts
import com.mowtiie.writa.core.ui.OnShortcut
import com.mowtiie.writa.core.ui.ReadableColumn
import com.mowtiie.writa.core.ui.RightClickItem
import com.mowtiie.writa.core.ui.RightClickMenu
import com.mowtiie.writa.core.ui.Shortcut
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.movingItem
import com.mowtiie.writa.core.ui.paneColor
import com.mowtiie.writa.core.ui.rememberNoteTextActions
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.Sort
import com.mowtiie.writa.feature.notes.list.DesktopListHeader
import com.mowtiie.writa.feature.notes.list.NoteDates
import com.mowtiie.writa.feature.notes.list.SearchTopBar
import com.mowtiie.writa.feature.notes.list.sortLabel
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_label
import com.mowtiie.writa.shared.generated.resources.ic_notes
import com.mowtiie.writa.shared.generated.resources.ic_search
import com.mowtiie.writa.shared.generated.resources.ic_sort
import com.mowtiie.writa.shared.generated.resources.notes_action_copy
import com.mowtiie.writa.shared.generated.resources.notes_action_failed
import com.mowtiie.writa.shared.generated.resources.notes_action_share
import com.mowtiie.writa.shared.generated.resources.notes_action_tags
import com.mowtiie.writa.shared.generated.resources.notes_copied
import com.mowtiie.writa.shared.generated.resources.notes_menu_open
import com.mowtiie.writa.shared.generated.resources.notes_menu_search
import com.mowtiie.writa.shared.generated.resources.notes_menu_sort
import com.mowtiie.writa.shared.generated.resources.notes_select
import com.mowtiie.writa.shared.generated.resources.notes_select_all
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Something the user can do to notes, optionally after being asked to confirm. In a selection bar, an action with an
 * [icon] is a button and one without is in the ⋮ menu.
 */
internal class NoteAction(
    val label: String,
    val icon: DrawableResource? = null,
    val confirmation: Confirmation? = null,
    /** Running it leaves the selection as it is, as Select all does; any other action ends it. */
    val keepsSelection: Boolean = false,
    /** The action the Delete key runs on the selection (the desktop's). */
    val isDelete: Boolean = false,
    val run: () -> Unit,
)

internal class Confirmation(
    val title: String,
    val message: String,
)

/**
 * A screen that lists some of the notes, such as the archive or the trash. A long press selects a note; while any are
 * selected, a tap selects or unselects one and the top bar acts on all of them ([actionsFor] the selected notes),
 * with Select all, and with Share and Copy text for one note when [canShare]. Without a selection, a tap calls
 * [onOpen], or selects the note when there is none. Screen readers get each note's actions as custom actions.
 *
 * The selection is kept by note id, survives the process being killed, and only includes listed notes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoteCollection(
    title: String,
    emptyText: String,
    emptyIcon: DrawableResource,
    notes: List<Note>,
    isLoaded: Boolean,
    actionFailed: Boolean,
    onMessageShown: () -> Unit,
    onOpenDrawer: () -> Unit,
    actionsFor: @Composable (List<Note>) -> List<NoteAction>,
    modifier: Modifier = Modifier,
    onOpen: ((Note) -> Unit)? = null,
    canShare: Boolean = false,
    topBarActions: @Composable RowScope.() -> Unit = {},
    /** The list's search and sort, as Notes has them; none when null. */
    search: NoteSearchState? = null,
    searchActions: NoteSearchActions = NoteSearchActions(),
    /** The list's tag filter; none when null. */
    tagFilter: TagFilterState? = null,
    tagFilterActions: TagFilterActions = TagFilterActions(),
    /** "Tags…" in the menus and the selection bar; none when null (the trash's notes are not changed). */
    tagging: NoteTagging? = null,
) {
    // The notes (by id) "Tags…" was asked for; null while its dialog is closed.
    var taggingIds by rememberSaveable { mutableStateOf<List<Long>?>(null) }
    val tagsLabel = stringResource(Res.string.notes_action_tags)
    val tagsAction: (List<Note>) -> NoteAction? = { chosen ->
        tagging?.let { NoteAction(tagsLabel, Res.drawable.ic_label) { taggingIds = chosen.map { it.id } } }
    }
    val snackbarHost = remember { SnackbarHostState() }
    val failedText = stringResource(Res.string.notes_action_failed)
    LaunchedEffect(actionFailed) {
        if (actionFailed) {
            snackbarHost.showSnackbar(failedText)
            onMessageShown()
        }
    }

    var selection by rememberSaveable(saver = SelectionSaver) { mutableStateOf(emptySet()) }
    val selected = notes.filter { it.id in selection }
    val selecting = selected.isNotEmpty()
    BackHandler(enabled = selecting) { selection = emptySet() }
    var anchor by remember { mutableStateOf<Long?>(null) }
    val select: (Note, ClickSelect) -> Unit = { note, how ->
        val current = selected.mapTo(LinkedHashSet()) { it.id }
        selection =
            if (how == ClickSelect.Range) {
                rangeSelection(notes.map { it.id }, current, anchor, note.id)
            } else if (note.id in current) {
                current - note.id
            } else {
                current + note.id
            }
        anchor = note.id
    }

    var confirming by remember { mutableStateOf<NoteAction?>(null) }
    // An action ends the selection; one that asks first keeps it until the user confirms.
    val request: (NoteAction) -> Unit = { action ->
        when {
            action.confirmation != null -> {
                confirming = action
            }

            action.keepsSelection -> {
                action.run()
            }

            else -> {
                selection = emptySet()
                action.run()
            }
        }
    }
    // The desktop's keys: Ctrl+A, Delete (the list's own delete, asked about as from the bar) and Esc.
    val deleteAction = if (selecting) actionsFor(selected).firstOrNull { it.isDelete } else null
    OnShortcut(Shortcut.SelectAll, enabled = notes.isNotEmpty()) { selection = notes.mapTo(LinkedHashSet()) { it.id } }
    OnShortcut(Shortcut.Delete, enabled = deleteAction != null) { deleteAction?.let(request) }
    OnShortcut(Shortcut.Close, enabled = selecting) { selection = emptySet() }
    // Ctrl+F opens the search and Esc closes it, as on the notes list.
    val searchOpen = search?.isSearchOpen == true
    OnShortcut(Shortcut.Search, enabled = search != null && !searchOpen && !selecting) { searchActions.onOpen() }
    OnShortcut(Shortcut.Close, enabled = searchOpen && !selecting) { searchActions.onClose() }
    val desktop = LocalShortcuts.current != null

    val dates = remember { NoteDates() }
    val openLabel = stringResource(Res.string.notes_menu_open)
    val noteText = rememberNoteTextActions()
    val scope = rememberCoroutineScope()
    val copied = stringResource(Res.string.notes_copied)

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    // The large title folds as the list scrolls; search and selection keep the pinned bar's behaviour.
    val largeScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val largeShown = !desktop && !selecting && !searchOpen
    ReadableColumn {
        Scaffold(
            modifier = modifier.nestedScroll((if (largeShown) largeScroll else scrollBehavior).nestedScrollConnection),
            topBar = {
                Column {
                    FadeBetween(selected, key = { it.isNotEmpty() }) { picked ->
                        if (picked.isNotEmpty()) {
                            val single = picked.singleOrNull()
                            val actions =
                                actionsFor(picked) +
                                    listOfNotNull(tagsAction(picked)) +
                                    buildList {
                                        if (canShare && noteText.canShare && single != null) {
                                            add(
                                                NoteAction(
                                                    stringResource(Res.string.notes_action_share),
                                                ) { noteText.share(single) },
                                            )
                                            add(
                                                NoteAction(stringResource(Res.string.notes_action_copy)) {
                                                    if (noteText.copy(single)) {
                                                        scope.launch { snackbarHost.showSnackbar(copied) }
                                                    }
                                                },
                                            )
                                        }
                                        if (picked.size < notes.size) {
                                            add(
                                                NoteAction(
                                                    stringResource(Res.string.notes_select_all),
                                                    keepsSelection = true,
                                                ) {
                                                    selection = notes.mapTo(LinkedHashSet()) { it.id }
                                                },
                                            )
                                        }
                                    }
                            SelectionTopBar(
                                count = picked.size,
                                actions = actions,
                                onAction = request,
                                onClose = { selection = emptySet() },
                                scrollBehavior = scrollBehavior,
                            )
                        } else if (search != null && desktop) {
                            // The desktop's search is typed in the header's field, not a bar of its own.
                            DesktopListHeader(
                                title = title,
                                navigationIcon = { DrawerButton(onOpenDrawer) },
                                search = search.search,
                                searchOpen = search.isSearchOpen,
                                onSearchOpen = searchActions.onOpen,
                                onSearchChange = searchActions.onChange,
                                onSearchClose = searchActions.onClose,
                                sort = {
                                    if (search != null) {
                                        SortMenuButton(
                                            Sort.entries,
                                            search.sort,
                                            ::sortLabel,
                                            searchActions.onSortSelected,
                                        )
                                    }
                                },
                                actions = topBarActions,
                            )
                        } else if (search != null && search.isSearchOpen) {
                            SearchTopBar(search.search, searchActions.onChange, searchActions.onClose, scrollBehavior)
                        } else {
                            LargeTopBar(
                                title = title,
                                navigationIcon = { DrawerButton(onOpenDrawer) },
                                actions = {
                                    if (search != null) {
                                        val searchLabel = stringResource(Res.string.notes_menu_search)
                                        TooltipIconButton(label = searchLabel, onClick = searchActions.onOpen) {
                                            Icon(
                                                painterResource(Res.drawable.ic_search),
                                                contentDescription = searchLabel,
                                            )
                                        }
                                        SortMenuButton(
                                            Sort.entries,
                                            search.sort,
                                            ::sortLabel,
                                            searchActions.onSortSelected,
                                        )
                                    }
                                    topBarActions()
                                },
                                scrollBehavior = largeScroll,
                            )
                        }
                    }
                    // The tag filter, under the search.
                    val filterRow = LocalDisplayPrefs.current.tagFilter || tagFilter?.isActive == true
                    if (!selecting && tagFilter != null && filterRow) {
                        TagFilterRow(tagFilter, tagFilterActions, Modifier.padding(bottom = 8.dp))
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHost) },
            containerColor = paneColor(),
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                LazyColumn(
                    contentPadding =
                        PaddingValues(start = NoteListMargin, end = NoteListMargin, top = 8.dp, bottom = 16.dp),
                    // One segmented group, as on the notes list.
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(notes, key = { _, note -> note.id }) { index, note ->
                        val actions = actionsFor(listOf(note))
                        val clickKeys = rememberClickKeys()
                        val menu =
                            listOfNotNull(
                                onOpen?.let { open ->
                                    RightClickItem(openLabel, Res.drawable.ic_notes, shortcut = "Enter") { open(note) }
                                },
                            ) +
                                (actions + listOfNotNull(tagsAction(listOf(note)))).map { action ->
                                    RightClickItem(action.label, action.icon) { request(action) }
                                }
                        Box(movingItem()) {
                            RightClickMenu(menu) {
                                NoteListItem(
                                    note = note,
                                    dates = dates,
                                    shapes = ListItemDefaults.segmentedShapes(index = index, count = notes.size),
                                    onClick = {
                                        when (val how = clickKeys?.take()) {
                                            ClickSelect.Toggle, ClickSelect.Range -> {
                                                select(note, how)
                                            }

                                            else -> {
                                                if (selecting ||
                                                    onOpen == null
                                                ) {
                                                    select(note, ClickSelect.Toggle)
                                                } else {
                                                    onOpen(note)
                                                }
                                            }
                                        }
                                    },
                                    onLongClick = { select(note, ClickSelect.Toggle) },
                                    onLongClickLabel = stringResource(Res.string.notes_select),
                                    selected = if (selecting) note.id in selection else null,
                                    modifier =
                                        Modifier
                                            .then(clickKeys?.modifier() ?: Modifier)
                                            .semantics {
                                                customActions =
                                                    actions.map { action ->
                                                        CustomAccessibilityAction(action.label) {
                                                            request(action)
                                                            true
                                                        }
                                                    }
                                            },
                                )
                            }
                        }
                    }
                }
                if (isLoaded && notes.isEmpty()) EmptyLabel(emptyText, emptyIcon)
            }
        }
    }

    confirming?.let { action ->
        action.confirmation?.let { confirmation ->
            ConfirmDialog(
                title = confirmation.title,
                message = confirmation.message,
                confirmLabel = action.label,
                onConfirm = {
                    confirming = null
                    selection = emptySet()
                    action.run()
                },
                onDismiss = { confirming = null },
            )
        }
    }
    val taggingNotes = taggingIds?.let { ids -> notes.filter { it.id in ids } }
    if (tagging != null && taggingNotes != null) {
        if (taggingNotes.isEmpty()) {
            taggingIds = null
        } else {
            TagNotesDialog(taggingNotes, tagging, onDismiss = { taggingIds = null })
        }
    }
}

private val SelectionSaver =
    Saver<MutableState<Set<Long>>, LongArray>(
        save = { it.value.toLongArray() },
        restore = { mutableStateOf(it.toSet()) },
    )

@Composable
private fun EmptyLabel(
    text: String,
    icon: DrawableResource,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(36.dp),
    ) {
        EmptyIcon(icon)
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

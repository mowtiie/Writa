package com.mowtiie.writa.feature.notes.list

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.core.ui.AlertDialog
import com.mowtiie.writa.core.ui.BackHandler
import com.mowtiie.writa.core.ui.ChoiceRow
import com.mowtiie.writa.core.ui.DialogContent
import com.mowtiie.writa.core.ui.DrawerButton
import com.mowtiie.writa.core.ui.EmptyIcon
import com.mowtiie.writa.core.ui.FadeBetween
import com.mowtiie.writa.core.ui.FilledTonalButton
import com.mowtiie.writa.core.ui.IconButton
import com.mowtiie.writa.core.ui.Loading
import com.mowtiie.writa.core.ui.LocalDisplayPrefs
import com.mowtiie.writa.core.ui.LocalDrawerAlwaysShown
import com.mowtiie.writa.core.ui.LocalShortcuts
import com.mowtiie.writa.core.ui.MenuEntry
import com.mowtiie.writa.core.ui.OnShortcut
import com.mowtiie.writa.core.ui.PullToSync
import com.mowtiie.writa.core.ui.ReadableColumn
import com.mowtiie.writa.core.ui.RightClickItem
import com.mowtiie.writa.core.ui.RightClickMenu
import com.mowtiie.writa.core.ui.ScrollToTopWhenFirstItemChanges
import com.mowtiie.writa.core.ui.Shortcut
import com.mowtiie.writa.core.ui.TextButton
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.TopBarTitle
import com.mowtiie.writa.core.ui.WithoutPersonalizedLearning
import com.mowtiie.writa.core.ui.WritaMenu
import com.mowtiie.writa.core.ui.columnTopBarColors
import com.mowtiie.writa.core.ui.menuItemIcon
import com.mowtiie.writa.core.ui.movingItem
import com.mowtiie.writa.core.ui.paneColor
import com.mowtiie.writa.core.ui.rememberNoteTextActions
import com.mowtiie.writa.core.ui.submitOnHardwareEnter
import com.mowtiie.writa.core.ui.syncAction
import com.mowtiie.writa.core.ui.theme.NotebookMark
import com.mowtiie.writa.feature.notebooks.NewNotebook
import com.mowtiie.writa.feature.notebooks.NotebookPickerDialog
import com.mowtiie.writa.feature.notebooks.NotebookTree
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.RefreshFailure
import com.mowtiie.writa.feature.notes.Sort
import com.mowtiie.writa.feature.notes.SyncState
import com.mowtiie.writa.feature.notes.ui.ClickSelect
import com.mowtiie.writa.feature.notes.ui.ConfirmDialog
import com.mowtiie.writa.feature.notes.ui.NoteAction
import com.mowtiie.writa.feature.notes.ui.NoteListItem
import com.mowtiie.writa.feature.notes.ui.NoteListMargin
import com.mowtiie.writa.feature.notes.ui.NoteTagging
import com.mowtiie.writa.feature.notes.ui.RevealAction
import com.mowtiie.writa.feature.notes.ui.SelectionTopBar
import com.mowtiie.writa.feature.notes.ui.SortMenuButton
import com.mowtiie.writa.feature.notes.ui.SwipeToReveal
import com.mowtiie.writa.feature.notes.ui.TagFilterActions
import com.mowtiie.writa.feature.notes.ui.TagFilterRow
import com.mowtiie.writa.feature.notes.ui.TagNotesDialog
import com.mowtiie.writa.feature.notes.ui.rememberClickKeys
import com.mowtiie.writa.navigation.DragItem
import com.mowtiie.writa.navigation.LocalNotebookDrag
import com.mowtiie.writa.navigation.NotebookAction
import com.mowtiie.writa.navigation.draggableToNotebook
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_archive
import com.mowtiie.writa.shared.generated.resources.ic_arrow_back
import com.mowtiie.writa.shared.generated.resources.ic_chevron_right
import com.mowtiie.writa.shared.generated.resources.ic_close
import com.mowtiie.writa.shared.generated.resources.ic_copy
import com.mowtiie.writa.shared.generated.resources.ic_delete
import com.mowtiie.writa.shared.generated.resources.ic_edit
import com.mowtiie.writa.shared.generated.resources.ic_edit_square
import com.mowtiie.writa.shared.generated.resources.ic_label
import com.mowtiie.writa.shared.generated.resources.ic_more_vert
import com.mowtiie.writa.shared.generated.resources.ic_notebook
import com.mowtiie.writa.shared.generated.resources.ic_notes
import com.mowtiie.writa.shared.generated.resources.ic_offline
import com.mowtiie.writa.shared.generated.resources.ic_pin
import com.mowtiie.writa.shared.generated.resources.ic_pin_outline
import com.mowtiie.writa.shared.generated.resources.ic_plus
import com.mowtiie.writa.shared.generated.resources.ic_search
import com.mowtiie.writa.shared.generated.resources.ic_share
import com.mowtiie.writa.shared.generated.resources.ic_sort
import com.mowtiie.writa.shared.generated.resources.navigate_up
import com.mowtiie.writa.shared.generated.resources.notebook_delete
import com.mowtiie.writa.shared.generated.resources.notebook_empty_inside
import com.mowtiie.writa.shared.generated.resources.notebook_more
import com.mowtiie.writa.shared.generated.resources.notebook_move
import com.mowtiie.writa.shared.generated.resources.notebook_move_notebook
import com.mowtiie.writa.shared.generated.resources.notebook_move_title
import com.mowtiie.writa.shared.generated.resources.notebook_new_sub
import com.mowtiie.writa.shared.generated.resources.notebook_notes
import com.mowtiie.writa.shared.generated.resources.notebook_path_separator
import com.mowtiie.writa.shared.generated.resources.notebook_pin
import com.mowtiie.writa.shared.generated.resources.notebook_rename
import com.mowtiie.writa.shared.generated.resources.notebook_unpin
import com.mowtiie.writa.shared.generated.resources.notes_action_archive
import com.mowtiie.writa.shared.generated.resources.notes_action_copy
import com.mowtiie.writa.shared.generated.resources.notes_action_discard
import com.mowtiie.writa.shared.generated.resources.notes_action_failed
import com.mowtiie.writa.shared.generated.resources.notes_action_pin
import com.mowtiie.writa.shared.generated.resources.notes_action_retry
import com.mowtiie.writa.shared.generated.resources.notes_action_share
import com.mowtiie.writa.shared.generated.resources.notes_action_tags
import com.mowtiie.writa.shared.generated.resources.notes_action_trash
import com.mowtiie.writa.shared.generated.resources.notes_action_unpin
import com.mowtiie.writa.shared.generated.resources.notes_add_note
import com.mowtiie.writa.shared.generated.resources.notes_added_to_account
import com.mowtiie.writa.shared.generated.resources.notes_banner_offline
import com.mowtiie.writa.shared.generated.resources.notes_banner_other
import com.mowtiie.writa.shared.generated.resources.notes_banner_secure
import com.mowtiie.writa.shared.generated.resources.notes_banner_server
import com.mowtiie.writa.shared.generated.resources.notes_banner_unavailable
import com.mowtiie.writa.shared.generated.resources.notes_banner_unsent
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.notes_copied
import com.mowtiie.writa.shared.generated.resources.notes_discard_confirm_many
import com.mowtiie.writa.shared.generated.resources.notes_discard_confirm_message
import com.mowtiie.writa.shared.generated.resources.notes_discard_confirm_title
import com.mowtiie.writa.shared.generated.resources.notes_empty
import com.mowtiie.writa.shared.generated.resources.notes_empty_desktop
import com.mowtiie.writa.shared.generated.resources.notes_empty_offline
import com.mowtiie.writa.shared.generated.resources.notes_empty_search
import com.mowtiie.writa.shared.generated.resources.notes_empty_tag
import com.mowtiie.writa.shared.generated.resources.notes_empty_tags
import com.mowtiie.writa.shared.generated.resources.notes_loading
import com.mowtiie.writa.shared.generated.resources.notes_menu_archive_many
import com.mowtiie.writa.shared.generated.resources.notes_menu_copy_one_only
import com.mowtiie.writa.shared.generated.resources.notes_menu_open
import com.mowtiie.writa.shared.generated.resources.notes_menu_pin_many
import com.mowtiie.writa.shared.generated.resources.notes_menu_search
import com.mowtiie.writa.shared.generated.resources.notes_menu_sort
import com.mowtiie.writa.shared.generated.resources.notes_menu_trash_many
import com.mowtiie.writa.shared.generated.resources.notes_retry
import com.mowtiie.writa.shared.generated.resources.notes_search_clear
import com.mowtiie.writa.shared.generated.resources.notes_search_close
import com.mowtiie.writa.shared.generated.resources.notes_search_hint
import com.mowtiie.writa.shared.generated.resources.notes_section_pinned
import com.mowtiie.writa.shared.generated.resources.notes_section_unpinned
import com.mowtiie.writa.shared.generated.resources.notes_select
import com.mowtiie.writa.shared.generated.resources.notes_select_all
import com.mowtiie.writa.shared.generated.resources.notes_selection_hint
import com.mowtiie.writa.shared.generated.resources.notes_sort_newest
import com.mowtiie.writa.shared.generated.resources.notes_sort_oldest
import com.mowtiie.writa.shared.generated.resources.notes_sort_title_az
import com.mowtiie.writa.shared.generated.resources.notes_sort_title_za
import com.mowtiie.writa.shared.generated.resources.notes_tag_title
import com.mowtiie.writa.shared.generated.resources.notes_title
import com.mowtiie.writa.shared.generated.resources.notes_trashed
import com.mowtiie.writa.shared.generated.resources.notes_undo
import com.mowtiie.writa.shared.generated.resources.settings_sync_now
import com.mowtiie.writa.shared.generated.resources.tag_delete
import com.mowtiie.writa.shared.generated.resources.tag_rename
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Where the list can take the user. */
class NotesNavigation(
    val onOpenNote: (Long) -> Unit = {},
    val onCreateNote: () -> Unit = {},
    /** The phone's New note menu: a note that starts as a checklist, and a notebook (inside the one in view). */
    val onCreateChecklist: () -> Unit = {},
    val onNewNotebook: () -> Unit = {},
    val onOpenDrawer: () -> Unit = {},
    /** Leaves a tag view, back to the Tags screen it was opened from. */
    val onBack: () -> Unit = {},
    /** Opens a notebook's view, from a notebook listed in another's. */
    val onOpenNotebook: (String) -> Unit = {},
    /** Asks for something to be done with the notebook with this id: a new notebook in it, renaming, moving, deleting. */
    val onNotebookAction: (id: String, action: NotebookAction) -> Unit = { _, _ -> },
    /** Asks for something to be done with the tag in view: renaming it or deleting it, in every note. */
    val onTagAction: (tag: String, action: TagAction) -> Unit = { _, _ -> },
)

/** What can be done with a tag from its own view's menu. */
enum class TagAction { Rename, Delete }

/** What the user can do on the list, apart from going elsewhere. */
class NotesActions(
    val onRefresh: () -> Unit = {},
    val onSearchOpen: () -> Unit = {},
    val onSearchChange: (String) -> Unit = {},
    val onSearchClose: () -> Unit = {},
    val onSortSelected: (Sort) -> Unit = {},
    val onSwipeDelete: (Long) -> Unit = {},
    val onUndo: () -> Unit = {},
    val onSetPinned: (Long, Boolean) -> Unit = { _, _ -> },
    val onArchive: (Long) -> Unit = {},
    val onRetryFailed: (Long) -> Unit = {},
    val onDiscardFailed: (Long) -> Unit = {},
    val onMessageShown: () -> Unit = {},
    /** Selects or unselects a note by its list key ([NoteListItem.key]). */
    val onToggleSelected: (Long) -> Unit = {},
    /** Selects every note from the last one clicked to this one (Shift+click on the desktop). */
    val onSelectRange: (Long) -> Unit = {},
    val onSelectAll: () -> Unit = {},
    val onClearSelection: () -> Unit = {},
    val onPinSelected: () -> Unit = {},
    val onArchiveSelected: () -> Unit = {},
    val onTrashSelected: () -> Unit = {},
    val onRetrySelected: () -> Unit = {},
    val onDiscardSelected: () -> Unit = {},
    val tagFilter: TagFilterActions = TagFilterActions(),
    /** "Tags…": puts a tag on notes (by id) or takes it off them. */
    val onSetTag: (ids: Collection<Long>, tag: String, add: Boolean) -> Unit = { _, _, _ -> },
    /** "Move to notebook…": files notes (by id) in a notebook, or in none (null). */
    val onMoveToNotebook: (ids: Collection<Long>, notebookId: String?) -> Unit = { _, _ -> },
    /** Makes a notebook at the top level, from the picker's "New notebook…". */
    val onCreateNotebook: suspend (name: String) -> NewNotebook = { NewNotebook.Invalid },
)

@Composable
fun NotesDestination(
    navigation: NotesNavigation,
    viewModel: NoteListViewModel =
        appViewModel { app ->
            NoteListViewModel(
                createSavedStateHandle(),
                app.noteRepository,
                app.settingsStore,
                app.applicationScope,
                app.defaultDispatcher,
                app.notebookRepository,
            )
        },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onScreenStopped() }
    val actions =
        remember(viewModel) {
            NotesActions(
                onRefresh = viewModel::refresh,
                onSearchOpen = viewModel::onSearchOpen,
                onSearchChange = viewModel::onSearchChange,
                onSearchClose = viewModel::onSearchClose,
                onSortSelected = viewModel::onSortSelected,
                onSwipeDelete = viewModel::onSwipeDelete,
                onUndo = viewModel::onUndo,
                onSetPinned = viewModel::setPinned,
                onArchive = viewModel::archive,
                onRetryFailed = viewModel::retryFailed,
                onDiscardFailed = viewModel::discardFailed,
                onMessageShown = viewModel::onMessageShown,
                onToggleSelected = viewModel::onToggleSelected,
                onSelectRange = viewModel::onSelectRange,
                onSelectAll = viewModel::onSelectAll,
                onClearSelection = viewModel::onClearSelection,
                onPinSelected = viewModel::pinSelected,
                onArchiveSelected = viewModel::archiveSelected,
                onTrashSelected = viewModel::trashSelected,
                onRetrySelected = viewModel::retrySelected,
                onDiscardSelected = viewModel::discardSelected,
                tagFilter = viewModel.tagFilterActions,
                onSetTag = viewModel::setTag,
                onMoveToNotebook = viewModel::moveToNotebook,
                onCreateNotebook = viewModel::createNotebook,
            )
        }
    if (state.schemaOutdated) {
        SchemaOutdatedDestination(onCheckAgain = viewModel::refresh)
    } else {
        NotesScreen(state, actions, navigation)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    state: NoteListUiState,
    actions: NotesActions,
    navigation: NotesNavigation,
) {
    val snackbarHost = remember { SnackbarHostState() }
    UndoSnackbar(snackbarHost, state.pendingDelete, actions.onUndo)
    MessageSnackbar(snackbarHost, state.message, actions.onMessageShown)

    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    // Back leaves the selection before it leaves the screen.
    BackHandler(enabled = state.isSelecting, onBack = actions.onClearSelection)
    // The desktop's keys (nothing on the phone).
    // Always the list's while it shows (so it does not fall through to the rail's), but nothing while selecting.
    OnShortcut(Shortcut.NewNote) { if (!state.isSelecting) navigation.onCreateNote() }
    OnShortcut(Shortcut.Search, enabled = !state.isSelecting && !state.isSearchOpen) { actions.onSearchOpen() }
    OnShortcut(Shortcut.Close, enabled = state.isSearchOpen && !state.isSelecting) { actions.onSearchClose() }
    OnShortcut(Shortcut.Close, enabled = state.isSelecting) { actions.onClearSelection() }
    OnShortcut(Shortcut.SelectAll, enabled = state.items.isNotEmpty()) { actions.onSelectAll() }
    OnShortcut(Shortcut.Delete, enabled = state.isSelecting) { actions.onTrashSelected() }

    // The notes (by id) "Tags…" was asked for; null while its dialog is closed.
    var tagging by rememberSaveable { mutableStateOf<List<Long>?>(null) }
    val openTagging: (List<Long>) -> Unit = { tagging = it }
    val openTags: (Long?) -> Unit = { id ->
        if (id != null) {
            openTagging(listOf(id))
        } else {
            openTagging(state.selectedNotes.map { it.id })
            actions.onClearSelection()
        }
    }
    // The notes (by id) "Move to notebook…" was asked for; null while its picker is closed.
    var moving by rememberSaveable { mutableStateOf<List<Long>?>(null) }
    val openMove: (Long?) -> Unit = { id ->
        if (id != null) {
            moving = listOf(id)
        } else {
            moving = state.selectedNotes.map { it.id }
            actions.onClearSelection()
        }
    }
    val noteText = rememberNoteTextActions()
    val scope = rememberCoroutineScope()
    val copied = stringResource(Res.string.notes_copied)
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    // The desktop's keyboard and mouse (nothing changes on the phone).
    val desktop = LocalShortcuts.current != null
    val listState = rememberLazyListState()
    // The new-note button leaves while the list scrolls down, and is back on the way up or at the top.
    val fabVisible by remember(listState) {
        derivedStateOf { !listState.canScrollBackward || listState.lastScrolledBackward }
    }
    // The phone syncs by pulling the list down, while there is an account to sync with (the desktop's is in the rail).
    val canSync = !desktop && state.isSyncing
    // All the notes (not a tag's or a notebook's): the phone's bar is the search field itself.
    val searchInBar = !desktop && state.tag == null && state.notebook == null
    BackHandler(enabled = searchInBar && state.isSearchOpen && !state.isSelecting, onBack = actions.onSearchClose)
    var newMenuOpen by rememberSaveable { mutableStateOf(false) }
    // Selecting takes the button away, and its menu with it.
    if (state.isSelecting) newMenuOpen = false
    BackHandler(enabled = newMenuOpen, onBack = { newMenuOpen = false })
    ReadableColumn {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CloseOnTap(newMenuOpen, onClose = { newMenuOpen = false }) {
                    Column {
                        FadeBetween(state, key = { it.isSelecting }) { shown ->
                            when {
                                shown.isSelecting -> {
                                    SelectionTopBar(
                                        count = shown.selected.size,
                                        actions =
                                            selectionActions(
                                                state = shown,
                                                actions = actions,
                                                onShare = if (noteText.canShare) noteText::share else null,
                                                onCopy = { note ->
                                                    if (noteText.copy(note)) {
                                                        scope.launch { snackbarHost.showSnackbar(copied) }
                                                    }
                                                },
                                                onDiscard = { confirmDiscard = true },
                                                onTags = {
                                                    openTagging(shown.selectedNotes.map { it.id })
                                                    actions.onClearSelection()
                                                },
                                                onMove = { openMove(null) },
                                            ),
                                        onAction = { it.run() },
                                        onClose = actions.onClearSelection,
                                        scrollBehavior = scrollBehavior,
                                    )
                                }

                                // The desktop's search is typed in the header's field, not a bar of its own.
                                desktop -> {
                                    DesktopNotesHeader(
                                        title = viewTitle(shown),
                                        search = shown.search,
                                        searchOpen = shown.isSearchOpen,
                                        state = shown,
                                        actions = actions,
                                        navigation = navigation,
                                    )
                                }

                                !desktop && shown.tag == null && shown.notebook == null -> {
                                    NotesSearchBar(shown, actions, navigation, scrollBehavior)
                                }

                                shown.isSearchOpen -> {
                                    SearchTopBar(
                                        shown.search,
                                        actions.onSearchChange,
                                        actions.onSearchClose,
                                        scrollBehavior,
                                    )
                                }

                                else -> {
                                    NotesTopBar(
                                        title = viewTitle(shown),
                                        onSearch = actions.onSearchOpen,
                                        state = shown,
                                        actions = actions,
                                        navigation = navigation,
                                        scrollBehavior = scrollBehavior,
                                    )
                                }
                            }
                        }
                        // A notebook inside another, on the phone: where it sits, as chips under the bar,
                        // each a tap up the tree.
                        state.notebook
                            ?.takeIf {
                                !desktop && !state.isSelecting && !state.isSearchOpen &&
                                    it.ancestors.isNotEmpty()
                            }?.let { NotebookChipRow(it, navigation.onOpenNotebook) }
                        // The tag filter, under the search (not while selecting, nor in a tag view, already one tag's).
                        // Hidden in Settings, it still shows while it is filtering, so a filter can be taken off.
                        val filterRow = LocalDisplayPrefs.current.tagFilter || state.tagFilter.isActive
                        if (!state.isSelecting && state.tag == null && filterRow) {
                            TagFilterRow(state.tagFilter, actions.tagFilter, Modifier.padding(bottom = 8.dp))
                        }
                        state.banner?.let { SavedNotesBanner(it, actions.onRefresh) }
                    }
                }
            },
            floatingActionButton = {
                val motion = MaterialTheme.motionScheme
                // The desktop's New note is in the rail; only a narrow window, with no rail beside the list, has this.
                AnimatedVisibility(
                    visible =
                        !state.isSelecting && !(desktop && LocalDrawerAlwaysShown.current) &&
                            (fabVisible || newMenuOpen),
                    enter = scaleIn(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec()),
                    exit = scaleOut(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
                ) {
                    if (desktop) {
                        val label = stringResource(Res.string.notes_add_note)
                        FloatingActionButton(onClick = navigation.onCreateNote) {
                            Icon(painterResource(Res.drawable.ic_edit_square), contentDescription = label)
                        }
                    } else {
                        NewNoteMenu(
                            expanded = newMenuOpen,
                            onExpandedChange = { newMenuOpen = it },
                            onNote = navigation.onCreateNote,
                            onChecklist = navigation.onCreateChecklist,
                            onNotebook = navigation.onNewNotebook,
                        )
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHost) },
            containerColor = paneColor(),
        ) { padding ->
            PullToSync(
                enabled = canSync && !state.isSelecting,
                syncing = state.isRefreshing,
                onSync = actions.onRefresh,
                modifier = Modifier.fillMaxSize().padding(padding),
            ) {
                CompositionLocalProvider(LocalOpenTags provides openTags, LocalOpenMove provides openMove) {
                    NoteList(state, actions, navigation, listState, bottomSpace = 88.dp)
                }
                if (desktop && state.isSelecting) SelectionHint()
                if (newMenuOpen) TapCatcher(onTap = { newMenuOpen = false })
            }
        }
    }

    // "Tags…" for the notes it was asked for (by id), as long as they are listed.
    tagging?.let { ids ->
        val notes = state.items.map { it.note }.filter { it.id in ids }
        if (notes.isEmpty()) {
            tagging = null
        } else {
            TagNotesDialog(notes, NoteTagging(state.knownTags, actions.onSetTag), onDismiss = { tagging = null })
        }
    }
    // "Move to notebook…" for the notes it was asked for (by id), as long as they are listed.
    moving?.let { ids ->
        val notes = state.items.map { it.note }.filter { it.id in ids }
        if (notes.isEmpty()) {
            moving = null
        } else {
            NotebookPickerDialog(
                title = stringResource(Res.string.notebook_move_title),
                notebooks = state.notebooks,
                // Where they all are, when they are in the same place.
                selectedId = notes.map { it.notebookId }.distinct().singleOrNull(),
                onPick = { notebookId -> actions.onMoveToNotebook(ids, notebookId) },
                onDismiss = { moving = null },
                onCreate = actions.onCreateNotebook,
            )
        }
    }
    if (confirmDiscard && state.isSelecting) {
        val failed = state.selectedNotes.count { it.syncState == SyncState.Failed }
        ConfirmDialog(
            title = stringResource(Res.string.notes_discard_confirm_title),
            message = pluralStringResource(Res.plurals.notes_discard_confirm_many, failed, failed),
            confirmLabel = stringResource(Res.string.notes_action_discard),
            onConfirm = {
                confirmDiscard = false
                actions.onDiscardSelected()
            },
            onDismiss = { confirmDiscard = false },
        )
    }
}

// ---------------------------- the bars ----------------------------

/** Opens "Tags…" for a note (its id), or for the selection (null). */
internal val LocalOpenTags = staticCompositionLocalOf<(Long?) -> Unit> { {} }

/** Opens "Move to notebook…" for a note (its id), or for the selection (null). */
internal val LocalOpenMove = staticCompositionLocalOf<(Long?) -> Unit> { {} }

/** The desktop's header over the notes list, or a tag view's (with ← back to the Tags screen). */
@Composable
private fun DesktopNotesHeader(
    /** The tag view's title, or null for "Notes". */
    title: String?,
    search: String,
    searchOpen: Boolean,
    state: NoteListUiState,
    actions: NotesActions,
    navigation: NotesNavigation,
) {
    DesktopListHeader(
        title = title ?: stringResource(Res.string.notes_title),
        navigationIcon = {
            if (hasUp(state)) {
                val up = stringResource(Res.string.navigate_up)
                TooltipIconButton(label = up, onClick = navigation.onBack) {
                    Icon(painterResource(Res.drawable.ic_arrow_back), contentDescription = up)
                }
            } else {
                DrawerButton(navigation.onOpenDrawer)
            }
        },
        search = search,
        searchOpen = searchOpen,
        onSearchOpen = actions.onSearchOpen,
        onSearchChange = actions.onSearchChange,
        onSearchClose = actions.onSearchClose,
        sort = { SortMenuButton(Sort.entries, state.sort, ::sortLabel, actions.onSortSelected) },
        actions = {
            state.notebook?.let { NotebookMenuButton(it, navigation) }
            state.tag?.let { TagMenuButton(it, navigation) }
        },
        aboveTitle =
            state.notebook?.takeIf { it.ancestors.isNotEmpty() }?.let { notebook ->
                { NotebookPath(notebook, navigation.onOpenNotebook) }
            },
        // At the top level there is no path to carry the colour: it sits beside the name.
        titleMark =
            state.notebook?.takeIf { it.ancestors.isEmpty() }?.let { notebook ->
                { NotebookMark(Modifier.padding(end = 8.dp), height = 20.dp) }
            },
    )
}

/** The path above a nested notebook's name, behind the colour of its top-level notebook. */
@Composable
private fun NotebookPath(
    notebook: NotebookView,
    onOpen: (String) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        NotebookMark(Modifier.padding(end = 6.dp))
        NotebookBreadcrumb(notebook.ancestors, onOpen)
    }
}

/**
 * Where a notebook sits: the notebooks above it, as `Work › Clients ›`, each a tap up the tree. Scrolled to its end,
 * so the nearest stay in sight when the path is long.
 */
@Composable
private fun NotebookBreadcrumb(
    crumbs: List<NotebookCrumb>,
    onOpen: (String) -> Unit,
) {
    val scroll = rememberScrollState()
    LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
    val separator = stringResource(Res.string.notebook_path_separator)
    Row(Modifier.horizontalScroll(scroll)) {
        for (crumb in crumbs) {
            Text(
                text = crumb.name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.clickable(role = Role.Button) { onOpen(crumb.id) }.padding(vertical = 2.dp),
            )
            Text(
                text = separator.trim(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
    }
}

/**
 * Where a notebook inside another sits, as chips under the phone's bar: the notebooks above it, each a tap up the
 * tree, then the notebook itself as the last chip, selected. A long path wraps to another line, so none of it is out
 * of sight.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotebookChipRow(
    notebook: NotebookView,
    onOpen: (String) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        NotebookMark(Modifier.padding(end = 4.dp), height = 20.dp)
        for (crumb in notebook.ancestors) {
            // A chip and the mark after it wrap together.
            Row(verticalAlignment = Alignment.CenterVertically) {
                AssistChip(
                    onClick = { onOpen(crumb.id) },
                    label = { Text(crumb.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    shape = MaterialTheme.shapes.small,
                )
                Icon(
                    painterResource(Res.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp).size(16.dp),
                )
            }
        }
        // Where the list is: not a button, so it is a chip that only shows.
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Text(
                notebook.name,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.heightIn(min = 32.dp).wrapContentHeight().padding(horizontal = 12.dp),
            )
        }
    }
}

/** The title of a tag's or a notebook's view; null in Notes. */
@Composable
private fun viewTitle(state: NoteListUiState): String? =
    state.notebook?.name ?: state.tag?.let { stringResource(Res.string.notes_tag_title, it) }

/** Whether the view leads back (a tag's, or a notebook inside another) rather than opening the drawer. */
private fun hasUp(state: NoteListUiState): Boolean = state.tag != null || state.notebook != null

/** ⋮ in a notebook's bar: what can be done with the notebook itself. */
@Composable
private fun NotebookMenuButton(
    notebook: NotebookView,
    navigation: NotesNavigation,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    Box {
        val more = stringResource(Res.string.notebook_more)
        TooltipIconButton(label = more, onClick = { open = true }) {
            Icon(painterResource(Res.drawable.ic_more_vert), contentDescription = more)
        }
        val entries =
            listOf(
                Triple(NotebookAction.NewInside, Res.string.notebook_new_sub, Res.drawable.ic_plus),
                Triple(
                    NotebookAction.TogglePin,
                    if (notebook.pinned) Res.string.notebook_unpin else Res.string.notebook_pin,
                    if (notebook.pinned) Res.drawable.ic_pin else Res.drawable.ic_pin_outline,
                ),
                Triple(NotebookAction.Rename, Res.string.notebook_rename, Res.drawable.ic_edit),
                Triple(NotebookAction.Move, Res.string.notebook_move_notebook, Res.drawable.ic_notebook),
                Triple(NotebookAction.Delete, Res.string.notebook_delete, Res.drawable.ic_delete),
            ).map { (action, label, icon) ->
                MenuEntry(stringResource(label), menuItemIcon(icon)) {
                    open = false
                    navigation.onNotebookAction(notebook.id, action)
                }
            }
        WritaMenu(expanded = open, onDismissRequest = { open = false }, groups = { listOf(entries) })
    }
}

/** ⋮ in a tag's bar: renaming or deleting the tag, which changes every note that has it. */
@Composable
private fun TagMenuButton(
    tag: String,
    navigation: NotesNavigation,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    Box {
        val more = stringResource(Res.string.notebook_more)
        TooltipIconButton(label = more, onClick = { open = true }) {
            Icon(painterResource(Res.drawable.ic_more_vert), contentDescription = more)
        }
        val entries =
            listOf(
                Triple(TagAction.Rename, Res.string.tag_rename, Res.drawable.ic_edit),
                Triple(TagAction.Delete, Res.string.tag_delete, Res.drawable.ic_delete),
            ).map { (action, label, icon) ->
                MenuEntry(stringResource(label), menuItemIcon(icon)) {
                    open = false
                    navigation.onTagAction(tag, action)
                }
            }
        WritaMenu(expanded = open, onDismissRequest = { open = false }, groups = { listOf(entries) })
    }
}

/**
 * The desktop's header over a list (frames 01, 05a, 06; Notes, Archive, Trash, Tags): the title, sort and the list's
 * own [actions], then the search field, always there and typed in where it is: the list filters as you type. A click
 * or Ctrl+F goes into it; Esc clears it and leaves it; leaving it empty closes the search.
 */
@Composable
internal fun DesktopListHeader(
    title: String,
    navigationIcon: @Composable () -> Unit,
    search: String,
    searchOpen: Boolean,
    onSearchOpen: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSearchClose: () -> Unit,
    sort: @Composable () -> Unit,
    hint: String = stringResource(Res.string.notes_search_hint),
    actions: @Composable RowScope.() -> Unit = {},
    /** Over the title: where a notebook sits. */
    aboveTitle: (@Composable () -> Unit)? = null,
    /** Before the title: a notebook's colour. */
    titleMark: (@Composable () -> Unit)? = null,
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 4.dp),
        ) {
            navigationIcon()
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                aboveTitle?.invoke()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    titleMark?.invoke()
                    TopBarTitle(title)
                }
            }
            Box(Modifier.padding(end = 4.dp)) { sort() }
            actions()
        }
        ListSearchField(search, searchOpen, onSearchOpen, onSearchChange, onSearchClose, hint)
    }
}

/** The search field of [DesktopListHeader]: a rounded field with the search icon, the hint until typed in, and ×. */
@Composable
private fun ListSearchField(
    search: String,
    searchOpen: Boolean,
    onSearchOpen: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSearchClose: () -> Unit,
    hint: String,
) {
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    // Ctrl+F (the list's own handler opens the search; once open, this one goes back into the field).
    LaunchedEffect(searchOpen) { if (searchOpen && !focused) focus.requestFocus() }
    OnShortcut(Shortcut.Search, enabled = searchOpen) { focus.requestFocus() }
    // Esc: clear the search and leave the field (registered when the field is entered, so it answers before a note).
    OnShortcut(Shortcut.Close, enabled = searchOpen || focused) {
        onSearchClose()
        focusManager.clearFocus()
    }
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.heightIn(min = 44.dp).padding(start = 16.dp, end = 4.dp),
        ) {
            Icon(
                painterResource(Res.drawable.ic_search),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
                val style = MaterialTheme.typography.bodyLarge
                if (search.isEmpty()) {
                    Text(
                        hint,
                        style = style,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
                BasicTextField(
                    value = search,
                    onValueChange = { text ->
                        if (!searchOpen) onSearchOpen()
                        onSearchChange(text)
                    },
                    singleLine = true,
                    textStyle = style.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .focusRequester(focus)
                            .onFocusChanged { state ->
                                focused = state.isFocused
                                when {
                                    state.isFocused && !searchOpen -> onSearchOpen()

                                    // Left empty: nothing is being searched.
                                    !state.isFocused && searchOpen && search.isEmpty() -> onSearchClose()
                                }
                            }.semantics { contentDescription = hint },
                )
            }
            if (search.isNotEmpty()) {
                val clear = stringResource(Res.string.notes_search_clear)
                TooltipIconButton(
                    label = clear,
                    onClick = {
                        onSearchChange("")
                        focus.requestFocus()
                    },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        painterResource(Res.drawable.ic_close),
                        contentDescription = clear,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/** While selecting on the desktop, how the mouse adds to the selection (frame 02). */
@Composable
private fun SelectionHint() {
    Box(Modifier.fillMaxSize().padding(bottom = 16.dp), contentAlignment = Alignment.BottomCenter) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        ) {
            Text(
                stringResource(Res.string.notes_selection_hint),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotesTopBar(
    /** The tag view's title, or null for "Notes". */
    title: String?,
    onSearch: () -> Unit,
    state: NoteListUiState,
    actions: NotesActions,
    navigation: NotesNavigation,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    TopAppBar(
        colors = columnTopBarColors(),
        title = {
            val syncNow = stringResource(Res.string.settings_sync_now)
            val canSync = LocalShortcuts.current == null && state.isSyncing
            Column(Modifier.syncAction(syncNow, actions.onRefresh.takeIf { canSync })) {
                val notebook = state.notebook
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // At the top level there is no path to carry the colour: it sits beside the name.
                    if (notebook != null && notebook.ancestors.isEmpty()) {
                        NotebookMark(Modifier.padding(end = 8.dp), height = 20.dp)
                    }
                    TopBarTitle(title ?: stringResource(Res.string.notes_title))
                }
            }
        },
        // A tag view is opened from the Tags screen, so it leads back there; all notes is a top-level place.
        navigationIcon = {
            if (hasUp(state)) {
                val up = stringResource(Res.string.navigate_up)
                TooltipIconButton(label = up, onClick = navigation.onBack) {
                    Icon(painterResource(Res.drawable.ic_arrow_back), contentDescription = up)
                }
            } else {
                DrawerButton(navigation.onOpenDrawer)
            }
        },
        scrollBehavior = scrollBehavior,
        actions = {
            val search = stringResource(Res.string.notes_menu_search)
            TooltipIconButton(label = search, onClick = onSearch) {
                Icon(painterResource(Res.drawable.ic_search), contentDescription = search)
            }
            SortMenuButton(Sort.entries, state.sort, ::sortLabel, actions.onSortSelected)
            state.notebook?.let { NotebookMenuButton(it, navigation) }
            state.tag?.let { TagMenuButton(it, navigation) }
        },
    )
}

/**
 * What the selection bar offers: Pin (Unpin when every selected note is pinned) and, as buttons, Share for one note
 * or Tags for several; in ⋮, the rest: Tags for one note, Archive, Move to trash, Copy text for one note, Select all,
 * and Retry and Discard when every selected note failed.
 * Every action but Select all and Discard (which asks first) ends the selection.
 */
@Composable
private fun selectionActions(
    state: NoteListUiState,
    actions: NotesActions,
    onShare: ((Note) -> Unit)?,
    onCopy: (Note) -> Unit,
    onDiscard: () -> Unit,
    onTags: () -> Unit,
    onMove: () -> Unit,
): List<NoteAction> {
    val notes = state.selectedNotes
    val single = notes.singleOrNull()
    val allFailed = notes.isNotEmpty() && notes.all { it.syncState == SyncState.Failed }
    val allPinned = notes.isNotEmpty() && notes.all { it.pinned }
    return buildList {
        // As in the editor, the pin is filled when the notes are pinned.
        add(
            NoteAction(
                stringResource(if (allPinned) Res.string.notes_action_unpin else Res.string.notes_action_pin),
                if (allPinned) Res.drawable.ic_pin else Res.drawable.ic_pin_outline,
                run = actions.onPinSelected,
            ),
        )
        // Beside Pin, a note has Share and notes have Tags; the rest are in the ⋮ menu.
        if (single != null && onShare != null) {
            add(
                NoteAction(stringResource(Res.string.notes_action_share), Res.drawable.ic_share) {
                    actions.onClearSelection()
                    onShare(single)
                },
            )
        }
        val tags = stringResource(Res.string.notes_action_tags)
        add(NoteAction(tags, Res.drawable.ic_label.takeIf { single == null }, run = onTags))
        add(NoteAction(stringResource(Res.string.notebook_move), run = onMove))
        add(NoteAction(stringResource(Res.string.notes_action_archive), run = actions.onArchiveSelected))
        add(NoteAction(stringResource(Res.string.notes_action_trash), run = actions.onTrashSelected))
        if (single != null) {
            add(
                NoteAction(stringResource(Res.string.notes_action_copy)) {
                    actions.onClearSelection()
                    onCopy(single)
                },
            )
        }
        if (state.selected.size < state.items.size) {
            add(NoteAction(stringResource(Res.string.notes_select_all), run = actions.onSelectAll))
        }
        if (allFailed) {
            add(NoteAction(stringResource(Res.string.notes_action_retry), run = actions.onRetrySelected))
            add(NoteAction(stringResource(Res.string.notes_action_discard), run = onDiscard))
        }
    }
}

/**
 * The phone's bar over all the notes: ☰, the search field and Sort. The list filters as you type; while searching,
 * ☰ is ← and closes the search.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotesSearchBar(
    state: NoteListUiState,
    actions: NotesActions,
    navigation: NotesNavigation,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val focus = LocalFocusManager.current
    // The cursor belongs at the end of what was typed, also when the text comes back after a rotation.
    var field by remember { mutableStateOf(TextFieldValue(state.search, TextRange(state.search.length))) }
    if (field.text != state.search) field = TextFieldValue(state.search, TextRange(state.search.length))
    // However the search closes (←, Back), the cursor leaves the field.
    var wasOpen by remember { mutableStateOf(state.isSearchOpen) }
    LaunchedEffect(state.isSearchOpen) {
        if (wasOpen && !state.isSearchOpen) focus.clearFocus()
        wasOpen = state.isSearchOpen
    }
    TopAppBar(
        colors = columnTopBarColors(),
        navigationIcon = {
            if (state.isSearchOpen) {
                val close = stringResource(Res.string.notes_search_close)
                TooltipIconButton(label = close, onClick = actions.onSearchClose) {
                    Icon(painterResource(Res.drawable.ic_arrow_back), contentDescription = close)
                }
            } else {
                DrawerButton(navigation.onOpenDrawer)
            }
        },
        title = {
            val syncNow = stringResource(Res.string.settings_sync_now)
            // No title to see, but screen readers still find the screen by its heading.
            val heading = stringResource(Res.string.notes_title)
            Box(
                Modifier.semantics {
                    heading()
                    contentDescription = heading
                },
            ) {
                WithoutPersonalizedLearning {
                    TextField(
                        value = field,
                        onValueChange = {
                            field = it
                            if (it.text != state.search) actions.onSearchChange(it.text)
                        },
                        placeholder = { Text(stringResource(Res.string.notes_search_hint)) },
                        leadingIcon = { Icon(painterResource(Res.drawable.ic_search), contentDescription = null) },
                        trailingIcon =
                            if (state.search.isEmpty()) {
                                null
                            } else {
                                {
                                    val clear = stringResource(Res.string.notes_search_clear)
                                    TooltipIconButton(label = clear, onClick = { actions.onSearchChange("") }) {
                                        Icon(painterResource(Res.drawable.ic_close), contentDescription = clear)
                                    }
                                }
                            },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                        textStyle = MaterialTheme.typography.bodyLarge,
                        shape = CircleShape,
                        colors =
                            TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                            ),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused && !state.isSearchOpen) actions.onSearchOpen() }
                                .syncAction(syncNow, actions.onRefresh.takeIf { state.isSyncing }),
                    )
                }
            }
        },
        actions = { SortMenuButton(Sort.entries, state.sort, ::sortLabel, actions.onSortSelected) },
        scrollBehavior = scrollBehavior,
    )
}

/**
 * A top bar that is a search field, with ← to close it. The Tags screen and the editor's Tags page use it with their
 * own [hint]; with [onSubmit], the keyboard's action and a hardware Enter call it (the Tags page creates the typed tag).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SearchTopBar(
    search: String,
    onChange: (String) -> Unit,
    onClose: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior?,
    hint: String = stringResource(Res.string.notes_search_hint),
    onSubmit: (() -> Unit)? = null,
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(),
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    // The cursor belongs at the end of what was typed, also when the text comes back after a rotation.
    var field by remember { mutableStateOf(TextFieldValue(search, TextRange(search.length))) }
    if (field.text != search) field = TextFieldValue(search, TextRange(search.length))
    TopAppBar(
        navigationIcon = {
            val close = stringResource(Res.string.notes_search_close)
            TooltipIconButton(label = close, onClick = onClose) {
                Icon(painterResource(Res.drawable.ic_arrow_back), contentDescription = close)
            }
        },
        title = {
            WithoutPersonalizedLearning {
                TextField(
                    value = field,
                    onValueChange = {
                        field = it
                        if (it.text != search) onChange(it.text)
                    },
                    placeholder = { Text(hint) },
                    singleLine = true,
                    keyboardOptions =
                        KeyboardOptions(
                            autoCorrectEnabled = false,
                            imeAction = if (onSubmit != null) ImeAction.Done else ImeAction.Search,
                        ),
                    keyboardActions = KeyboardActions(onDone = { onSubmit?.invoke() }, onSearch = {}),
                    colors =
                        TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .focusRequester(focus)
                            .then(if (onSubmit != null) Modifier.submitOnHardwareEnter(onSubmit) else Modifier),
                )
            }
        },
        actions = {
            if (search.isNotEmpty()) {
                val clear = stringResource(Res.string.notes_search_clear)
                TooltipIconButton(label = clear, onClick = { onChange("") }) {
                    Icon(painterResource(Res.drawable.ic_close), contentDescription = clear)
                }
            }
        },
        scrollBehavior = scrollBehavior,
        colors = colors,
    )
}

@Composable
private fun SavedNotesBanner(
    banner: NotesBanner,
    onRetry: () -> Unit,
) {
    val text =
        when (banner) {
            is NotesBanner.UnsentChanges -> {
                pluralStringResource(
                    Res.plurals.notes_banner_unsent,
                    banner.count,
                    banner.count,
                )
            }

            is NotesBanner.RefreshFailed -> {
                stringResource(bannerText(banner.reason))
            }
        }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier =
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .combinedClickable(onClick = onRetry)
                .heightIn(min = 48.dp)
                .wrapContentHeight(Alignment.CenterVertically)
                .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

private fun bannerText(reason: RefreshFailure): StringResource =
    when (reason) {
        RefreshFailure.Offline -> Res.string.notes_banner_offline
        RefreshFailure.Server -> Res.string.notes_banner_server
        RefreshFailure.SecureConnection -> Res.string.notes_banner_secure
        RefreshFailure.Unavailable -> Res.string.notes_banner_unavailable
        RefreshFailure.SchemaOutdated, RefreshFailure.Other -> Res.string.notes_banner_other
    }

internal fun sortLabel(sort: Sort): StringResource =
    when (sort) {
        Sort.NEWEST -> Res.string.notes_sort_newest
        Sort.OLDEST -> Res.string.notes_sort_oldest
        Sort.TITLE_AZ -> Res.string.notes_sort_title_az
        Sort.TITLE_ZA -> Res.string.notes_sort_title_za
    }

// ---------------------------- snackbars ----------------------------

@Composable
private fun UndoSnackbar(
    host: SnackbarHostState,
    pending: PendingDelete?,
    onUndo: () -> Unit,
) {
    val count = pending?.noteIds?.size ?: 1
    val message = pluralStringResource(Res.plurals.notes_trashed, count, count)
    val undo = stringResource(Res.string.notes_undo)
    LaunchedEffect(pending) {
        if (pending == null) return@LaunchedEffect
        // The ViewModel decides when the period ends; the snackbar only has to stay until then.
        val result =
            host.showSnackbar(
                message,
                actionLabel = undo,
                duration = androidx.compose.material3.SnackbarDuration.Indefinite,
            )
        if (result == SnackbarResult.ActionPerformed) onUndo()
    }
}

@Composable
private fun MessageSnackbar(
    host: SnackbarHostState,
    message: NoteListMessage?,
    onShown: () -> Unit,
) {
    val text =
        when (message) {
            NoteListMessage.ActionFailed -> {
                stringResource(Res.string.notes_action_failed)
            }

            is NoteListMessage.AddedToAccount -> {
                pluralStringResource(Res.plurals.notes_added_to_account, message.count, message.count)
            }

            null -> {
                null
            }
        }
    LaunchedEffect(message) {
        if (text != null) {
            host.showSnackbar(text)
            onShown()
        }
    }
}

// ---------------------------- the list ----------------------------

@Composable
private fun NoteList(
    state: NoteListUiState,
    actions: NotesActions,
    navigation: NotesNavigation,
    listState: LazyListState,
    /** Room under the last note for the buttons over the list's foot. */
    bottomSpace: Dp,
) {
    ScrollToTopWhenFirstItemChanges(listState, state.items.firstOrNull()?.key)
    val dates = remember { NoteDates() }
    // Only one note is swiped open at a time: opening another closes it.
    var openNote by remember { mutableStateOf<Long?>(null) }

    // Pinned notes come first in the listing; with any pinned, the list splits there into two headed groups. With none,
    // it stays one group without headers.
    // Each notebook's path as a card shows it; none in a notebook's own view, where every note is in it.
    val separator = stringResource(Res.string.notebook_path_separator)
    val paths =
        remember(state.notebooks, state.notebook == null, separator) {
            if (state.notebook != null) {
                emptyMap()
            } else {
                state.notebooks.associate { notebook ->
                    notebook.id to
                        NotebookTree.shortened(
                            NotebookTree.path(state.notebooks, notebook.id).map { it.name },
                            separator,
                        )
                }
            }
        }
    // Without the headings it is one group; pinned notes still come first, each with its pin.
    val headings = LocalDisplayPrefs.current.sectionHeadings
    val pinned = remember(state.items, headings) { state.items.filter { headings && it.note.pinned } }
    val unpinned = remember(state.items, headings) { state.items.filterNot { headings && it.note.pinned } }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = NoteListMargin, end = NoteListMargin, top = 8.dp, bottom = bottomSpace),
        // Segmented groups: small gaps between the notes, rounded corners at the top and the bottom of each group.
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        modifier = Modifier.fillMaxSize(),
    ) {
        fun group(notes: List<NoteListItem>) {
            itemsIndexed(notes, key = { _, item -> item.key }) { index, item ->
                Box(movingItem()) {
                    SwipeableNote(
                        item = item,
                        dates = dates,
                        shapes = ListItemDefaults.segmentedShapes(index = index, count = notes.size),
                        actions = actions,
                        navigation = navigation,
                        // Selecting closes a swiped-open note.
                        selected = if (state.isSelecting) item.key in state.selected else null,
                        selectionSize = state.selected.size,
                        closeRequested = state.isSelecting || openNote != item.note.id,
                        onOpened = { openNote = item.note.id },
                        notebook = paths[item.note.notebookId],
                        dragIds = {
                            // A selected note drags all that are selected; any other, itself.
                            if (state.isSelecting && item.key in state.selected) {
                                state.selectedNotes.map { it.id }
                            } else {
                                listOf(item.note.id)
                            }
                        },
                    )
                }
            }
        }

        if (pinned.isNotEmpty()) {
            item(
                key = "header_pinned",
                contentType = "header",
            ) { SectionHeader(Res.string.notes_section_pinned, top = 8.dp, modifier = movingItem()) }
            group(pinned)
            if (unpinned.isNotEmpty()) {
                item(key = "header_unpinned", contentType = "header") {
                    SectionHeader(Res.string.notes_section_unpinned, top = 24.dp, modifier = movingItem())
                }
            }
        }
        group(unpinned)
    }
    when {
        !state.isLoaded -> {
            LoadingState()
        }

        state.emptyReason != null -> {
            EmptyState(state.emptyReason, actions.onRefresh, state.notebook?.notebooksInside ?: 0)
        }
    }
}

/** A group's heading, styled like the section headings in the settings and announced as a heading. */
@Composable
private fun SectionHeader(
    title: StringResource,
    top: Dp,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmallEmphasized,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            modifier
                .fillMaxWidth()
                // In line with the text inside the notes.
                .padding(start = 16.dp, end = 16.dp, top = top, bottom = 8.dp)
                .semantics { heading() },
    )
}

@Composable
private fun LoadingState() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Loading()
        Text(
            text = stringResource(Res.string.notes_loading),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun EmptyState(
    reason: EmptyReason,
    onRetry: () -> Unit,
    /** The notebooks inside the notebook shown: its notes may be in them. */
    notebooksInside: Int = 0,
) {
    val text =
        when (reason) {
            // The desktop has no + to tap: it says where its New note is.
            EmptyReason.NoNotes -> {
                stringResource(
                    when {
                        notebooksInside > 0 -> Res.string.notebook_empty_inside
                        LocalShortcuts.current != null -> Res.string.notes_empty_desktop
                        else -> Res.string.notes_empty
                    },
                )
            }

            is EmptyReason.NoMatchForSearch -> {
                stringResource(Res.string.notes_empty_search, reason.search)
            }

            is EmptyReason.NoMatchForTag -> {
                stringResource(Res.string.notes_empty_tag, reason.tag)
            }

            EmptyReason.NoMatchForTags -> {
                stringResource(Res.string.notes_empty_tags)
            }

            EmptyReason.LoadFailed -> {
                stringResource(Res.string.notes_empty_offline)
            }
        }
    val icon = if (reason == EmptyReason.LoadFailed) Res.drawable.ic_offline else Res.drawable.ic_notes
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize(),
    ) {
        EmptyIcon(icon)
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(start = 36.dp, top = 16.dp, end = 36.dp),
        )
        if (reason == EmptyReason.LoadFailed) {
            FilledTonalButton(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) {
                Text(stringResource(Res.string.notes_retry))
            }
        }
    }
}

/**
 * A note in the list that swipes open to Pin, Archive and Trash. A long press selects it; while the list is selecting
 * ([selected] not null) a tap selects or unselects it and it cannot be swiped. Screen readers get the same actions as
 * custom actions on the note.
 */
@Composable
private fun SwipeableNote(
    item: NoteListItem,
    dates: NoteDates,
    shapes: ListItemShapes,
    actions: NotesActions,
    navigation: NotesNavigation,
    selected: Boolean?,
    selectionSize: Int,
    closeRequested: Boolean,
    onOpened: () -> Unit,
    notebook: String? = null,
    /** The notes (by id) a mouse drag of this card takes onto a notebook in the rail. */
    dragIds: () -> List<Long> = { emptyList() },
) {
    val note = item.note
    var confirmDiscard by remember { mutableStateOf(false) }
    val clickKeys = rememberClickKeys()

    val pin = stringResource(if (note.pinned) Res.string.notes_action_unpin else Res.string.notes_action_pin)
    val archive = stringResource(Res.string.notes_action_archive)
    val trash = stringResource(Res.string.notes_action_trash)
    val retry = stringResource(Res.string.notes_action_retry)
    val discard = stringResource(Res.string.notes_action_discard)
    val failed = note.syncState == SyncState.Failed
    val selecting = selected != null
    val noteText = rememberNoteTextActions()
    val tagsLabel = stringResource(Res.string.notes_action_tags)
    // "Tags…" for this note, or (null) for the selection.
    val openTags = LocalOpenTags.current
    val moveLabel = stringResource(Res.string.notebook_move)
    val openMove = LocalOpenMove.current
    val pinIcon = if (note.pinned) Res.drawable.ic_pin else Res.drawable.ic_pin_outline
    val pinItem = RightClickItem(pin, pinIcon) { actions.onSetPinned(note.id, !note.pinned) }
    val archiveItem = RightClickItem(archive, Res.drawable.ic_archive) { actions.onArchive(note.id) }
    val trashItem = RightClickItem(trash, Res.drawable.ic_delete) { actions.onSwipeDelete(note.id) }
    // On a note in a selection of several, the menu acts on all of them, as the selection bar does.
    val many = selected == true && selectionSize > 1
    val menu =
        if (many) {
            listOf(
                RightClickItem(
                    pluralStringResource(Res.plurals.notes_menu_pin_many, selectionSize, selectionSize),
                    Res.drawable.ic_pin,
                ) {
                    actions.onPinSelected()
                },
                RightClickItem(
                    pluralStringResource(Res.plurals.notes_menu_archive_many, selectionSize, selectionSize),
                    Res.drawable.ic_archive,
                ) { actions.onArchiveSelected() },
                RightClickItem(tagsLabel, Res.drawable.ic_label) { openTags(null) },
                RightClickItem(moveLabel, Res.drawable.ic_notebook) { openMove(null) },
                RightClickItem(
                    stringResource(Res.string.notes_menu_copy_one_only),
                    Res.drawable.ic_copy,
                    enabled = false,
                ) {},
                RightClickItem(
                    pluralStringResource(Res.plurals.notes_menu_trash_many, selectionSize, selectionSize),
                    Res.drawable.ic_delete,
                    shortcut = "Delete",
                ) { actions.onTrashSelected() },
            )
        } else {
            buildList {
                add(
                    RightClickItem(
                        stringResource(Res.string.notes_menu_open),
                        Res.drawable.ic_notes,
                        shortcut = "Enter",
                    ) {
                        navigation.onOpenNote(note.id)
                    },
                )
                add(pinItem)
                add(archiveItem)
                add(RightClickItem(tagsLabel, Res.drawable.ic_label) { openTags(note.id) })
                add(RightClickItem(moveLabel, Res.drawable.ic_notebook) { openMove(note.id) })
                add(
                    RightClickItem(
                        stringResource(Res.string.notes_action_copy),
                        Res.drawable.ic_copy,
                    ) { noteText.copy(note) },
                )
                add(trashItem)
                if (failed) {
                    add(RightClickItem(retry) { actions.onRetryFailed(note.id) })
                    add(RightClickItem(discard) { confirmDiscard = true })
                }
            }
        }

    RightClickMenu(menu) {
        SwipeToReveal(
            actions =
                listOf(
                    RevealAction(pin, Res.drawable.ic_pin) { actions.onSetPinned(note.id, !note.pinned) },
                    RevealAction(archive, Res.drawable.ic_archive) { actions.onArchive(note.id) },
                ),
            // A full swipe, or the filled button, moves the note to the trash with an Undo, as the swipe always did.
            primary = RevealAction(trash, Res.drawable.ic_delete) { actions.onSwipeDelete(note.id) },
            closeRequested = closeRequested,
            onOpened = onOpened,
            enabled = !selecting,
        ) { moved, close ->
            NoteListItem(
                note = note,
                dates = dates,
                // While swiped, the note is rounded all round, as Material's swipe-to-reveal shows it.
                shapes = if (moved) ListItemDefaults.shapes(shape = MaterialTheme.shapes.large) else shapes,
                onClick = {
                    when (clickKeys?.take()) {
                        ClickSelect.Toggle -> return@NoteListItem actions.onToggleSelected(item.key)
                        ClickSelect.Range -> return@NoteListItem actions.onSelectRange(item.key)
                        else -> Unit
                    }
                    when {
                        selecting -> actions.onToggleSelected(item.key)

                        // A tap on a swiped-open note closes it rather than opening the note.
                        moved -> close()

                        else -> navigation.onOpenNote(note.id)
                    }
                },
                onLongClick = { actions.onToggleSelected(item.key) },
                onLongClickLabel = stringResource(Res.string.notes_select),
                selected = selected,
                notebook = notebook,
                // The Pinned heading already says it, where there is one.
                showPinned = !LocalDisplayPrefs.current.sectionHeadings,
                modifier =
                    Modifier
                        // The desktop drags the note (or the selection) onto a notebook in the rail.
                        .draggableToNotebook(LocalNotebookDrag.current) {
                            val ids = dragIds().takeIf { it.isNotEmpty() }
                            ids?.let { DragItem.NotesItem(it, if (it.size == 1) note.title else "${it.size}") }
                        }.then(clickKeys?.modifier() ?: Modifier)
                        .semantics {
                            customActions =
                                buildList {
                                    add(
                                        CustomAccessibilityAction(trash) {
                                            actions.onSwipeDelete(note.id)
                                            true
                                        },
                                    )
                                    add(
                                        CustomAccessibilityAction(pin) {
                                            actions.onSetPinned(note.id, !note.pinned)
                                            true
                                        },
                                    )
                                    add(
                                        CustomAccessibilityAction(archive) {
                                            actions.onArchive(note.id)
                                            true
                                        },
                                    )
                                    add(
                                        CustomAccessibilityAction(moveLabel) {
                                            openMove(note.id)
                                            true
                                        },
                                    )
                                    if (failed) {
                                        add(
                                            CustomAccessibilityAction(retry) {
                                                actions.onRetryFailed(note.id)
                                                true
                                            },
                                        )
                                        add(
                                            CustomAccessibilityAction(discard) {
                                                confirmDiscard = true
                                                true
                                            },
                                        )
                                    }
                                }
                        },
            )
        }
    }

    if (confirmDiscard) {
        ConfirmDialog(
            title = stringResource(Res.string.notes_discard_confirm_title),
            message = stringResource(Res.string.notes_discard_confirm_message),
            confirmLabel = discard,
            onConfirm = {
                confirmDiscard = false
                actions.onDiscardFailed(note.id)
            },
            onDismiss = { confirmDiscard = false },
        )
    }
}

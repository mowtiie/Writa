package com.mowtiie.writa.navigation

import androidx.compose.foundation.background
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.window.core.layout.WindowSizeClass
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.core.ui.LocalDisplayPrefs
import com.mowtiie.writa.core.ui.LocalListPaneWidth
import com.mowtiie.writa.core.ui.OnShortcut
import com.mowtiie.writa.core.ui.Shortcut
import com.mowtiie.writa.core.ui.StartScreen
import com.mowtiie.writa.feature.archive.ArchiveDestination
import com.mowtiie.writa.feature.auth.LoginDestination
import com.mowtiie.writa.feature.auth.LoginDialogContent
import com.mowtiie.writa.feature.editor.EditorDestination
import com.mowtiie.writa.feature.editor.LocalDesktopEditor
import com.mowtiie.writa.feature.editor.LocalNoteOpener
import com.mowtiie.writa.feature.notebooks.Notebook
import com.mowtiie.writa.feature.notebooks.NotebookTree
import com.mowtiie.writa.feature.notebooks.NotebooksNavigation
import com.mowtiie.writa.feature.notebooks.NotebooksScreen
import com.mowtiie.writa.feature.notes.list.NotesDestination
import com.mowtiie.writa.feature.notes.list.NotesNavigation
import com.mowtiie.writa.feature.notes.list.TagAction
import com.mowtiie.writa.feature.settings.SettingsDestination
import com.mowtiie.writa.feature.tags.DeleteTagDialog
import com.mowtiie.writa.feature.tags.RenameTagDialog
import com.mowtiie.writa.feature.tags.TagsDestination
import com.mowtiie.writa.feature.tags.TagsNavigation
import com.mowtiie.writa.feature.tags.TagsViewModel
import com.mowtiie.writa.feature.trash.TrashDestination
import kotlinx.coroutines.launch

/** Where the archive can lead. */
class ArchiveNavigation(
    val onOpenNote: (Long) -> Unit,
    val onOpenDrawer: () -> Unit,
)

/** Where the settings can lead. */
class SettingsNavigation(
    val onOpenDrawer: () -> Unit,
    val onSignIn: () -> Unit,
    /**
     * The sign-in screen asked to change the server: the settings open the setup sheet, then call
     * [onSetupRequestHandled] so it is not opened again.
     */
    val setupRequested: Boolean = false,
    val onSetupRequestHandled: () -> Unit = {},
)

/**
 * The one navigation graph, inside the navigation drawer. Notes, Notebooks, Archive, Trash, Tags and Settings are the
 * top level: the drawer switches between them, keeping at most one above the notes, so Back from any of them lands on
 * the notes and Back from the notes leaves the app. A tag picked on the Tags screen opens its notes (the notes screen
 * showing one tag) on top of it, so Back returns to the Tags screen; signing in opens on top of the settings. Which
 * drawer item is selected follows the back stack.
 *
 * The app always starts on the notes: they are kept on this device, and a server is only needed to back them up and
 * sync them. Connecting one is a sheet in the settings, which moves on to signing in once the server is saved. The
 * graph follows [authState] from there: signing in returns to the settings, and changing the server while signing in
 * returns to them with the setup sheet open. Nothing is drawn until the state is known.
 */
@Composable
fun WritaNavHost(
    authState: AuthState?,
    login: @Composable (onBack: () -> Unit) -> Unit = { LoginDestination(onBack = it) },
    notes: @Composable (NotesNavigation) -> Unit = { NotesDestination(it) },
    /** Whether the window is wide enough (Material's "expanded", 840dp) for the drawer to stay open. */
    wide: Boolean = isWideWindow(),
    /** The phone's drawer, or the desktop's rail (which follows the window's width itself). */
    style: NavigationStyle = NavigationStyle.Drawer,
    editor: @Composable (onClose: () -> Unit) -> Unit = { EditorDestination(onClose = it) },
    archive: @Composable (ArchiveNavigation) -> Unit = { ArchiveDestination(it.onOpenNote, it.onOpenDrawer) },
    trash: @Composable (onOpenDrawer: () -> Unit) -> Unit = { TrashDestination(onOpenDrawer = it) },
    tags: @Composable (TagsNavigation) -> Unit = { TagsDestination(it) },
    notebooksScreen: @Composable (NotebooksNavigation, NotebookNavState) -> Unit = { navigation, state ->
        NotebooksScreen(state, navigation)
    },
    settings: @Composable (SettingsNavigation) -> Unit = { SettingsDestination(it) },
    /** The sync card at the foot of the drawer or the rail. */
    syncCard: @Composable () -> SyncCardState = { rememberSyncCardState() },
    /** The notebooks on the Notebooks screen. */
    notebooks: @Composable () -> NotebookNavState = { rememberNotebookNavState() },
) {
    if (authState == null) return

    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val railState = rememberWideNavigationRailState()
    val scope = rememberCoroutineScope()
    val openDrawer: () -> Unit = {
        scope.launch {
            when (style) {
                NavigationStyle.Drawer -> drawerState.open()
                NavigationStyle.Rail -> railState.expand()
            }
        }
    }
    val current by navController.currentBackStackEntryAsState()
    // Over the settings, the desktop's sign-in dialog leaves the rail showing the settings.
    val showing =
        current?.destination?.place()
            ?: navController.previousBackStackEntry
                ?.destination
                ?.takeIf { style == NavigationStyle.Rail && current?.destination?.hasRoute(LoginRoute::class) == true }
                ?.place()

    /** The notebook a rename, move or delete was asked for, until its dialog is closed. */
    var managing by rememberSaveable(stateSaver = NotebookRequestSaver) { mutableStateOf<NotebookRequest?>(null) }
    var creatingIn by rememberSaveable(stateSaver = NewNotebookIn.Saver) { mutableStateOf<NewNotebookIn?>(null) }
    val notebookState = notebooks()
    val manage: (String, NotebookAction) -> Unit = { id, action ->
        when (action) {
            NotebookAction.NewInside -> creatingIn = NewNotebookIn(id)
            NotebookAction.TogglePin -> notebookState.onPin(id, id !in notebookState.pinned)
            else -> managing = NotebookRequest(id, action)
        }
    }

    /** The list's ways out; in a tag view, [tag], a new note starts with the tag and Back returns to the Tags screen. */
    fun notesNavigation(
        tag: String? = null,
        notebook: String? = null,
        onTagAction: (String, TagAction) -> Unit = { _, _ -> },
    ) = NotesNavigation(
        onOpenNote = { navController.navigate(EditorRoute(it)) },
        onCreateNote = { navController.navigate(EditorRoute(tag = tag, notebook = notebook)) },
        onCreateChecklist = {
            navController.navigate(EditorRoute(tag = tag, notebook = notebook, checklist = true))
        },
        onNewNotebook = { creatingIn = NewNotebookIn(notebook) },
        onOpenDrawer = openDrawer,
        onBack = { navController.popBackStack() },
        // From a notebook's path too: the Notebooks screen stays below, so Back goes there.
        onOpenNotebook = { navController.navigate(NotebookRoute(it)) { popUpTo<NotebooksRoute>() } },
        onNotebookAction = { id, action -> manage(id, action) },
        onTagAction = onTagAction,
    )

    /**
     * The notes list: on its own (the phone), or with the editor in a pane beside it (the desktop's rail), where the
     * rail's New note asks it, through [entry], for a new note.
     */
    val notesScreen: @Composable (NotesNavigation, String?, String?, NavBackStackEntry) -> Unit =
        { navigation, tag, notebook, entry ->
            when (style) {
                NavigationStyle.Drawer -> {
                    notes(navigation)
                }

                NavigationStyle.Rail -> {
                    val newNoteRequested by entry.savedStateHandle.getStateFlow(NEW_NOTE, false).collectAsState()
                    NotesWithEditor(
                        navigation =
                            NotesNavigation(
                                onOpenNote = navigation.onOpenNote,
                                onCreateNote = navigation.onCreateNote,
                                onOpenDrawer = navigation.onOpenDrawer,
                                onBack = navigation.onBack,
                                onOpenNotebook = navigation.onOpenNotebook,
                                onNotebookAction = navigation.onNotebookAction,
                                onTagAction = navigation.onTagAction,
                            ),
                        tag = tag,
                        notebook = notebook,
                        notes = notes,
                        newNoteRequested = newNoteRequested,
                        onNewNoteHandled = { entry.savedStateHandle[NEW_NOTE] = false },
                    )
                }
            }
        }

    /**
     * The rail's New note: in the notes list or a tag view, a note there (with the tag); anywhere else, in Notes, the
     * bottom of every back stack.
     */
    val onNewNote: () -> Unit = {
        val inList =
            current?.takeIf {
                it.destination.hasRoute(NotesRoute::class) ||
                    it.destination.hasRoute(TagRoute::class) ||
                    it.destination.hasRoute(NotebookRoute::class)
            }
        val entry =
            inList ?: run {
                navController.open(Place.Notes)
                navController.getBackStackEntry<NotesRoute>()
            }
        entry.savedStateHandle[NEW_NOTE] = true
    }

    val onSelect: (Place) -> Unit = { target ->
        scope.launch { drawerState.close() }
        // Tags is selected in a tag view too; picking it there goes back to the list of tags below.
        val inTagView = current?.destination?.hasRoute(TagRoute::class) == true
        val inNotebook = current?.destination?.hasRoute(NotebookRoute::class) == true
        when {
            target == Place.Tags && inTagView -> navController.popBackStack<TagsRoute>(inclusive = false)

            // Likewise a notebook's view: picking Notebooks there goes back to the tree.
            target == Place.Notebooks && inNotebook -> navController.popBackStack<NotebooksRoute>(inclusive = false)

            target != showing -> navController.open(target)
        }
    }
    val selectedNotebook =
        current?.takeIf { it.destination.hasRoute(NotebookRoute::class) }?.toRoute<NotebookRoute>()?.notebook
    NotebookManagement(
        request = managing,
        nav = notebookState,
        onDone = { managing = null },
        // A notebook deleted from its own view leaves that view: back to the Notebooks screen.
        onGone = { id -> if (id == selectedNotebook) navController.popBackStack<NotebooksRoute>(inclusive = false) },
    )
    creatingIn?.let { request ->
        val parentName = request.parentId?.let { id -> notebookState.rows.firstOrNull { it.id == id }?.name }
        NewNotebookDialog(
            parentName = parentName,
            onCreate = { name, description -> notebookState.onCreate(name, request.parentId, description) },
            onDismiss = { creatingIn = null },
        )
    }

    val screens: @Composable () -> Unit = {
        val moves = navMotion(fadesOnly = style == NavigationStyle.Rail)
        NavHost(
            navController = navController,
            startDestination = NotesRoute,
            // Behind both screens while one fades into the other: each is partly see-through then, and the window
            // behind them is white.
            modifier = Modifier.background(MaterialTheme.colorScheme.background),
            enterTransition = moves.enter,
            exitTransition = moves.exit,
            popEnterTransition = moves.popEnter,
            popExitTransition = moves.popExit,
        ) {
            when (style) {
                NavigationStyle.Drawer -> {
                    composable<LoginRoute> { login { navController.popBackStack() } }
                }

                // A centred dialog over the settings on the desktop. Esc and Cancel are its own, so it stays open
                // while signing in.
                NavigationStyle.Rail -> {
                    dialog<LoginRoute>(
                        dialogProperties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
                    ) { LoginDialogContent(onBack = { navController.popBackStack() }) }
                }
            }
            composable<NotesRoute> { entry -> notesScreen(notesNavigation(), null, null, entry) }
            composable<TagRoute> { entry ->
                val tag = entry.toRoute<TagRoute>().tag
                var tagRequest by rememberSaveable { mutableStateOf<String?>(null) }
                notesScreen(
                    notesNavigation(tag, onTagAction = { _, action -> tagRequest = action.name }),
                    tag,
                    null,
                    entry,
                )
                // Renaming or deleting the tag from its own view: back to its new name, or to the list of tags.
                tagRequest?.let { request ->
                    TagRequestDialogs(
                        tag = tag,
                        action = TagAction.valueOf(request),
                        onRenamed = { to -> navController.navigate(TagRoute(to)) { popUpTo<TagsRoute>() } },
                        onDeleted = { navController.popBackStack<TagsRoute>(inclusive = false) },
                        onDismiss = { tagRequest = null },
                    )
                }
            }
            composable<NotebooksRoute> {
                val navigation =
                    NotebooksNavigation(
                        onOpenNotebook = { navController.navigate(NotebookRoute(it)) { popUpTo<NotebooksRoute>() } },
                        onOpenDrawer = openDrawer,
                        onNew = { creatingIn = NewNotebookIn(null) },
                        onAction = manage,
                    )
                when (style) {
                    NavigationStyle.Drawer -> {
                        notebooksScreen(navigation, notebookState)
                    }

                    // The list pane holds the tree; a note opens in the pane beside it once a notebook shows its notes.
                    NavigationStyle.Rail -> {
                        ListWithEditor(newNoteTag = null) { notebooksScreen(navigation, notebookState) }
                    }
                }
            }
            composable<NotebookRoute> { entry ->
                val notebook = entry.toRoute<NotebookRoute>().notebook
                notesScreen(notesNavigation(notebook = notebook), null, notebook, entry)
            }
            composable<EditorRoute> {
                // A linked note opens over this one; Back comes back here.
                val openLinked: (Long, String?) -> Unit = { id, heading ->
                    navController.navigate(EditorRoute(id, heading = heading))
                }
                CompositionLocalProvider(LocalNoteOpener provides openLinked) {
                    editor { navController.popBackStack() }
                }
            }
            composable<ArchiveRoute> {
                when (style) {
                    NavigationStyle.Drawer -> {
                        archive(
                            ArchiveNavigation(
                                onOpenNote = { navController.navigate(EditorRoute(it)) },
                                onOpenDrawer = openDrawer,
                            ),
                        )
                    }

                    NavigationStyle.Rail -> {
                        ListWithEditor(newNoteTag = null) { openers ->
                            archive(ArchiveNavigation(onOpenNote = openers.onOpenNote, onOpenDrawer = openDrawer))
                        }
                    }
                }
            }
            composable<TrashRoute> { trash(openDrawer) }
            composable<TagsRoute> {
                val navigation =
                    TagsNavigation(onOpenTag = { navController.navigate(TagRoute(it)) }, onOpenDrawer = openDrawer)
                when (style) {
                    NavigationStyle.Drawer -> {
                        tags(navigation)
                    }

                    // The list pane holds the tags; a note opens in the pane beside it once a tag shows its notes.
                    NavigationStyle.Rail -> {
                        ListWithEditor(newNoteTag = null) { tags(navigation) }
                    }
                }
            }
            composable<SettingsRoute> { entry ->
                val setupRequested by entry.savedStateHandle.getStateFlow(OPEN_SETUP, false).collectAsState()
                settings(
                    SettingsNavigation(
                        onOpenDrawer = openDrawer,
                        onSignIn = { navController.navigate(LoginRoute) { launchSingleTop = true } },
                        setupRequested = setupRequested,
                        onSetupRequestHandled = { entry.savedStateHandle[OPEN_SETUP] = false },
                    ),
                )
            }
        }

        // The place chosen in Settings, gone to once as the app opens; Back from it leads to the notes.
        val start = LocalDisplayPrefs.current.startScreen
        var openedStart by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            if (!openedStart) {
                openedStart = true
                when (start) {
                    StartScreen.Notes -> Unit
                    StartScreen.Notebooks -> navController.open(Place.Notebooks)
                    StartScreen.Tags -> navController.open(Place.Tags)
                }
            }
        }
    }
    when (style) {
        NavigationStyle.Drawer -> {
            val sync = syncCard()
            AppDrawer(
                drawerState,
                showing,
                onSelect,
                wide,
                syncStatus = sync.status,
                onSync = sync.onSync,
                content = screens,
            )
        }

        NavigationStyle.Rail -> {
            // Ctrl+1 … 4 and Ctrl+, go to the places, as picking them in the rail does.
            OnShortcut(Shortcut.GoToNotes) { onSelect(Place.Notes) }
            OnShortcut(Shortcut.GoToArchive) { onSelect(Place.Archive) }
            OnShortcut(Shortcut.GoToTrash) { onSelect(Place.Trash) }
            OnShortcut(Shortcut.GoToTags) { onSelect(Place.Tags) }
            OnShortcut(Shortcut.GoToSettings) { onSelect(Place.Settings) }
            // Ctrl+N anywhere does what the rail's New note does; the notes list answers it itself while it shows.
            OnShortcut(Shortcut.NewNote) { onNewNote() }
            // The desktop's editor: its own bar, Split, floating formatting, and Save that keeps the note open.
            val rail = collectRailPreference()
            val sync = syncCard()
            // Dragging with the mouse onto the notebooks in the rail: a notebook into another, notes into one.
            val drag = remember { NotebookDragState() }
            drag.canDrop = { dragged, target -> canDropOnNotebook(notebookState.all, dragged, target) }
            drag.onDrop = { dragged, target ->
                val parent = (target as? DropTarget.OnNotebook)?.id
                when (dragged) {
                    is DragItem.NotebookItem -> {
                        managing = NotebookRequest(dragged.id, NotebookAction.Move, MoveTarget(parent))
                    }

                    is DragItem.NotesItem -> {
                        scope.launch { notebookState.onMoveNotes(dragged.ids, parent) }
                    }
                }
            }
            CompositionLocalProvider(
                LocalNotebookDrag provides drag,
                LocalDesktopEditor provides true,
                // The list's width beside a note, as the user dragged it, in Notes, Archive and Trash alike.
                LocalListPaneWidth provides rail.listPaneWidth,
            ) {
                AppRail(
                    modalState = railState,
                    selected = showing,
                    onSelect = onSelect,
                    syncStatus = sync.status,
                    onSync = sync.onSync,
                    onNewNote = onNewNote,
                    collapsed = rail.collapsed,
                    onCollapsedChange = rail.onCollapsedChange,
                    content = screens,
                )
                NotebookDragGhost(drag)
            }
        }
    }
    LaunchedEffect(authState) { navController.follow(authState) }
}

@Composable
private fun isWideWindow(): Boolean =
    currentWindowAdaptiveInfo().windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)

/** The top-level place this screen is (Tags for a tag view too), or null for any other screen. */
private fun NavDestination.place(): Place? =
    when {
        hasRoute(NotesRoute::class) -> Place.Notes
        hasRoute(NotebooksRoute::class) || hasRoute(NotebookRoute::class) -> Place.Notebooks
        hasRoute(ArchiveRoute::class) -> Place.Archive
        hasRoute(TrashRoute::class) -> Place.Trash
        hasRoute(TagsRoute::class) || hasRoute(TagRoute::class) -> Place.Tags
        hasRoute(SettingsRoute::class) -> Place.Settings
        else -> null
    }

/**
 * Goes to [place] from the drawer. Every place but the notes replaces whatever is above the notes, so there is at most
 * one (a tag view goes with the Tags screen below it, sign-in with the settings); the notes pop back to the start.
 */
private fun NavController.open(place: Place) {
    when (place) {
        Place.Notes -> popBackStack<NotesRoute>(inclusive = false)
        Place.Notebooks -> navigate(NotebooksRoute) { popUpTo<NotesRoute>() }
        Place.Archive -> navigate(ArchiveRoute) { popUpTo<NotesRoute>() }
        Place.Trash -> navigate(TrashRoute) { popUpTo<NotesRoute>() }
        Place.Tags -> navigate(TagsRoute) { popUpTo<NotesRoute>() }
        Place.Settings -> navigate(SettingsRoute) { popUpTo<NotesRoute>() }
    }
}

/**
 * Leaves the sign-in screen when [state] says it is done: signed in, or the server forgotten with "Change server", in
 * which case the screen below it (the settings) is asked to open the setup sheet. Every other screen stays as it is:
 * the notes do not depend on an account.
 */
private fun NavController.follow(state: AuthState) {
    val showing = currentDestination ?: return
    if (!showing.hasRoute(LoginRoute::class)) return
    when (state) {
        AuthState.SignedIn -> {
            popBackStack()
        }

        AuthState.NotConfigured -> {
            previousBackStackEntry?.savedStateHandle?.set(OPEN_SETUP, true)
            popBackStack()
        }

        AuthState.SignedOut -> {
            Unit
        }
    }
}

/** Set on the settings' entry when they should open the setup sheet. */
private const val OPEN_SETUP = "open_setup"

/** Set on the notes list's entry when the rail's New note is clicked. */
private const val NEW_NOTE = "new_note"

/**
 * The dialog for renaming or deleting the tag in view. It makes the Tags view model only when one is asked for, so a
 * tag view that never asks needs none.
 */
@Composable
private fun TagRequestDialogs(
    tag: String,
    action: TagAction,
    onRenamed: (String) -> Unit,
    onDeleted: () -> Unit,
    onDismiss: () -> Unit,
) {
    val viewModel: TagsViewModel =
        appViewModel { app -> TagsViewModel(createSavedStateHandle(), app.noteRepository, app.settingsStore) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (action) {
        TagAction.Rename -> {
            RenameTagDialog(
                tag = tag,
                existing = state.allTags,
                onRename = { to -> viewModel.rename(tag, to).also { renamed -> if (renamed) onRenamed(to) } },
                onDismiss = onDismiss,
            )
        }

        TagAction.Delete -> {
            DeleteTagDialog(
                tag = tag,
                onDelete = { viewModel.delete(tag).also { deleted -> if (deleted) onDeleted() } },
                onDismiss = onDismiss,
            )
        }
    }
}

/** A notebook to be named: [parentId] is the notebook it goes inside, or null for the top level. */
private class NewNotebookIn(
    val parentId: String?,
) {
    companion object {
        val Saver =
            androidx.compose.runtime.saveable.Saver<NewNotebookIn?, List<String>>(
                save = {
                    it?.let { request ->
                        listOf(
                            request.parentId.orEmpty(),
                            if (request.parentId ==
                                null
                            ) {
                                "top"
                            } else {
                                "in"
                            },
                        )
                    }
                },
                restore = { saved -> NewNotebookIn(saved[0].takeIf { saved[1] == "in" }) },
            )
    }
}

/** Keeps the notebook a dialog is about across the app being restored. */
private val NotebookRequestSaver =
    androidx.compose.runtime.saveable.Saver<NotebookRequest?, List<String>>(
        save = { request ->
            request?.let {
                listOf(
                    it.id,
                    it.action.name,
                    if (it.target ==
                        null
                    ) {
                        ""
                    } else {
                        "to"
                    },
                    it.target?.parentId.orEmpty(),
                )
            }
        },
        restore = { saved ->
            NotebookRequest(
                saved[0],
                NotebookAction.valueOf(saved[1]),
                MoveTarget(saved[3].ifEmpty { null }).takeIf { saved[2] == "to" },
            )
        },
    )

/**
 * Whether [dragged] may be let go on [target]. A notebook can go inside another (not inside itself or what is inside
 * it, nor where it is already) or to the top level (if it is not there); notes can go into any notebook.
 */
internal fun canDropOnNotebook(
    notebooks: List<Notebook>,
    dragged: DragItem,
    target: DropTarget,
): Boolean =
    when (dragged) {
        is DragItem.NotesItem -> {
            target is DropTarget.OnNotebook
        }

        is DragItem.NotebookItem -> {
            val notebook = notebooks.firstOrNull { it.id == dragged.id }
            val here = notebook?.parentId?.takeIf { parent -> notebooks.any { it.id == parent } }
            when (target) {
                DropTarget.TopLevel -> {
                    notebook != null && here != null
                }

                is DropTarget.OnNotebook -> {
                    notebook != null &&
                        target.id != dragged.id &&
                        target.id != here &&
                        target.id !in NotebookTree.descendantIds(notebooks, dragged.id)
                }
            }
        }
    }

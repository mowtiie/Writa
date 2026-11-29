package com.mowtiie.writa.navigation

import androidx.compose.material3.DrawerValue
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.window.core.layout.WindowSizeClass
import com.mowtiie.writa.feature.about.AboutDestination
import com.mowtiie.writa.feature.archive.ArchiveDestination
import com.mowtiie.writa.feature.auth.LoginDestination
import com.mowtiie.writa.feature.editor.EditorDestination
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.feature.notes.list.NotesDestination
import com.mowtiie.writa.feature.notes.list.NotesNavigation
import com.mowtiie.writa.feature.settings.SettingsDestination
import com.mowtiie.writa.feature.trash.TrashDestination
import kotlinx.coroutines.launch

/** Where the archive can lead. */
class ArchiveNavigation(
    val onOpenNote: (Long) -> Unit,
    val onOpenDrawer: () -> Unit,
)

/** Where the settings can lead. */
class SettingsNavigation(
    val onBack: () -> Unit,
    val onSignIn: () -> Unit,
    /**
     * The sign-in screen asked to change the server: the settings open the setup sheet, then call
     * [onSetupRequestHandled] so it is not opened again.
     */
    val setupRequested: Boolean = false,
    val onSetupRequestHandled: () -> Unit = {},
)

/**
 * The one navigation graph, inside the navigation drawer. Notes, Archive, Trash and the view of each tag are the top
 * level: the drawer switches between them, keeping at most one above the notes, so Back from any of them lands on the
 * notes and Back from the notes leaves the app. A tag view is the notes screen showing one tag. Settings and About are pushed like any other screen. Which drawer item is
 * selected follows the back stack.
 *
 * The app always starts on the notes: they are kept on this device, and a server is only
 * needed to back them up and sync them. Connecting one is a sheet in the settings, which moves on to signing in once
 * the server is saved. The graph follows [authState] from there: signing in returns to the settings, and changing the
 * server while signing in returns to them with the setup sheet open. Nothing is drawn until the state is known.
 */
@Composable
fun WritaNavHost(
    authState: AuthState?,
    login: @Composable (onBack: () -> Unit) -> Unit = { LoginDestination(onBack = it) },
    notes: @Composable (NotesNavigation) -> Unit = { NotesDestination(it) },
    drawerData: @Composable () -> DrawerData = { collectDrawerData() },
    tagChanges: @Composable () -> TagChanges = { rememberTagChanges() },
    /** Whether the window is wide enough (Material's "expanded", 840dp) for the drawer to stay open. */
    wide: Boolean = isWideWindow(),
    editor: @Composable (onClose: () -> Unit) -> Unit = { EditorDestination(onClose = it) },
    archive: @Composable (ArchiveNavigation) -> Unit = { ArchiveDestination(it.onOpenNote, it.onOpenDrawer) },
    trash: @Composable (onOpenDrawer: () -> Unit) -> Unit = { TrashDestination(onOpenDrawer = it) },
    settings: @Composable (SettingsNavigation) -> Unit = { SettingsDestination(it) },
    about: @Composable (onBack: () -> Unit) -> Unit = { AboutDestination(onBack = it) },
) {
    if (authState == null) return

    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }
    val current by navController.currentBackStackEntryAsState()
    val showing = current?.drawerItem()

    /** The list's ways out; in a tag view, [tag], a new note starts with the tag. */
    fun notesNavigation(tag: String? = null) =
        NotesNavigation(
            onOpenNote = { navController.navigate(EditorRoute(it)) },
            onCreateNote = { navController.navigate(EditorRoute(tag = tag)) },
            onOpenDrawer = openDrawer,
        )

    AppDrawer(
        drawerState = drawerState,
        selected = showing,
        data = drawerData(),
        tagChanges = tagChanges().following(navController, showing),
        wide = wide,
        onSelect = { target ->
            scope.launch { drawerState.close() }
            if (!target.isShowing(showing)) navController.open(target)
        },
    ) {
        NavHost(navController = navController, startDestination = NotesRoute) {
            composable<LoginRoute> { login { navController.popBackStack() } }
            composable<NotesRoute> { notes(notesNavigation()) }
            composable<TagRoute> { entry -> notes(notesNavigation(entry.toRoute<TagRoute>().tag)) }
            composable<EditorRoute> { editor { navController.popBackStack() } }
            composable<ArchiveRoute> {
                archive(
                    ArchiveNavigation(
                        onOpenNote = { navController.navigate(EditorRoute(it)) },
                        onOpenDrawer = openDrawer,
                    ),
                )
            }
            composable<TrashRoute> { trash(openDrawer) }
            composable<SettingsRoute> { entry ->
                val setupRequested by entry.savedStateHandle.getStateFlow(OPEN_SETUP, false).collectAsState()
                settings(
                    SettingsNavigation(
                        onBack = { navController.popBackStack() },
                        onSignIn = { navController.navigate(LoginRoute) { launchSingleTop = true } },
                        setupRequested = setupRequested,
                        onSetupRequestHandled = { entry.savedStateHandle[OPEN_SETUP] = false },
                    ),
                )
            }
            composable<AboutRoute> { about { navController.popBackStack() } }
        }
    }
    LaunchedEffect(authState) { navController.follow(authState) }
}

/**
 * [TagChanges] that keep a tag view in step: renaming the tag shown moves the view to the new name, and deleting it
 * goes back to all notes.
 */
private fun TagChanges.following(
    navController: NavController,
    showing: DrawerItem?,
) = TagChanges(
    rename = { from, to ->
        rename(from, to).also { done ->
            val name = Tags.clean(to)
            if (done && name.isNotEmpty() && showing is DrawerItem.Tagged && showing.sameTag(from)) {
                navController.navigate(TagRoute(name)) { popUpTo<NotesRoute>() }
            }
        }
    },
    delete = { tag ->
        delete(tag).also { done ->
            if (done && showing is DrawerItem.Tagged && showing.sameTag(tag)) {
                navController.popBackStack<NotesRoute>(inclusive = false)
            }
        }
    },
)

@Composable
private fun isWideWindow(): Boolean =
    currentWindowAdaptiveInfo().windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)

/** The top-level place or tag view this entry shows, or null for any other screen. */
private fun NavBackStackEntry.drawerItem(): DrawerItem? =
    when {
        destination.hasRoute(NotesRoute::class) -> DrawerItem.At(Place.Notes)
        destination.hasRoute(ArchiveRoute::class) -> DrawerItem.At(Place.Archive)
        destination.hasRoute(TrashRoute::class) -> DrawerItem.At(Place.Trash)
        destination.hasRoute(TagRoute::class) -> DrawerItem.Tagged(toRoute<TagRoute>().tag)
        else -> null
    }

private fun DrawerItem.isShowing(showing: DrawerItem?): Boolean =
    when (this) {
        is DrawerItem.At -> this == showing
        is DrawerItem.Tagged -> showing is DrawerItem.Tagged && showing.sameTag(tag)
    }

/**
 * Goes to [item] from the drawer. The archive, the trash and tag views replace whatever is above the notes, so there
 * is at most one; the notes pop back to the start. Settings and About are pushed on top.
 *
 * A tag view is never reused for another tag (no `launchSingleTop`): that would keep the old entry, and with it the
 * list's ViewModel, which read its tag when it was made.
 */
private fun NavController.open(item: DrawerItem) {
    when (item) {
        is DrawerItem.Tagged -> {
            navigate(TagRoute(item.tag)) { popUpTo<NotesRoute>() }
        }

        is DrawerItem.At -> {
            when (item.place) {
                Place.Notes -> popBackStack<NotesRoute>(inclusive = false)
                Place.Archive -> navigate(ArchiveRoute) { popUpTo<NotesRoute>() }
                Place.Trash -> navigate(TrashRoute) { popUpTo<NotesRoute>() }
                Place.Settings -> navigate(SettingsRoute) { launchSingleTop = true }
                Place.About -> navigate(AboutRoute) { launchSingleTop = true }
            }
        }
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

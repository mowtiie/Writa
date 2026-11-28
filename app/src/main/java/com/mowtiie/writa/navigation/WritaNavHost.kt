package com.mowtiie.writa.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.mowtiie.writa.feature.about.AboutDestination
import com.mowtiie.writa.feature.archive.ArchiveDestination
import com.mowtiie.writa.feature.auth.LoginDestination
import com.mowtiie.writa.feature.editor.EditorDestination
import com.mowtiie.writa.feature.notes.list.NotesDestination
import com.mowtiie.writa.feature.notes.list.NotesNavigation
import com.mowtiie.writa.feature.settings.SettingsDestination
import com.mowtiie.writa.feature.setup.SetupDestination
import com.mowtiie.writa.feature.trash.TrashDestination

/** Where the archive can lead. */
class ArchiveNavigation(
    val onOpenNote: (Long) -> Unit,
    val onBack: () -> Unit,
)

/** Where the settings can lead. */
class SettingsNavigation(
    val onBack: () -> Unit,
    /** Connecting a server, the first step towards backing up and syncing the notes. */
    val onConnectServer: () -> Unit,
    val onSignIn: () -> Unit,
)

/**
 * The one navigation graph. The app always starts on the notes: they are kept on this device, and a server is only
 * needed to back them up and sync them. Connecting one and signing in are reached from the settings, and the graph
 * follows [authState] from there: saving the server moves on to signing in, and signing in returns to where the user
 * came from. Nothing is drawn until the state is known.
 */
@Composable
fun WritaNavHost(
    authState: AuthState?,
    setup: @Composable (onBack: () -> Unit) -> Unit = { SetupDestination(onBack = it) },
    login: @Composable (onBack: () -> Unit) -> Unit = { LoginDestination(onBack = it) },
    notes: @Composable (NotesNavigation) -> Unit = { NotesDestination(it) },
    editor: @Composable (onClose: () -> Unit) -> Unit = { EditorDestination(onClose = it) },
    archive: @Composable (ArchiveNavigation) -> Unit = { ArchiveDestination(it.onOpenNote, it.onBack) },
    trash: @Composable (onBack: () -> Unit) -> Unit = { TrashDestination(onBack = it) },
    settings: @Composable (SettingsNavigation) -> Unit = { SettingsDestination(it) },
    about: @Composable (onBack: () -> Unit) -> Unit = { AboutDestination(onBack = it) },
) {
    if (authState == null) return

    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = NotesRoute) {
        composable<SetupRoute> { setup { navController.popBackStack() } }
        composable<LoginRoute> { login { navController.popBackStack() } }
        composable<NotesRoute> {
            notes(
                NotesNavigation(
                    onOpenNote = { navController.navigate(EditorRoute(it)) },
                    onCreateNote = { navController.navigate(EditorRoute()) },
                    onOpenArchive = { navController.navigate(ArchiveRoute) },
                    onOpenTrash = { navController.navigate(TrashRoute) },
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onOpenAbout = { navController.navigate(AboutRoute) },
                ),
            )
        }
        composable<EditorRoute> { editor { navController.popBackStack() } }
        composable<ArchiveRoute> {
            archive(
                ArchiveNavigation(
                    onOpenNote = { navController.navigate(EditorRoute(it)) },
                    onBack = { navController.popBackStack() },
                ),
            )
        }
        composable<TrashRoute> { trash { navController.popBackStack() } }
        composable<SettingsRoute> {
            settings(
                SettingsNavigation(
                    onBack = { navController.popBackStack() },
                    onConnectServer = { navController.navigate(SetupRoute) { launchSingleTop = true } },
                    onSignIn = { navController.navigate(LoginRoute) { launchSingleTop = true } },
                ),
            )
        }
        composable<AboutRoute> { about { navController.popBackStack() } }
    }
    LaunchedEffect(authState) { navController.follow(authState) }
}

/**
 * Moves on from the setup and sign-in screens when [state] says their step is done, and back to setup when the server
 * is forgotten while signing in. Every other screen stays as it is: the notes do not depend on an account.
 */
private fun NavController.follow(state: AuthState) {
    val showing = currentDestination ?: return
    when {
        showing.hasRoute(SetupRoute::class) && state != AuthState.NotConfigured -> {
            // The server was saved: signing in is next, and Back skips the finished setup.
            navigate(LoginRoute) { popUpTo<SetupRoute> { inclusive = true } }
        }

        showing.hasRoute(LoginRoute::class) && state == AuthState.SignedIn -> {
            popBackStack()
        }

        showing.hasRoute(LoginRoute::class) && state == AuthState.NotConfigured -> {
            // "Change server" on the sign-in screen.
            navigate(SetupRoute) { popUpTo<LoginRoute> { inclusive = true } }
        }
    }
}

package com.mowtiie.writa.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute

/** How one screen gives way to another: the transitions of the one `NavHost`. */
internal class NavMotion(
    val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition,
    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition,
    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition,
    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition,
)

/** Whether this screen is opened from a list (a note, a tag, a notebook, signing in), not a place of its own. */
private fun NavDestination.isOpened(): Boolean =
    hasRoute(EditorRoute::class) ||
        hasRoute(TagRoute::class) ||
        hasRoute(NotebookRoute::class) ||
        hasRoute(LoginRoute::class)

/**
 * On the phone, a screen opened from a list slides in forward and Back slides it out again (the back gesture draws
 * that as far as it has gone); between the drawer's places the old fades and the new grows in. The desktop's panes
 * only fade ([fadesOnly]).
 */
@Composable
internal fun navMotion(fadesOnly: Boolean): NavMotion {
    val motion = MaterialTheme.motionScheme
    val move = motion.defaultSpatialSpec<IntOffset>()
    val grow = motion.defaultSpatialSpec<Float>()
    val appear = motion.defaultEffectsSpec<Float>()
    val vanish = motion.fastEffectsSpec<Float>()

    val fadeThroughIn = if (fadesOnly) fadeIn(appear) else fadeIn(appear) + scaleIn(grow, initialScale = 0.92f)
    val fadeThroughOut = fadeOut(vanish)

    return NavMotion(
        enter = {
            if (!fadesOnly && targetState.destination.isOpened()) {
                slideInHorizontally(move) { it / SLIDE } + fadeIn(appear)
            } else {
                fadeThroughIn
            }
        },
        exit = {
            if (!fadesOnly && targetState.destination.isOpened()) {
                slideOutHorizontally(move) { -it / SLIDE } + fadeOut(vanish)
            } else {
                fadeThroughOut
            }
        },
        popEnter = {
            if (!fadesOnly && initialState.destination.isOpened()) {
                slideInHorizontally(move) { -it / SLIDE } + fadeIn(appear)
            } else {
                fadeThroughIn
            }
        },
        popExit = {
            if (!fadesOnly && initialState.destination.isOpened()) {
                slideOutHorizontally(move) { it / SLIDE } + fadeOut(vanish)
            } else {
                fadeThroughOut
            }
        },
    )
}

/** A screen slides a quarter of the width: far enough to say which way, while the fade does the rest. */
private const val SLIDE = 4

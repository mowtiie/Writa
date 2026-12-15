package com.mowtiie.writa.core.ui

import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.drawer_open
import com.mowtiie.writa.shared.generated.resources.ic_arrow_back
import com.mowtiie.writa.shared.generated.resources.ic_menu
import com.mowtiie.writa.shared.generated.resources.navigate_up
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The app's navigation drawer, provided around the screens that can open it; null where there is none. */
val LocalDrawerState = staticCompositionLocalOf<DrawerState?> { null }

/** True while the drawer stays open beside the screen (a wide window): there is nothing for ☰ to open. */
val LocalDrawerAlwaysShown = compositionLocalOf { false }

/** True while the sidebar beside the screens has New note, so a screen's own button for it is not needed. */
val LocalNewNoteInNavigation = compositionLocalOf { false }

/** True while the phone's bottom tabs are the navigation: the drawer is not used, and a notebook's view leads back. */
val LocalBottomTabs = compositionLocalOf { false }

/**
 * Where a screen reached from the bottom tabs' ⋮ menu (Archive, Trash, Settings) leads back to; null on the tabs'
 * own screens and wherever there is a drawer or a sidebar.
 */
val LocalNavigateUp = compositionLocalOf<(() -> Unit)?> { null }

/**
 * ☰, the top bar's way into the navigation drawer. When the drawer it opened closes again without leaving the
 * screen, focus comes back here, so keyboard and screen reader users carry on where they were. Nothing is shown while
 * the drawer is always open ([LocalDrawerAlwaysShown]).
 */
@Composable
fun DrawerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (LocalDrawerAlwaysShown.current) {
        // Under the bottom tabs there is no drawer; a screen off the tabs has ← instead.
        LocalNavigateUp.current?.let { up ->
            val label = stringResource(Res.string.navigate_up)
            TooltipIconButton(label = label, onClick = up, modifier = modifier) {
                Icon(painterResource(Res.drawable.ic_arrow_back), contentDescription = label)
            }
        }
        return
    }
    val drawer = LocalDrawerState.current
    val focus = remember { FocusRequester() }
    var opened by remember { mutableStateOf(false) }
    if (drawer != null) {
        LaunchedEffect(drawer) {
            snapshotFlow { drawer.isClosed && !drawer.isAnimationRunning }.collect { closed ->
                if (closed && opened) {
                    opened = false
                    focus.requestFocus()
                }
            }
        }
    }
    val label = stringResource(Res.string.drawer_open)
    TooltipIconButton(
        label = label,
        onClick = {
            opened = true
            onClick()
        },
        modifier = modifier.focusRequester(focus),
    ) {
        Icon(painterResource(Res.drawable.ic_menu), contentDescription = label)
    }
}

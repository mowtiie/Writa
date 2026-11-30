package com.mowtiie.writa.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalWideNavigationRail
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailState
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.LocalDrawerAlwaysShown
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.app_name
import com.mowtiie.writa.shared.generated.resources.drawer_item_with_count
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** How the app's top-level places are reached. */
enum class NavigationStyle {
    /** The phone's navigation drawer: open beside the screens from 840dp, behind ☰ below that. */
    Drawer,

    /**
     * The desktop's navigation rail: expanded with labels from 1200dp, icons only from 840dp, and a modal rail
     * behind ☰ below that.
     */
    Rail,
}

/** How the rail shows at a window width. */
internal enum class RailMode {
    Expanded,
    Collapsed,
    Modal,
    ;

    companion object {
        fun forWidth(width: Dp): RailMode =
            when {
                width >= ExpandedRailMinWidth -> Expanded
                width >= CollapsedRailMinWidth -> Collapsed
                else -> Modal
            }
    }
}

private val ExpandedRailMinWidth = 1200.dp
private val CollapsedRailMinWidth = 840.dp

/**
 * The desktop's navigation rail, around every screen as [AppDrawer] is on the phone. [selected] is the top-level place
 * showing, or null on any other screen (the editor, sign-in), which then fills the window with no rail at all.
 *
 * At 840dp and wider the rail stays beside the top-level screens, and ☰ is hidden. Narrower, ☰ opens [modalState]'s
 * rail over the screen, which a pick, Esc or a click outside closes. [content] keeps its place in every case, so
 * resizing the window keeps the screens and their state.
 */
@Composable
internal fun AppRail(
    modalState: WideNavigationRailState,
    selected: Place?,
    data: DrawerData,
    onSelect: (Place) -> Unit,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val mode = RailMode.forWidth(maxWidth)
        val docked = mode != RailMode.Modal && selected != null
        val dockedState = rememberWideNavigationRailState(WideNavigationRailValue.Collapsed)
        LaunchedEffect(mode) {
            dockedState.snapTo(
                if (mode ==
                    RailMode.Expanded
                ) {
                    WideNavigationRailValue.Expanded
                } else {
                    WideNavigationRailValue.Collapsed
                },
            )
        }
        LaunchedEffect(docked) { if (docked) modalState.snapTo(WideNavigationRailValue.Collapsed) }
        val scope = rememberCoroutineScope()

        Row(Modifier.fillMaxSize()) {
            if (docked) {
                val expanded = mode == RailMode.Expanded
                WideNavigationRail(
                    state = dockedState,
                    header = if (expanded) ({ RailTitle() }) else null,
                ) {
                    RailItems(selected, data, expanded, onSelect)
                }
            }
            Box(Modifier.weight(1f)) {
                CompositionLocalProvider(LocalDrawerAlwaysShown provides docked, content = content)
            }
        }
        if (!docked && selected != null) {
            ModalWideNavigationRail(
                state = modalState,
                hideOnCollapse = true,
                header = { RailTitle() },
            ) {
                RailItems(selected, data, railExpanded = true) { place ->
                    scope.launch { modalState.collapse() }
                    onSelect(place)
                }
            }
        }
    }
}

@Composable
private fun RailTitle() {
    Text(
        text = stringResource(Res.string.app_name),
        style = MaterialTheme.typography.titleLarge,
        fontFamily = FontFamily.Serif,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).semantics { heading() },
    )
}

@Composable
private fun RailItems(
    selected: Place?,
    data: DrawerData,
    railExpanded: Boolean,
    onSelect: (Place) -> Unit,
) {
    for (place in Place.entries) {
        val label = stringResource(place.label)
        // As in the drawer, only the notes are counted; the count is read out with the label.
        val count = data.noteCount.takeIf { place == Place.Notes && it > 0 }
        val description =
            count?.let { pluralStringResource(Res.plurals.drawer_item_with_count, it, label, it) } ?: label
        WideNavigationRailItem(
            selected = place == selected,
            onClick = { onSelect(place) },
            // Icons only in the collapsed rail, as decided for the desktop; the label is still read out.
            icon = { Icon(painterResource(place.icon), contentDescription = null) },
            label =
                if (railExpanded) {
                    {
                        Text(
                            if (count != null) "$label  $count" else label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    null
                },
            railExpanded = railExpanded,
            modifier = Modifier.semantics { contentDescription = description },
        )
    }
}

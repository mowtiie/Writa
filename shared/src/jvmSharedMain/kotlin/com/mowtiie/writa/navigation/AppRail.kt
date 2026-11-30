package com.mowtiie.writa.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalWideNavigationRail
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailState
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.LocalDrawerAlwaysShown
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.core.ui.theme.LocalSerifFont
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.app_name
import com.mowtiie.writa.shared.generated.resources.drawer_item_with_count
import com.mowtiie.writa.shared.generated.resources.drawer_open
import com.mowtiie.writa.shared.generated.resources.ic_menu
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

/** The label and count's width in the expanded rail, so the counts line up at the end. */
private val ExpandedLabelWidth = 140.dp
private val CollapsedRailMinWidth = 840.dp

/**
 * The desktop's navigation rail, around every screen as [AppDrawer] is on the phone. [selected] is the top-level place
 * showing, or null on any other screen (the editor, sign-in), which then fills the window with no rail at all.
 *
 * From 1200dp the rail stays beside the top-level screens, expanded with labels and counts. From 840dp it stays as
 * icons with small labels under them, and ≡ at its top opens the expanded rail over the screen ([modalState]).
 * Narrower, the screens' ☰ opens that rail. A pick, Esc or a click outside closes it. [content] keeps its place in every case, so
 * resizing the window keeps the screens and their state.
 */
@Composable
internal fun AppRail(
    modalState: WideNavigationRailState,
    selected: Place?,
    data: DrawerData,
    onSelect: (Place) -> Unit,
    /** What the sync card at the foot of the docked rail says; null while it is not known yet. */
    syncStatus: SyncStatus? = null,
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
        LaunchedEffect(mode) { if (mode == RailMode.Expanded) modalState.snapTo(WideNavigationRailValue.Collapsed) }
        val scope = rememberCoroutineScope()

        Row(Modifier.fillMaxSize()) {
            if (docked) {
                val expanded = mode == RailMode.Expanded
                // The places at the top; Settings (and, under it, the sync status) pinned at the bottom.
                // As wide as the rail itself, so what sits under it can fill that width.
                Column(
                    Modifier
                        .fillMaxHeight()
                        .width(IntrinsicSize.Max)
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    WideNavigationRail(
                        state = dockedState,
                        modifier = Modifier.weight(1f),
                        // Its own tone, so the navigation stands apart from the screens (frame 01's drawer).
                        colors =
                            WideNavigationRailDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            ),
                        header =
                            if (expanded) {
                                { RailTitle() }
                            } else {
                                { RailMenuButton { scope.launch { modalState.expand() } } }
                            },
                    ) {
                        RailItems(Place.content, selected, data, expanded, onSelect)
                    }
                    // Lined up with the items above: at their start when expanded, centred when not.
                    Column(
                        horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    ) {
                        RailItems(listOf(Place.Settings), selected, data, expanded, onSelect)
                        // Under Settings, at the very foot (frame 01); it opens the settings, where sync is set up.
                        syncStatus?.let { status ->
                            SyncCard(
                                status = status,
                                expanded = expanded,
                                onClick = { onSelect(Place.Settings) },
                                modifier =
                                    Modifier
                                        .padding(top = 12.dp)
                                        .then(
                                            if (expanded) {
                                                Modifier.padding(horizontal = 12.dp).fillMaxWidth()
                                            } else {
                                                Modifier
                                            },
                                        ),
                            )
                        }
                    }
                }
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            Box(Modifier.weight(1f)) {
                CompositionLocalProvider(LocalDrawerAlwaysShown provides docked, content = content)
            }
        }
        if (mode != RailMode.Expanded && selected != null) {
            ModalWideNavigationRail(
                state = modalState,
                hideOnCollapse = true,
                header = { RailTitle() },
            ) {
                RailItems(Place.content + Place.Settings, selected, data, railExpanded = true) { place ->
                    scope.launch { modalState.collapse() }
                    onSelect(place)
                }
            }
        }
    }
}

/** ≡ at the top of the medium window's rail: opens the expanded rail over the screen. */
@Composable
private fun RailMenuButton(onClick: () -> Unit) {
    val label = stringResource(Res.string.drawer_open)
    TooltipIconButton(label = label, onClick = onClick, modifier = Modifier.padding(start = 20.dp)) {
        Icon(painterResource(Res.drawable.ic_menu), contentDescription = label)
    }
}

@Composable
private fun RailTitle() {
    Text(
        text = stringResource(Res.string.app_name),
        style = MaterialTheme.typography.titleLarge,
        fontFamily = LocalSerifFont.current,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).semantics { heading() },
    )
}

@Composable
private fun RailItems(
    places: List<Place>,
    selected: Place?,
    data: DrawerData,
    railExpanded: Boolean,
    onSelect: (Place) -> Unit,
) {
    for (place in places) {
        val label = stringResource(place.label)
        // The count is read out with the label.
        val count =
            when (place) {
                Place.Notes -> data.noteCount
                Place.Archive -> data.archivedCount
                Place.Trash -> data.trashedCount
                Place.Tags -> data.tagCount
                else -> 0
            }.takeIf { it > 0 }
        val description =
            count?.let { pluralStringResource(Res.plurals.drawer_item_with_count, it, label, it) } ?: label
        WideNavigationRailItem(
            selected = place == selected,
            onClick = { onSelect(place) },
            icon = { Icon(painterResource(place.icon), contentDescription = null) },
            // Expanded, the label with the count at its end; collapsed, a small label under the icon (frame 06).
            label = {
                if (railExpanded && count != null) {
                    Row(Modifier.width(ExpandedLabelWidth), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(count.toString(), style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            railExpanded = railExpanded,
            modifier = Modifier.semantics { contentDescription = description },
        )
    }
}

package com.mowtiie.writa.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalWideNavigationRail
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailState
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.LocalDrawerAlwaysShown
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.drawer_close
import com.mowtiie.writa.shared.generated.resources.drawer_open
import com.mowtiie.writa.shared.generated.resources.editor_title_new
import com.mowtiie.writa.shared.generated.resources.ic_edit_square
import com.mowtiie.writa.shared.generated.resources.ic_menu
import com.mowtiie.writa.shared.generated.resources.ic_menu_open
import com.mowtiie.writa.shared.generated.resources.rail_collapse
import com.mowtiie.writa.shared.generated.resources.rail_expand
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** How the app's top-level places are reached. */
enum class NavigationStyle {
    /** The phone's navigation drawer: open beside the screens from 840dp, behind ☰ below that. */
    Drawer,

    /**
     * The desktop's navigation rail: expanded with labels from 1200dp (≡ keeps it to icons), icons only from 840dp,
     * and a modal rail behind ☰ below that.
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
 * From 1200dp the rail stays beside the top-level screens, expanded with labels, and ≡ at its top keeps it to icons
 * ([collapsed], remembered) or brings the labels back. From 840dp it stays as icons with small labels under them, and
 * ≡ opens the expanded rail over the screen ([modalState]). Narrower, the screens' ☰ opens that rail. A pick, ≡, Esc
 * or a click outside closes it. [content] keeps its place in every case, so resizing the window keeps the screens and
 * their state.
 */
@Composable
internal fun AppRail(
    modalState: WideNavigationRailState,
    selected: Place?,
    onSelect: (Place) -> Unit,
    /** What the sync card at the foot of the docked rail says; null while it is not known yet. */
    syncStatus: SyncStatus? = null,
    /** Syncs now, from a click on the sync card. */
    onSync: () -> Unit = {},
    /** New note, at the top of the rail under ≡; none when null. */
    onNewNote: (() -> Unit)? = null,
    /** The user keeps the rail to icons in a wide window. */
    collapsed: Boolean = false,
    onCollapsedChange: (Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val mode = RailMode.forWidth(maxWidth)
        val docked = mode != RailMode.Modal && selected != null
        val expanded = mode == RailMode.Expanded && !collapsed
        val dockedState = rememberWideNavigationRailState(WideNavigationRailValue.Collapsed)
        LaunchedEffect(expanded) {
            dockedState.snapTo(if (expanded) WideNavigationRailValue.Expanded else WideNavigationRailValue.Collapsed)
        }
        LaunchedEffect(mode) { if (mode == RailMode.Expanded) modalState.snapTo(WideNavigationRailValue.Collapsed) }
        val scope = rememberCoroutineScope()

        Row(Modifier.fillMaxSize()) {
            if (docked) {
                // The places at the top; Settings (and, under it, the sync status) pinned at the bottom.
                // As wide as the rail itself, so what sits under it can fill that width.
                Column(
                    Modifier
                        .fillMaxHeight()
                        .width(IntrinsicSize.Max)
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    // Where the places may be centred: under the header (≡ and the FAB), above the sync card. The rail
                    // lays its own content out from the top, so the places are laid over it instead.
                    var boxTop by remember { mutableFloatStateOf(0f) }
                    var headerBottom by remember { mutableFloatStateOf(0f) }
                    Box(Modifier.weight(1f).onGloballyPositioned { boxTop = it.positionInWindow().y }) {
                        WideNavigationRail(
                            state = dockedState,
                            modifier = Modifier.fillMaxSize(),
                            // Its own tone, so the navigation stands apart from the screens (frame 01's drawer).
                            colors =
                                WideNavigationRailDefaults.colors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                ),
                            // ≡ and, under it, New note: the rail's one action, a FAB (extended once the rail is) at
                            // the top, top-aligned with ≡ and above the destinations, whatever the screen. ≡ switches
                            // the rail between labels and icons in a wide window; narrower, it opens the expanded rail
                            // over the screen.
                            header = {
                                Column(
                                    Modifier.onGloballyPositioned {
                                        headerBottom = it.positionInWindow().y + it.size.height
                                    },
                                ) {
                                    when {
                                        mode != RailMode.Expanded -> {
                                            RailMenuButton(Res.string.drawer_open, Res.drawable.ic_menu) {
                                                scope.launch { modalState.expand() }
                                            }
                                        }

                                        expanded -> {
                                            RailMenuButton(Res.string.rail_collapse, Res.drawable.ic_menu_open) {
                                                onCollapsedChange(true)
                                            }
                                        }

                                        else -> {
                                            RailMenuButton(Res.string.rail_expand, Res.drawable.ic_menu) {
                                                onCollapsedChange(false)
                                            }
                                        }
                                    }
                                    onNewNote?.let { NewNoteButton(expanded, it) }
                                    // Room under the FAB, so the places never touch it, collapsed or not.
                                    Spacer(Modifier.height(16.dp))
                                }
                            },
                        ) {}
                        // The places in the middle of what is left under the header, Settings right after them.
                        val headerHeight =
                            with(LocalDensity.current) { (headerBottom - boxTop).coerceAtLeast(0f).toDp() }
                        Column(
                            Modifier.fillMaxSize().padding(top = headerHeight),
                            // The icon-only rail's items have their labels under them, so they need room between.
                            verticalArrangement =
                                Arrangement.spacedBy(if (expanded) 0.dp else 12.dp, Alignment.CenterVertically),
                        ) {
                            RailItems(Place.content + Place.Settings, selected, expanded, onSelect)
                        }
                    }
                    // Lined up with the items above: at their start when expanded, centred when not.
                    Column(
                        horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    ) {
                        // At the very foot (frame 01); a click syncs, or opens the settings to set sync up.
                        syncStatus?.let { status ->
                            SyncCard(
                                status = status,
                                expanded = expanded,
                                onClick = {
                                    when (syncCardAction(status)) {
                                        SyncCardAction.Sync -> onSync()
                                        SyncCardAction.OpenSettings -> onSelect(Place.Settings)
                                    }
                                },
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
                header = {
                    Column {
                        RailMenuButton(Res.string.drawer_close, Res.drawable.ic_menu_open) {
                            scope.launch { modalState.collapse() }
                        }
                        onNewNote?.let { newNote ->
                            NewNoteButton(expanded = true) {
                                scope.launch { modalState.collapse() }
                                newNote()
                            }
                        }
                    }
                },
            ) {
                RailItems(Place.content + Place.Settings, selected, railExpanded = true) { place ->
                    scope.launch { modalState.collapse() }
                    onSelect(place)
                }
            }
        }
    }
}

/** ≡ at the top of the rail, lined up with the items' icons. */
@Composable
private fun RailMenuButton(
    label: StringResource,
    icon: DrawableResource,
    onClick: () -> Unit,
) {
    val text = stringResource(label)
    TooltipIconButton(label = text, onClick = onClick, modifier = Modifier.padding(start = 24.dp)) {
        Icon(painterResource(icon), contentDescription = text)
    }
}

/**
 * New note under ≡: an extended button with its label in the expanded rail, the + alone in the icon-only one (its
 * label read out and shown on hover), lined up with the items.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewNoteButton(
    expanded: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(Res.string.editor_title_new)
    val modifier = Modifier.padding(start = 20.dp, top = 12.dp)
    // Nested in the rail, a FAB rests at level 0 (Material 3's guideline), its container colour doing the lifting.
    val flat = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
    if (expanded) {
        // The content form, so the label is the button's text (the icon-and-text form hides it from screen readers).
        ExtendedFloatingActionButton(onClick = onClick, modifier = modifier, elevation = flat) {
            Icon(painterResource(Res.drawable.ic_edit_square), contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Text(label)
        }
    } else {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Right),
            tooltip = { PlainTooltip { Text(label) } },
            state = rememberTooltipState(),
            modifier = modifier,
        ) {
            FloatingActionButton(onClick = onClick, elevation = flat) {
                Icon(painterResource(Res.drawable.ic_edit_square), contentDescription = label)
            }
        }
    }
}

@Composable
private fun RailItems(
    places: List<Place>,
    selected: Place?,
    railExpanded: Boolean,
    onSelect: (Place) -> Unit,
) {
    for (place in places) {
        val label = stringResource(place.label)
        WideNavigationRailItem(
            selected = place == selected,
            onClick = { onSelect(place) },
            // Outlined, and filled for the place showing, as Material's rail does.
            icon = {
                Icon(
                    painterResource(if (place == selected) place.selectedIcon else place.icon),
                    contentDescription = null,
                )
            },
            // Expanded, the label beside the icon; collapsed, a small label under it (frame 06).
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            railExpanded = railExpanded,
        )
    }
}

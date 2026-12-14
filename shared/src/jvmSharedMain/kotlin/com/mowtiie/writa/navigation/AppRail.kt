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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.LocalDrawerAlwaysShown
import com.mowtiie.writa.core.ui.RightClickItem
import com.mowtiie.writa.core.ui.RightClickMenu
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.feature.notes.TagPath
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.drawer_close
import com.mowtiie.writa.shared.generated.resources.drawer_open
import com.mowtiie.writa.shared.generated.resources.editor_title_new
import com.mowtiie.writa.shared.generated.resources.ic_edit_square
import com.mowtiie.writa.shared.generated.resources.ic_label
import com.mowtiie.writa.shared.generated.resources.ic_label_filled
import com.mowtiie.writa.shared.generated.resources.ic_menu
import com.mowtiie.writa.shared.generated.resources.ic_menu_open
import com.mowtiie.writa.shared.generated.resources.ic_pin_outline
import com.mowtiie.writa.shared.generated.resources.rail_collapse
import com.mowtiie.writa.shared.generated.resources.rail_expand
import com.mowtiie.writa.shared.generated.resources.tag_unpin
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
    pins: PinnedTags = PinnedTags(),
    /** The pinned tag whose view is showing, marked instead of its place. */
    selectedTag: String? = null,
    onSelectTag: (String) -> Unit = {},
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
        // Where the docked rail and the window end, for the room the pinned tags have.
        var railBottom by remember { mutableFloatStateOf(0f) }
        var windowBottom by remember { mutableFloatStateOf(0f) }

        Row(
            Modifier.fillMaxSize().onGloballyPositioned {
                windowBottom = it.positionInWindow().y + it.size.height
            },
        ) {
            if (docked) {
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
                        modifier =
                            Modifier.weight(1f).onGloballyPositioned {
                                railBottom = it.positionInWindow().y + it.size.height
                            },
                        // Its own tone, so the navigation stands apart from the screens (frame 01's drawer).
                        colors =
                            WideNavigationRailDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            ),
                        // ≡ alone at the top (the window's title names the app): in a wide window it switches the
                        // rail between labels and icons; narrower, it opens the expanded rail over the screen.
                        // Under it, New note: the rail's one action, there whatever the screen.
                        header = {
                            Column {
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
                            }
                        },
                    ) {
                        // Settings right after the places, as note apps list it.
                        val place = selected.takeIf { selectedTag == null }
                        RailItems(Place.content + Place.Settings, place, expanded, onSelect)
                        PinnedRailItems(pins, selectedTag, expanded, { railBottom }, onSelectTag)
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
                val marked = selected.takeIf { selectedTag == null }
                RailItems(Place.content + Place.Settings, marked, railExpanded = true) { place ->
                    scope.launch { modalState.collapse() }
                    onSelect(place)
                }
                PinnedRailItems(pins, selectedTag, railExpanded = true, bottom = { windowBottom }) { tag ->
                    scope.launch { modalState.collapse() }
                    onSelectTag(tag)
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
    if (expanded) {
        // The content form, so the label is the button's text (the icon-and-text form hides it from screen readers).
        ExtendedFloatingActionButton(onClick = onClick, modifier = modifier) {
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
            FloatingActionButton(onClick = onClick) {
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

/**
 * The pinned tags, under the places: the path (its own name alone under the icon of the icon-only rail), the tag icon,
 * filled while its view shows, and "Unpin" in its right-click menu. They scroll when there are more than fit.
 */
@Composable
private fun PinnedRailItems(
    pins: PinnedTags,
    selectedTag: String?,
    railExpanded: Boolean,
    /** Where the rail ends, in the window's pixels. */
    bottom: () -> Float,
    onSelect: (String) -> Unit,
) {
    if (pins.tags.isEmpty()) return
    val unpin = stringResource(Res.string.tag_unpin)
    var top by remember { mutableFloatStateOf(0f) }
    val room = with(LocalDensity.current) { (bottom() - top).coerceAtLeast(0f).toDp() }
    Column(
        // The rail offers each child its whole height, so the list is held to what is left below the places.
        Modifier
            .onGloballyPositioned { top = it.positionInWindow().y }
            .heightIn(max = room)
            .verticalScroll(rememberScrollState()),
    ) {
        Spacer(Modifier.height(12.dp))
        for (tag in pins.tags) {
            val shown = if (railExpanded) TagPath.shortened(tag) else TagPath.name(tag)
            RightClickMenu(listOf(RightClickItem(unpin, Res.drawable.ic_pin_outline) { pins.onUnpin(tag) })) {
                WideNavigationRailItem(
                    selected = tag == selectedTag,
                    onClick = { onSelect(tag) },
                    icon = {
                        Icon(
                            painterResource(
                                if (tag == selectedTag) Res.drawable.ic_label_filled else Res.drawable.ic_label,
                            ),
                            contentDescription = null,
                        )
                    },
                    label = {
                        Text(
                            shown,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier =
                                if (shown == tag) Modifier else Modifier.semantics { contentDescription = tag },
                        )
                    },
                    railExpanded = railExpanded,
                )
            }
        }
    }
}

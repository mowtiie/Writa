package com.mowtiie.writa.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.DividerGrip
import com.mowtiie.writa.core.ui.GripWidth
import com.mowtiie.writa.core.ui.LocalDrawerAlwaysShown
import com.mowtiie.writa.core.ui.LocalNewNoteInNavigation
import com.mowtiie.writa.core.ui.TooltipIconButton
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.drawer_close
import com.mowtiie.writa.shared.generated.resources.drawer_open
import com.mowtiie.writa.shared.generated.resources.editor_title_new
import com.mowtiie.writa.shared.generated.resources.ic_edit_square
import com.mowtiie.writa.shared.generated.resources.ic_menu
import com.mowtiie.writa.shared.generated.resources.ic_menu_open
import com.mowtiie.writa.shared.generated.resources.ic_pin_outline
import com.mowtiie.writa.shared.generated.resources.rail_collapse
import com.mowtiie.writa.shared.generated.resources.rail_expand
import com.mowtiie.writa.shared.generated.resources.sidebar_keep_open
import com.mowtiie.writa.shared.generated.resources.sidebar_resize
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
     * The desktop's sidebar: beside the screens from 840dp, its width set by dragging its edge and ≡ hiding it; hidden,
     * and in a narrower window, a modal sidebar behind ☰.
     */
    Rail,
}

/** The window width from which the sidebar can stay beside the screens. */
private val DockedMinWidth = 840.dp

/** The sidebar's standard width, and how far it can be dragged. */
private val StandardSidebarWidth = 240.dp
private val MinSidebarWidth = 200.dp
private val MaxSidebarWidth = 360.dp

/**
 * The desktop's sidebar, around every screen as [AppDrawer] is on the phone. [selected] is the top-level place showing,
 * or null on any other screen (the editor, sign-in), which then fills the window with no sidebar at all.
 *
 * From 840dp it stays beside the top-level screens, with the places, the pinned and recent notebooks and the whole
 * notebook tree. Its right edge drags to set its width ([sidebarWidth], remembered); ≡ at its top hides it
 * ([collapsed], remembered). Hidden, or in a narrower window, the screens' ☰ opens it over the screen ([modalState]);
 * a pick, ≡, Esc or a click outside closes it, and in a wide window it can be kept open again from its header.
 * [content] keeps its place in every case, so resizing the window keeps the screens and their state.
 */
@Composable
internal fun AppRail(
    modalState: WideNavigationRailState,
    selected: Place?,
    onSelect: (Place) -> Unit,
    /** What the sync card at the foot of the docked sidebar says; null while it is not known yet. */
    syncStatus: SyncStatus? = null,
    /** Syncs now, from a click on the sync card. */
    onSync: () -> Unit = {},
    /** New note, at the top of the sidebar under ≡; none when null. */
    onNewNote: (() -> Unit)? = null,
    /** The user hides the sidebar in a wide window. */
    collapsed: Boolean = false,
    onCollapsedChange: (Boolean) -> Unit = {},
    /** The sidebar's width as the user set it; null for the standard one. */
    sidebarWidth: Dp? = null,
    onSidebarWidthChange: (Dp?) -> Unit = {},
    notebooks: NotebookNav = NotebookNav(),
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val windowWidth = maxWidth
        val wide = windowWidth >= DockedMinWidth
        val docked = wide && !collapsed && selected != null
        LaunchedEffect(docked) { if (docked) modalState.snapTo(WideNavigationRailValue.Collapsed) }
        val scope = rememberCoroutineScope()
        // Where the window ends, for the room the notebooks have in the modal sidebar.
        var windowBottom by remember { mutableFloatStateOf(0f) }

        Row(
            Modifier.fillMaxSize().onGloballyPositioned {
                windowBottom = it.positionInWindow().y + it.size.height
            },
        ) {
            if (docked) {
                DockedSidebar(
                    width = sidebarWidth,
                    onWidthChange = onSidebarWidthChange,
                    maxWidth = windowWidth,
                    selected = selected,
                    onSelect = onSelect,
                    syncStatus = syncStatus,
                    onSync = onSync,
                    onNewNote = onNewNote,
                    onHide = { onCollapsedChange(true) },
                    notebooks = notebooks,
                )
            }
            Box(Modifier.weight(1f)) {
                CompositionLocalProvider(
                    LocalDrawerAlwaysShown provides docked,
                    LocalNewNoteInNavigation provides (docked && onNewNote != null),
                    content = content,
                )
            }
        }
        if (!docked && selected != null) {
            ModalWideNavigationRail(
                state = modalState,
                hideOnCollapse = true,
                header = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RailMenuButton(Res.string.drawer_close, Res.drawable.ic_menu_open) {
                                scope.launch { modalState.collapse() }
                            }
                            // Hidden in a wide window, it can be kept beside the screens again from here.
                            if (wide) {
                                val keep = stringResource(Res.string.sidebar_keep_open)
                                TooltipIconButton(
                                    label = keep,
                                    onClick = {
                                        scope.launch { modalState.collapse() }
                                        onCollapsedChange(false)
                                    },
                                ) {
                                    Icon(painterResource(Res.drawable.ic_pin_outline), contentDescription = keep)
                                }
                            }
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
                RailItems(
                    Place.content + Place.Settings,
                    selected.takeIf { notebooks.selectedId == null },
                    true,
                ) { place ->
                    scope.launch { modalState.collapse() }
                    onSelect(place)
                }
                ModalNotebooks(notebooks, bottom = { windowBottom }) { id ->
                    scope.launch { modalState.collapse() }
                    notebooks.onSelect(id)
                }
            }
        }
    }
}

/** The notebooks under the modal sidebar's places: they scroll within the room left below them. */
@Composable
private fun ModalNotebooks(
    nav: NotebookNav,
    /** Where the window ends, in its pixels. */
    bottom: () -> Float,
    onSelect: (String) -> Unit,
) {
    var top by remember { mutableFloatStateOf(0f) }
    val room = with(LocalDensity.current) { (bottom() - top).coerceAtLeast(0f).toDp() }
    Column(
        // The rail offers each child its whole height, so the tree is held to what is left below the places.
        Modifier
            .onGloballyPositioned { top = it.positionInWindow().y }
            .heightIn(max = room),
    ) {
        Spacer(Modifier.height(12.dp))
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            SidebarNotebooks(nav, onSelect)
        }
        LocalNotebookDrag.current?.let { TopLevelDropStrip(it) }
    }
}

/**
 * The sidebar beside the screens: ≡ and New note, the places, the notebooks (scrolling), the sync card. [width] is the
 * user's, or the standard one; a drag on its right edge sets it, and ← → on the edge too.
 */
@Composable
private fun DockedSidebar(
    width: Dp?,
    onWidthChange: (Dp?) -> Unit,
    maxWidth: Dp,
    selected: Place?,
    onSelect: (Place) -> Unit,
    syncStatus: SyncStatus?,
    onSync: () -> Unit,
    onNewNote: (() -> Unit)?,
    onHide: () -> Unit,
    notebooks: NotebookNav,
) {
    // A width not stored yet (the pointer's while dragging, or one just set) shows at once; once the stored one has
    // caught up with it, the stored one is used again.
    var pending by remember { mutableStateOf<Dp?>(null) }
    LaunchedEffect(width) { if ((width ?: StandardSidebarWidth) == pending) pending = null }
    // Never so wide that the screens beside it lose their room.
    val widest = (maxWidth - MinContentWidth).coerceIn(MinSidebarWidth, MaxSidebarWidth)
    val current = (pending ?: width ?: StandardSidebarWidth).coerceIn(MinSidebarWidth, widest)
    Box(Modifier.fillMaxHeight()) {
        Row(Modifier.fillMaxHeight()) {
            Column(
                Modifier
                    .fillMaxHeight()
                    .width(current)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    // Under Android's status and navigation bars (the desktop has none, so nothing changes there).
                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Vertical)),
            ) {
                Column {
                    RailMenuButton(Res.string.rail_collapse, Res.drawable.ic_menu_open, onHide)
                    onNewNote?.let { NewNoteButton(expanded = true, onClick = it) }
                }
                Spacer(Modifier.height(12.dp))
                // A notebook's view marks its own row, not Notes.
                val place = selected.takeIf { notebooks.selectedId == null }
                for (item in Place.content + Place.Settings) SidebarPlace(item, item == place) { onSelect(item) }
                HorizontalDivider(Modifier.padding(horizontal = 28.dp, vertical = 8.dp))
                // The tree scrolls; the strip for the top level stays under it, in sight however long the tree is.
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    SidebarNotebooks(notebooks, notebooks.onSelect)
                }
                LocalNotebookDrag.current?.let { TopLevelDropStrip(it) }
                syncStatus?.let { status ->
                    SyncCard(
                        status = status,
                        expanded = true,
                        onClick = {
                            when (syncCardAction(status)) {
                                SyncCardAction.Sync -> onSync()
                                SyncCardAction.OpenSettings -> onSelect(Place.Settings)
                            }
                        },
                        modifier =
                            Modifier
                                .padding(
                                    start = 12.dp,
                                    end = 12.dp,
                                    top = 12.dp,
                                    bottom = 16.dp,
                                ).fillMaxWidth(),
                    )
                }
            }
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        DividerGrip(
            width = current,
            range = MinSidebarWidth..widest,
            label = stringResource(Res.string.sidebar_resize),
            onDrag = { delta -> pending = ((pending ?: current) + delta).coerceIn(MinSidebarWidth, widest) },
            onDragStopped = { pending?.let(onWidthChange) },
            onSet = { set ->
                val clamped = set.coerceIn(MinSidebarWidth, widest)
                pending = clamped
                onWidthChange(clamped)
            },
            onReset = {
                pending = StandardSidebarWidth
                onWidthChange(null)
            },
            // Over the divider's line; nothing moves to make room for it.
            modifier = Modifier.offset(x = current - GripWidth / 2),
        )
    }
}

/** The room the screens beside the sidebar always keep. */
private val MinContentWidth = 560.dp

/** A place in the sidebar: its icon (filled for the place showing) and name, one line, the highlight across it. */
@Composable
private fun SidebarPlace(
    place: Place,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .padding(horizontal = 12.dp)
                .fillMaxWidth()
                .height(44.dp)
                .clip(CircleShape)
                .background(if (selected) colors.secondaryContainer else Color.Transparent)
                .selectable(selected = selected, role = Role.Tab, onClick = onClick)
                .padding(horizontal = 16.dp),
    ) {
        Icon(
            painterResource(if (selected) place.selectedIcon else place.icon),
            contentDescription = null,
            tint = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = stringResource(place.label),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.onSecondaryContainer else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp),
        )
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

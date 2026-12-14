package com.mowtiie.writa.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.LocalDrawerAlwaysShown
import com.mowtiie.writa.core.ui.LocalDrawerState
import com.mowtiie.writa.core.ui.theme.LocalSerifFont
import com.mowtiie.writa.feature.notes.TagPath
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.app_name
import com.mowtiie.writa.shared.generated.resources.drawer_archive
import com.mowtiie.writa.shared.generated.resources.drawer_notes
import com.mowtiie.writa.shared.generated.resources.drawer_settings
import com.mowtiie.writa.shared.generated.resources.drawer_tags
import com.mowtiie.writa.shared.generated.resources.drawer_trash
import com.mowtiie.writa.shared.generated.resources.ic_archive
import com.mowtiie.writa.shared.generated.resources.ic_archive_filled
import com.mowtiie.writa.shared.generated.resources.ic_delete
import com.mowtiie.writa.shared.generated.resources.ic_delete_filled
import com.mowtiie.writa.shared.generated.resources.ic_label
import com.mowtiie.writa.shared.generated.resources.ic_label_filled
import com.mowtiie.writa.shared.generated.resources.ic_more_vert
import com.mowtiie.writa.shared.generated.resources.ic_notes
import com.mowtiie.writa.shared.generated.resources.ic_notes_filled
import com.mowtiie.writa.shared.generated.resources.ic_settings
import com.mowtiie.writa.shared.generated.resources.ic_settings_filled
import com.mowtiie.writa.shared.generated.resources.tag_pinned_options
import com.mowtiie.writa.shared.generated.resources.tag_unpin
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * A place the drawer leads to. All are top-level: the drawer switches between them, and their screens show ☰.
 * [Settings] sits apart, at the bottom of the drawer and the rail.
 */
internal enum class Place(
    val label: StringResource,
    val icon: DrawableResource,
    /** The filled icon the desktop's rail shows for the place it is on. */
    val selectedIcon: DrawableResource,
) {
    Notes(Res.string.drawer_notes, Res.drawable.ic_notes, Res.drawable.ic_notes_filled),
    Archive(Res.string.drawer_archive, Res.drawable.ic_archive, Res.drawable.ic_archive_filled),
    Trash(Res.string.drawer_trash, Res.drawable.ic_delete, Res.drawable.ic_delete_filled),
    Tags(Res.string.drawer_tags, Res.drawable.ic_label, Res.drawable.ic_label_filled),
    Settings(Res.string.drawer_settings, Res.drawable.ic_settings, Res.drawable.ic_settings_filled),
    ;

    companion object {
        /** The places at the top of the navigation, above Settings. */
        val content = listOf(Notes, Archive, Trash, Tags)
    }
}

/**
 * The one navigation drawer, around every screen so it doesn't come and go with them. It opens only from ☰: a swipe
 * would fight the system Back gesture and the notes' own swipe. Once open, a swipe, Back or a tap outside closes it.
 * [selected] is the top-level place showing (Tags also in a tag view), or null on any other screen (the editor,
 * sign-in), where the drawer can't be used at all.
 *
 * In a [wide] window the drawer stays open beside the top-level screens instead, and ☰ is hidden; other screens (the
 * editor, sign-in) still fill the window. The modal drawer and [content] keep their place in either case, so
 * changing the window's width keeps the screens and their state.
 *
 * At its foot, under Settings, the sync card the desktop's rail has ([syncStatus]): a tap syncs ([onSync]), or opens
 * the settings while there is no account to sync with.
 */
@Composable
internal fun AppDrawer(
    drawerState: DrawerState,
    selected: Place?,
    onSelect: (Place) -> Unit,
    wide: Boolean = false,
    syncStatus: SyncStatus? = null,
    onSync: () -> Unit = {},
    pins: PinnedTags = PinnedTags(),
    /** The pinned tag whose view is showing, marked instead of its place. */
    selectedTag: String? = null,
    onSelectTag: (String) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val permanent = wide && selected != null
    LaunchedEffect(permanent) { if (permanent) drawerState.snapTo(DrawerValue.Closed) }
    val showing = drawerState.isOpen || drawerState.targetValue == DrawerValue.Open
    val items: @Composable () -> Unit = {
        DrawerItems(selected, onSelect, syncStatus, onSync, pins, selectedTag, onSelectTag)
    }
    Row(Modifier.fillMaxSize()) {
        if (permanent) {
            PermanentDrawerSheet(Modifier.width(PermanentWidth)) { items() }
        }
        Box(Modifier.weight(1f)) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = !permanent && selected != null && showing,
                drawerContent = {
                    // The sheet always stays, as the drawer is placed by its width: an empty drawer is 0 wide and
                    // would rest on screen. Only its items are left out while the permanent sheet shows them.
                    ModalDrawerSheet(drawerState) {
                        if (!permanent) items()
                    }
                },
            ) {
                CompositionLocalProvider(
                    LocalDrawerState provides drawerState,
                    LocalDrawerAlwaysShown provides permanent,
                    content = content,
                )
            }
        }
    }
}

/** Material's standard drawer width, also used for the drawer that stays open. */
private val PermanentWidth = 360.dp

@Composable
private fun DrawerItems(
    selected: Place?,
    onSelect: (Place) -> Unit,
    syncStatus: SyncStatus?,
    onSync: () -> Unit,
    pins: PinnedTags,
    selectedTag: String?,
    onSelectTag: (String) -> Unit,
) {
    // As the desktop's rail: the places, then Settings right after them (About is a group in the settings), the
    // pinned tags under those, and the sync card at the foot.
    Column(Modifier.fillMaxHeight().padding(bottom = 12.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(
                text = stringResource(Res.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                fontFamily = LocalSerifFont.current,
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp).semantics { heading() },
            )
            val place = selected.takeIf { selectedTag == null }
            for (item in Place.content + Place.Settings) PlaceItem(item, place, onSelect)
            if (pins.tags.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(horizontal = 28.dp, vertical = 8.dp))
                for (tag in pins.tags) {
                    PinnedItem(tag, tag == selectedTag, { onSelectTag(tag) }, { pins.onUnpin(tag) })
                }
            }
        }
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
                            NavigationDrawerItemDefaults.ItemPadding,
                        ).padding(top = 8.dp)
                        .fillMaxWidth(),
            )
        }
    }
}

/** A pinned tag: its path, the tag icon (filled while its view shows), and a menu to unpin it. */
@Composable
private fun PinnedItem(
    tag: String,
    selected: Boolean,
    onClick: () -> Unit,
    onUnpin: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val shown = TagPath.shortened(tag)
    val unpin = stringResource(Res.string.tag_unpin)
    val options = stringResource(Res.string.tag_pinned_options, tag)
    NavigationDrawerItem(
        label = {
            Text(
                shown,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (shown == tag) Modifier else Modifier.semantics { contentDescription = tag },
            )
        },
        icon = {
            Icon(
                painterResource(if (selected) Res.drawable.ic_label_filled else Res.drawable.ic_label),
                contentDescription = null,
            )
        },
        badge = {
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(painterResource(Res.drawable.ic_more_vert), contentDescription = options)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text(unpin) },
                        onClick = {
                            menu = false
                            onUnpin()
                        },
                    )
                }
            }
        },
        selected = selected,
        onClick = onClick,
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
    )
}

/** A drawer item: the place's icon (filled for the place showing, as the rail's) and name. */
@Composable
private fun PlaceItem(
    place: Place,
    selected: Place?,
    onSelect: (Place) -> Unit,
) {
    NavigationDrawerItem(
        label = { Text(stringResource(place.label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        icon = {
            Icon(painterResource(if (place == selected) place.selectedIcon else place.icon), contentDescription = null)
        },
        selected = place == selected,
        onClick = { onSelect(place) },
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
    )
}

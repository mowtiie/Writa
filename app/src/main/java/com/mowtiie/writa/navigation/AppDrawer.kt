package com.mowtiie.writa.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.R
import com.mowtiie.writa.core.ui.LocalDrawerAlwaysShown
import com.mowtiie.writa.core.ui.LocalDrawerState
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.feature.notes.ui.RevealAction
import com.mowtiie.writa.feature.notes.ui.SwipeToReveal

/** A place the drawer leads to. The first three are top-level: the drawer switches between them. */
internal enum class Place(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
) {
    Notes(R.string.drawer_notes, R.drawable.ic_notes),
    Archive(R.string.drawer_archive, R.drawable.ic_archive),
    Trash(R.string.drawer_trash, R.drawable.ic_delete),
    Settings(R.string.drawer_settings, R.drawable.ic_settings),
    About(R.string.drawer_about, R.drawable.ic_info),
}

/** What the drawer shows as selected, and what picking an item asks for: a place, or the view of one tag. */
internal sealed interface DrawerItem {
    data class At(
        val place: Place,
    ) : DrawerItem

    data class Tagged(
        val tag: String,
    ) : DrawerItem {
        /** Tags are told apart without case, as everywhere else. */
        fun sameTag(other: String) = Tags.key(tag) == Tags.key(other)
    }
}

/**
 * The one navigation drawer, around every screen so it doesn't come and go with them. It opens only from ☰: a swipe
 * would fight the system Back gesture and the notes' own swipe. Once open, a swipe, Back or a tap outside closes it.
 * [selected] is the top-level place or tag view showing, or null on any other screen, where the drawer can't be used
 * at all. [data]'s tags are listed under their own heading, which is left out when there are none.
 *
 * Swiping a tag towards its start reveals Rename and Delete, as swiping a note does; screen readers get them as the
 * tag's custom actions. [tagChanges] carries them out.
 *
 * In a [wide] window the drawer stays open beside the top-level screens instead, and ☰ is hidden; other screens (the
 * editor, Settings) still fill the window. The modal drawer and [content] keep their place in either case, so
 * changing the window's width keeps the screens and their state.
 */
@Composable
internal fun AppDrawer(
    drawerState: DrawerState,
    selected: DrawerItem?,
    data: DrawerData,
    tagChanges: TagChanges,
    onSelect: (DrawerItem) -> Unit,
    wide: Boolean = false,
    content: @Composable () -> Unit,
) {
    val permanent = wide && selected != null
    LaunchedEffect(permanent) { if (permanent) drawerState.snapTo(DrawerValue.Closed) }
    val showing = drawerState.isOpen || drawerState.targetValue == DrawerValue.Open
    Row(Modifier.fillMaxSize()) {
        if (permanent) {
            PermanentDrawerSheet(Modifier.width(PermanentWidth)) {
                DrawerItems(selected, data, tagChanges, drawerShowing = true, onSelect = onSelect)
            }
        }
        Box(Modifier.weight(1f)) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = !permanent && selected != null && showing,
                drawerContent = {
                    // The sheet always stays, as the drawer is placed by its width: an empty drawer is 0 wide and
                    // would rest on screen. Only its items are left out while the permanent sheet shows them.
                    ModalDrawerSheet(drawerState) {
                        if (!permanent) {
                            DrawerItems(selected, data, tagChanges, drawerShowing = showing, onSelect = onSelect)
                        }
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
    selected: DrawerItem?,
    data: DrawerData,
    tagChanges: TagChanges,
    drawerShowing: Boolean,
    onSelect: (DrawerItem) -> Unit,
) {
    // At most one tag is swiped open, and none once the drawer closes.
    var openTag by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(drawerShowing) { if (!drawerShowing) openTag = null }
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontFamily = FontFamily.Serif,
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp).semantics { heading() },
        )
        // Counts only where they help: the archive and the trash are rarely visited, and a number there is noise.
        PlaceItem(Place.Notes, selected, onSelect, count = data.noteCount)
        PlaceItem(Place.Archive, selected, onSelect)
        PlaceItem(Place.Trash, selected, onSelect)
        SectionDivider()
        if (data.tags.isNotEmpty()) {
            Text(
                text = stringResource(R.string.drawer_tags),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp).semantics { heading() },
            )
            for (tag in data.tags) {
                key(Tags.key(tag.name)) {
                    TagItem(
                        tag = tag,
                        selected = (selected as? DrawerItem.Tagged)?.sameTag(tag.name) == true,
                        closeRequested = openTag != tag.name,
                        onOpened = { openTag = tag.name },
                        onSelect = { onSelect(DrawerItem.Tagged(tag.name)) },
                        onRename = {
                            openTag = null
                            renaming = tag.name
                        },
                        onDelete = {
                            openTag = null
                            deleting = tag.name
                        },
                    )
                }
            }
            SectionDivider()
        }
        PlaceItem(Place.Settings, selected, onSelect)
        PlaceItem(Place.About, selected, onSelect)
    }

    renaming?.let { tag ->
        RenameTagDialog(
            tag = tag,
            existing = data.tags.map { it.name },
            onRename = { to -> tagChanges.rename(tag, to) },
            onDismiss = { renaming = null },
        )
    }
    deleting?.let { tag ->
        DeleteTagDialog(tag = tag, onDelete = { tagChanges.delete(tag) }, onDismiss = { deleting = null })
    }
}

/** A tag in the drawer: swiped towards its start it shows Rename and Delete; a tap while it's open closes it. */
@Composable
private fun TagItem(
    tag: DrawerTag,
    selected: Boolean,
    closeRequested: Boolean,
    onOpened: () -> Unit,
    onSelect: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val rename = stringResource(R.string.tag_rename)
    val delete = stringResource(R.string.tag_delete)
    SwipeToReveal(
        actions = listOf(RevealAction(rename, R.drawable.ic_edit, onRename)),
        primary = RevealAction(delete, R.drawable.ic_delete, onDelete),
        closeRequested = closeRequested,
        onOpened = onOpened,
        inPlace = true,
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
    ) { moved, close ->
        Item(
            label = tag.name,
            icon = R.drawable.ic_label,
            selected = selected,
            onClick = { if (moved) close() else onSelect() },
            count = tag.count,
            moved = moved,
            padded = false,
            modifier =
                Modifier.semantics {
                    customActions =
                        listOf(
                            CustomAccessibilityAction(rename) {
                                onRename()
                                true
                            },
                            CustomAccessibilityAction(delete) {
                                onDelete()
                                true
                            },
                        )
                },
        )
    }
}

@Composable
private fun SectionDivider() = HorizontalDivider(Modifier.padding(horizontal = 28.dp, vertical = 8.dp))

@Composable
private fun PlaceItem(
    place: Place,
    selected: DrawerItem?,
    onSelect: (DrawerItem) -> Unit,
    count: Int? = null,
) = Item(
    label = stringResource(place.label),
    icon = place.icon,
    selected = selected == DrawerItem.At(place),
    onClick = { onSelect(DrawerItem.At(place)) },
    count = count,
)

/**
 * A drawer item; a [count] above zero shows at its end and is read out with the label ("home, 5 notes"). While
 * [moved] by a swipe it gets a filled background, so the buttons behind it don't show through.
 */
@Composable
private fun Item(
    label: String,
    @DrawableRes icon: Int,
    selected: Boolean,
    onClick: () -> Unit,
    count: Int? = null,
    moved: Boolean = false,
    padded: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val shown = count?.takeIf { it > 0 }
    val description = shown?.let { pluralStringResource(R.plurals.drawer_item_with_count, it, label, it) }
    NavigationDrawerItem(
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        icon = { Icon(painterResource(icon), contentDescription = null) },
        badge = shown?.let { { Text(it.toString()) } },
        selected = selected,
        onClick = onClick,
        colors =
            if (moved) {
                NavigationDrawerItemDefaults.colors(
                    unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            } else {
                NavigationDrawerItemDefaults.colors()
            },
        modifier =
            modifier
                .then(if (padded) Modifier.padding(NavigationDrawerItemDefaults.ItemPadding) else Modifier)
                .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
    )
}

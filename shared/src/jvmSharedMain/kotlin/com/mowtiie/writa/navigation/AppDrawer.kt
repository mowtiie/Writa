package com.mowtiie.writa.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.LocalDrawerAlwaysShown
import com.mowtiie.writa.core.ui.LocalDrawerState
import com.mowtiie.writa.core.ui.theme.LocalSerifFont
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.app_name
import com.mowtiie.writa.shared.generated.resources.drawer_archive
import com.mowtiie.writa.shared.generated.resources.drawer_item_with_count
import com.mowtiie.writa.shared.generated.resources.drawer_notes
import com.mowtiie.writa.shared.generated.resources.drawer_settings
import com.mowtiie.writa.shared.generated.resources.drawer_tags
import com.mowtiie.writa.shared.generated.resources.drawer_trash
import com.mowtiie.writa.shared.generated.resources.ic_archive
import com.mowtiie.writa.shared.generated.resources.ic_delete
import com.mowtiie.writa.shared.generated.resources.ic_label
import com.mowtiie.writa.shared.generated.resources.ic_notes
import com.mowtiie.writa.shared.generated.resources.ic_settings
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A place the drawer leads to. All are top-level: the drawer switches between them, and their screens show ☰.
 * [Settings] sits apart, at the bottom of the drawer and the rail.
 */
internal enum class Place(
    val label: StringResource,
    val icon: DrawableResource,
) {
    Notes(Res.string.drawer_notes, Res.drawable.ic_notes),
    Archive(Res.string.drawer_archive, Res.drawable.ic_archive),
    Trash(Res.string.drawer_trash, Res.drawable.ic_delete),
    Tags(Res.string.drawer_tags, Res.drawable.ic_label),
    Settings(Res.string.drawer_settings, Res.drawable.ic_settings),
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
 */
@Composable
internal fun AppDrawer(
    drawerState: DrawerState,
    selected: Place?,
    data: DrawerData,
    onSelect: (Place) -> Unit,
    wide: Boolean = false,
    content: @Composable () -> Unit,
) {
    val permanent = wide && selected != null
    LaunchedEffect(permanent) { if (permanent) drawerState.snapTo(DrawerValue.Closed) }
    val showing = drawerState.isOpen || drawerState.targetValue == DrawerValue.Open
    Row(Modifier.fillMaxSize()) {
        if (permanent) {
            PermanentDrawerSheet(Modifier.width(PermanentWidth)) { DrawerItems(selected, data, onSelect) }
        }
        Box(Modifier.weight(1f)) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = !permanent && selected != null && showing,
                drawerContent = {
                    // The sheet always stays, as the drawer is placed by its width: an empty drawer is 0 wide and
                    // would rest on screen. Only its items are left out while the permanent sheet shows them.
                    ModalDrawerSheet(drawerState) {
                        if (!permanent) DrawerItems(selected, data, onSelect)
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
    data: DrawerData,
    onSelect: (Place) -> Unit,
) {
    // The places scroll; Settings stays at the bottom, apart from them (About is a group in the settings).
    Column(Modifier.fillMaxHeight().padding(bottom = 12.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(
                text = stringResource(Res.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                fontFamily = LocalSerifFont.current,
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp).semantics { heading() },
            )
            // Counts only where they help: the archive and the trash are rarely visited, and a number there is noise.
            PlaceItem(Place.Notes, selected, onSelect, count = data.noteCount)
            PlaceItem(Place.Archive, selected, onSelect)
            PlaceItem(Place.Trash, selected, onSelect)
            SectionDivider()
            PlaceItem(Place.Tags, selected, onSelect)
        }
        SectionDivider()
        PlaceItem(Place.Settings, selected, onSelect)
    }
}

@Composable
private fun SectionDivider() = HorizontalDivider(Modifier.padding(horizontal = 28.dp, vertical = 8.dp))

/** A drawer item; a [count] above zero shows at its end and is read out with the label ("Notes, 5 notes"). */
@Composable
private fun PlaceItem(
    place: Place,
    selected: Place?,
    onSelect: (Place) -> Unit,
    count: Int? = null,
) {
    val label = stringResource(place.label)
    val shown = count?.takeIf { it > 0 }
    val description = shown?.let { pluralStringResource(Res.plurals.drawer_item_with_count, it, label, it) }
    NavigationDrawerItem(
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        icon = { Icon(painterResource(place.icon), contentDescription = null) },
        badge = shown?.let { { Text(it.toString()) } },
        selected = place == selected,
        onClick = { onSelect(place) },
        modifier =
            Modifier
                .padding(NavigationDrawerItemDefaults.ItemPadding)
                .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
    )
}

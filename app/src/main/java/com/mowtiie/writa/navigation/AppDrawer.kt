package com.mowtiie.writa.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.R
import com.mowtiie.writa.core.ui.LocalDrawerState
import com.mowtiie.writa.feature.notes.Tags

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
 * at all. [tags] are listed under their own heading, which is left out when there are none.
 */
@Composable
internal fun AppDrawer(
    drawerState: DrawerState,
    selected: DrawerItem?,
    tags: List<String>,
    onSelect: (DrawerItem) -> Unit,
    content: @Composable () -> Unit,
) {
    val showing = drawerState.isOpen || drawerState.targetValue == DrawerValue.Open
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = selected != null && showing,
        drawerContent = {
            ModalDrawerSheet(drawerState) {
                DrawerItems(selected, tags, onSelect)
            }
        },
    ) {
        CompositionLocalProvider(LocalDrawerState provides drawerState, content = content)
    }
}

@Composable
private fun DrawerItems(
    selected: DrawerItem?,
    tags: List<String>,
    onSelect: (DrawerItem) -> Unit,
) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontFamily = FontFamily.Serif,
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp).semantics { heading() },
        )
        for (place in listOf(Place.Notes, Place.Archive, Place.Trash)) PlaceItem(place, selected, onSelect)
        SectionDivider()
        if (tags.isNotEmpty()) {
            Text(
                text = stringResource(R.string.drawer_tags),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp).semantics { heading() },
            )
            for (tag in tags) {
                Item(
                    label = tag,
                    icon = R.drawable.ic_label,
                    selected = (selected as? DrawerItem.Tagged)?.sameTag(tag) == true,
                    onClick = { onSelect(DrawerItem.Tagged(tag)) },
                )
            }
            SectionDivider()
        }
        for (place in listOf(Place.Settings, Place.About)) PlaceItem(place, selected, onSelect)
    }
}

@Composable
private fun SectionDivider() = HorizontalDivider(Modifier.padding(horizontal = 28.dp, vertical = 8.dp))

@Composable
private fun PlaceItem(
    place: Place,
    selected: DrawerItem?,
    onSelect: (DrawerItem) -> Unit,
) = Item(
    label = stringResource(place.label),
    icon = place.icon,
    selected = selected == DrawerItem.At(place),
    onClick = { onSelect(DrawerItem.At(place)) },
)

@Composable
private fun Item(
    label: String,
    @DrawableRes icon: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    NavigationDrawerItem(
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        icon = { Icon(painterResource(icon), contentDescription = null) },
        selected = selected,
        onClick = onClick,
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
    )
}

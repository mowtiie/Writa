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
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.R
import com.mowtiie.writa.core.ui.LocalDrawerState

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

/**
 * The one navigation drawer, around every screen so it doesn't come and go with them. It opens only from ☰: a swipe
 * would fight the system Back gesture and the notes' own swipe. Once open, a swipe, Back or a tap outside closes it.
 * [selected] is the top-level place showing, or null on any other screen, where the drawer can't be used at all.
 */
@Composable
internal fun AppDrawer(
    drawerState: DrawerState,
    selected: Place?,
    onSelect: (Place) -> Unit,
    content: @Composable () -> Unit,
) {
    val showing = drawerState.isOpen || drawerState.targetValue == DrawerValue.Open
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = selected != null && showing,
        drawerContent = {
            ModalDrawerSheet(drawerState) {
                DrawerItems(selected, onSelect)
            }
        },
    ) {
        CompositionLocalProvider(LocalDrawerState provides drawerState, content = content)
    }
}

@Composable
private fun DrawerItems(
    selected: Place?,
    onSelect: (Place) -> Unit,
) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontFamily = FontFamily.Serif,
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp).semantics { heading() },
        )
        for (place in listOf(Place.Notes, Place.Archive, Place.Trash)) DrawerItem(place, selected, onSelect)
        HorizontalDivider(Modifier.padding(horizontal = 28.dp, vertical = 8.dp))
        for (place in listOf(Place.Settings, Place.About)) DrawerItem(place, selected, onSelect)
    }
}

@Composable
private fun DrawerItem(
    place: Place,
    selected: Place?,
    onSelect: (Place) -> Unit,
) {
    NavigationDrawerItem(
        label = { Text(stringResource(place.label)) },
        icon = { Icon(painterResource(place.icon), contentDescription = null) },
        selected = place == selected,
        onClick = { onSelect(place) },
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
    )
}

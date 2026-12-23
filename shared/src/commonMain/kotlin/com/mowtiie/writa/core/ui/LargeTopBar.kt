package com.mowtiie.writa.core.ui

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable

/**
 * The phone's bar over a place of its own (Notebooks, Tags, Archive, Trash, Settings): a large title that folds into
 * the bar as the list scrolls. Give it an exit-until-collapsed [scrollBehavior], and the screen its connection.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LargeTopBar(
    title: String,
    scrollBehavior: TopAppBarScrollBehavior,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    MediumFlexibleTopAppBar(
        title = { TopBarTitle(title) },
        navigationIcon = navigationIcon,
        actions = actions,
        colors = columnTopBarColors(),
        scrollBehavior = scrollBehavior,
    )
}

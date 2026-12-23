package com.mowtiie.writa.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/*
 * The parts of Material 3 Expressive that are still experimental, kept here so that a change in them is a change in
 * one file.
 */

/** Something is loading: shapes turning into each other. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Loading(modifier: Modifier = Modifier) = LoadingIndicator(modifier)

/**
 * [content], a list, that syncs when pulled down, while [enabled]; the indicator stays while [syncing]. Screen readers
 * can't pull: give them the same as an action ([syncAction]).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PullToSync(
    enabled: Boolean,
    syncing: Boolean,
    onSync: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = enabled && syncing,
        onRefresh = onSync,
        state = state,
        enabled = enabled,
        modifier = modifier,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = state,
                isRefreshing = enabled && syncing,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
        content = content,
    )
}

/** "Sync now" (the [label]) among what a screen reader can do with this, when [onSync] is not null. */
fun Modifier.syncAction(
    label: String,
    onSync: (() -> Unit)?,
): Modifier =
    if (onSync == null) {
        this
    } else {
        semantics {
            customActions =
                listOf(
                    CustomAccessibilityAction(label) {
                        onSync()
                        true
                    },
                )
        }
    }

/** The icon over an empty screen's words, on a soft cookie shape. Decoration only. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EmptyIcon(
    icon: DrawableResource,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .size(112.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, MaterialShapes.Cookie9Sided.toShape()),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(48.dp),
        )
    }
}

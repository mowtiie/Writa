package com.mowtiie.writa.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** The window width (beside the rail) from which a list and its detail sit side by side. */
val TwoPaneMinWidth = 720.dp

/** The list's width beside its detail: Material's list pane width. */
val ListPaneWidth = 360.dp

/**
 * The desktop's list and detail (Notes, Archive, Trash). From [TwoPaneMinWidth] the [list] sits in a pane of
 * [ListPaneWidth], a tone darker, beside the [detail] when [detailOpen] or the [empty] hint when not. Narrower, the
 * open detail fills the window, and the list does when nothing is open. The list keeps its place either way, so it
 * keeps its scroll and search.
 */
@Composable
fun ListDetailPanes(
    detailOpen: Boolean,
    list: @Composable () -> Unit,
    detail: @Composable () -> Unit,
    empty: @Composable () -> Unit,
) {
    // The screens draw their own backgrounds; the empty pane and the divider need the app's below them.
    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val twoPane = maxWidth >= TwoPaneMinWidth
        Row(Modifier.fillMaxSize()) {
            if (twoPane || !detailOpen) {
                Box(if (twoPane) Modifier.width(ListPaneWidth).fillMaxHeight() else Modifier.weight(1f)) {
                    CompositionLocalProvider(
                        // Beside the detail, a tone darker, so the two read as two panes (frame 01).
                        LocalPaneColor provides if (twoPane) MaterialTheme.colorScheme.surfaceContainerLow else null,
                        content = list,
                    )
                }
            }
            if (twoPane) VerticalDivider()
            if (twoPane || detailOpen) {
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    if (detailOpen) detail() else empty()
                }
            }
        }
    }
}

/** The hint in an empty detail pane. */
@Composable
fun PaneHint(text: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

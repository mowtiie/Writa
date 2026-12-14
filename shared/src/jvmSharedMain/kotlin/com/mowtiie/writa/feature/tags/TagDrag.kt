package com.mowtiie.writa.feature.tags

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.OnShortcut
import com.mowtiie.writa.core.ui.Shortcut
import com.mowtiie.writa.feature.notes.TagPath
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.tag_move_drop_top
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * A tag of the tree being dragged with the mouse, onto another tag to go under it or onto the strip at the foot of
 * the list to go to the top level. [rows] are the list's, in its order.
 */
internal class TagDragState(
    private val listState: LazyListState,
    private val rows: () -> List<TagEntry>,
) {
    /** The tag being dragged; null when none is. */
    var from by mutableStateOf<String?>(null)
        private set
    var position by mutableStateOf(Offset.Zero)
        private set
    var height by mutableStateOf(0)

    /** How tall the strip for the top level is, in pixels. */
    var stripHeight = 0f

    private val overStrip: Boolean get() = position.y >= height - stripHeight && position.y <= height

    /** Whether letting go now would take the dragged tag to the top level. */
    val toTop: Boolean get() = from?.let { TagPath.canMove(it, null) } == true && overStrip

    /** The tag the dragged one would go under, if let go now. */
    val target: String?
        get() {
            val dragged = from ?: return null
            if (overStrip) return null
            return tagAt(position.y)?.takeIf { TagPath.canMove(dragged, it) }
        }

    fun tagAt(y: Float): String? {
        val layout = listState.layoutInfo
        val inList = y + layout.viewportStartOffset
        val item = layout.visibleItemsInfo.firstOrNull { inList >= it.offset && inList < it.offset + it.size }
        return item?.let { rows().getOrNull(it.index)?.tag?.name }
    }

    fun start(
        tag: String,
        at: Offset,
    ) {
        position = at
        from = tag
    }

    fun moveTo(at: Offset) {
        position = at
    }

    fun end() {
        from = null
    }
}

/**
 * Lets the mouse drag the rows of the list under this; [onDrop] gets the dragged tag and the one it was dropped on
 * (null for the top level). A click stays a click: a drag starts only once the pointer has moved.
 */
internal fun Modifier.draggableTags(
    drag: TagDragState,
    onDrop: (tag: String, parent: String?) -> Unit,
): Modifier =
    onSizeChanged { drag.height = it.height }
        .pointerInput(drag) {
            awaitEachGesture {
                // The first pass, ahead of the row: once it is a drag, the row must not take it for a click.
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (down.type != PointerType.Mouse || !currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
                val tag = drag.tagAt(down.position.y) ?: return@awaitEachGesture
                var started = false
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!started &&
                            change.pressed &&
                            (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                        ) {
                            started = true
                            drag.start(tag, change.position)
                        }
                        if (started) {
                            change.consume()
                            // Esc ends the drag while the button is still down.
                            if (change.pressed) drag.moveTo(change.position)
                        }
                        if (!change.pressed) {
                            val dragged = drag.from
                            if (started && dragged != null) {
                                val parent = drag.target
                                if (parent != null || drag.toTop) onDrop(dragged, parent)
                            }
                            break
                        }
                    }
                } finally {
                    drag.end()
                }
            }
        }

@Composable
internal fun rememberTagDrag(
    listState: LazyListState,
    rows: List<TagEntry>,
): TagDragState {
    val current by rememberUpdatedState(rows)
    return remember(listState) { TagDragState(listState) { current } }
}

private val StripHeight = 48.dp

/** The room the list leaves at its foot during a drag, so the strip covers no row for good. */
internal val TagDragFootRoom = StripHeight + 16.dp

/** What shows over the list during a drag: the strip for the top level, and the tag under the pointer. */
@Composable
internal fun TagDragOverlay(
    drag: TagDragState,
    listState: LazyListState,
) {
    val density = LocalDensity.current
    drag.stripHeight = with(density) { StripHeight.toPx() }
    val tag = drag.from ?: return
    OnShortcut(Shortcut.Close) { drag.end() }
    // Held near the top or the foot, the list scrolls.
    val edge = drag.stripHeight
    val scroll =
        when {
            drag.position.y < edge -> -1
            drag.position.y > drag.height - edge * 2 && drag.position.y < drag.height - edge -> 1
            else -> 0
        }
    LaunchedEffect(scroll) {
        while (scroll != 0) {
            listState.scrollBy(scroll * SCROLL_STEP)
            delay(SCROLL_PAUSE_MS)
        }
    }
    Box(Modifier.fillMaxWidth().height(with(density) { drag.height.toDp() })) {
        if (TagPath.canMove(tag, null)) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color =
                    if (drag.toTop) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(StripHeight)
                        .padding(horizontal = 16.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(stringResource(Res.string.tag_move_drop_top), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.inverseSurface,
            // Below the pointer, and above it over the strip, so it stays in sight.
            modifier =
                Modifier.offset {
                    val gap = POINTER_GAP
                    val below = drag.position.y < drag.height - drag.stripHeight * 2
                    val y = if (below) drag.position.y + gap else drag.position.y - drag.stripHeight
                    IntOffset(drag.position.x.roundToInt() + gap, y.roundToInt())
                },
        ) {
            Text(
                "#$tag",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

private const val SCROLL_STEP = 12f
private const val SCROLL_PAUSE_MS = 16L
private const val POINTER_GAP = 12

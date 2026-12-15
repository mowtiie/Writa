package com.mowtiie.writa.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.list_pane_resize
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/** The window width (beside the rail) from which a list and its detail sit side by side. */
val TwoPaneMinWidth = 720.dp

/** The list's standard width beside its detail: Material's list pane width. */
val StandardListWidth = 360.dp

/** How far the list can be narrowed or widened, and how much room it always leaves the detail. */
private val MinListWidth = 280.dp
private val MaxListWidth = 560.dp
private val MinDetailWidth = 360.dp

/** One arrow key press on the divider. */
private val KeyStep = 16.dp

/** Two clicks on the divider within this are a double click. */
private val DoubleClickTime = 400.milliseconds

/** Less movement than this in a press is a click, not a drag. */
private const val CLICK_SLOP_PX = 2f

/** The divider's grip: wider than its line, so it is easy to catch with a mouse. */
internal val GripWidth = 8.dp

/**
 * The list's width as the user set it by dragging the divider: [width], or null for [StandardListWidth]; [onChange]
 * keeps a new one (null for the standard width again).
 */
class ListPaneWidth(
    val width: Dp?,
    val onChange: (Dp?) -> Unit,
)

/** Where the list's width is kept; with none, the list keeps the standard width and the divider cannot be dragged. */
val LocalListPaneWidth = compositionLocalOf<ListPaneWidth?> { null }

/**
 * The desktop's list and detail (Notes, Archive, Trash). From [TwoPaneMinWidth] the [list] sits in a pane, a tone
 * darker, beside the [detail] when [detailOpen] or the [empty] hint when not; the divider between them can be dragged
 * to widen or narrow the list ([LocalListPaneWidth]). Narrower, the open detail fills the window, and the list does
 * when nothing is open. The list keeps its place either way, so it keeps its scroll and search.
 */
@Composable
fun ListDetailPanes(
    detailOpen: Boolean,
    list: @Composable () -> Unit,
    detail: @Composable () -> Unit,
    empty: @Composable () -> Unit,
) {
    val kept = LocalListPaneWidth.current
    // A width not stored yet: the pointer's while dragging, or one just set. It shows at once; once the stored width
    // has caught up with it, the stored one is used again.
    var pending by remember { mutableStateOf<Dp?>(null) }
    LaunchedEffect(kept?.width) { if ((kept?.width ?: StandardListWidth) == pending) pending = null }

    // The screens draw their own backgrounds; the empty pane and the divider need the app's below them.
    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val twoPane = maxWidth >= TwoPaneMinWidth
        val widest = (maxWidth - MinDetailWidth).coerceIn(MinListWidth, MaxListWidth)
        val listWidth = (pending ?: kept?.width ?: StandardListWidth).coerceIn(MinListWidth, widest)
        Row(Modifier.fillMaxSize()) {
            if (twoPane || !detailOpen) {
                Box(if (twoPane) Modifier.width(listWidth).fillMaxHeight() else Modifier.weight(1f)) {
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
        if (twoPane && kept != null) {
            DividerGrip(
                width = listWidth,
                range = MinListWidth..widest,
                label = stringResource(Res.string.list_pane_resize),
                onDrag = { delta -> pending = ((pending ?: listWidth) + delta).coerceIn(MinListWidth, widest) },
                onDragStopped = { pending?.let(kept.onChange) },
                onSet = { width ->
                    val set = width.coerceIn(MinListWidth, widest)
                    pending = set
                    kept.onChange(set)
                },
                onReset = {
                    pending = StandardListWidth
                    kept.onChange(null)
                },
                // Over the divider's line, which the row already draws; nothing moves to make room for it.
                modifier = Modifier.offset(x = listWidth - GripWidth / 2),
            )
        }
    }
}

/**
 * The divider's grip. Dragged, it widens or narrows the list; a double click sets the standard width again. It shows
 * the resize pointer, and its line is drawn bolder while hovered, dragged or focused. With the keyboard, ← and →
 * narrow and widen the list; screen readers hear "List width" with its value, and can set it.
 */
@Composable
internal fun DividerGrip(
    width: Dp,
    range: ClosedRange<Dp>,
    label: String,
    onDrag: (Dp) -> Unit,
    onDragStopped: () -> Unit,
    onSet: (Dp) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val dragged by interactions.collectIsDraggedAsState()
    val focused by interactions.collectIsFocusedAsState()
    val density = LocalDensity.current
    val currentWidth by rememberUpdatedState(width)
    // How far this press has moved, and when the last click was, to tell a double click from a drag.
    var moved by remember { mutableFloatStateOf(0f) }
    var lastClick by remember { mutableStateOf<TimeSource.Monotonic.ValueTimeMark?>(null) }
    val clicks = TimeSource.Monotonic
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .width(GripWidth)
                .fillMaxHeight()
                .pointerHoverIcon(ResizeHorizontalPointerIcon)
                .hoverable(interactions)
                .draggable(
                    state =
                        rememberDraggableState { pixels ->
                            moved += abs(pixels)
                            onDrag(with(density) { pixels.toDp() })
                        },
                    orientation = Orientation.Horizontal,
                    interactionSource = interactions,
                    // On the press: no slop to lose, so the line stays under the pointer.
                    startDragImmediately = true,
                    onDragStarted = { moved = 0f },
                    onDragStopped = {
                        // A press that did not move is a click; two quickly are a double click.
                        if (moved < CLICK_SLOP_PX) {
                            val now = clicks.markNow()
                            val previous = lastClick
                            if (previous != null && now - previous < DoubleClickTime) {
                                lastClick = null
                                onReset()
                            } else {
                                lastClick = now
                            }
                        } else {
                            onDragStopped()
                        }
                    },
                ).onKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when (event.key) {
                        Key.DirectionLeft -> onSet(currentWidth - KeyStep)
                        Key.DirectionRight -> onSet(currentWidth + KeyStep)
                        else -> return@onKeyEvent false
                    }
                    true
                }.focusable(interactionSource = interactions)
                .semantics {
                    contentDescription = label
                    progressBarRangeInfo =
                        ProgressBarRangeInfo(width.value, range.start.value..range.endInclusive.value)
                    setProgress { value ->
                        onSet(value.dp)
                        true
                    }
                },
    ) {
        if (hovered || dragged || focused) {
            VerticalDivider(thickness = 3.dp, color = MaterialTheme.colorScheme.primary)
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

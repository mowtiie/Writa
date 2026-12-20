package com.mowtiie.writa.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.OnShortcut
import com.mowtiie.writa.core.ui.Shortcut
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.notebook_drag_move
import com.mowtiie.writa.shared.generated.resources.notebook_drag_notes
import com.mowtiie.writa.shared.generated.resources.notebook_top_level
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** What the mouse is dragging: a notebook, or notes from the list. */
internal sealed interface DragItem {
    val label: String

    data class NotebookItem(
        val id: String,
        override val label: String,
    ) : DragItem

    data class NotesItem(
        val ids: List<Long>,
        override val label: String,
    ) : DragItem
}

/** Where a drag can be let go: a notebook of the tree, or the strip for the top level. */
internal sealed interface DropTarget {
    data class OnNotebook(
        val id: String,
    ) : DropTarget

    data object TopLevel : DropTarget
}

/**
 * The desktop's drag with the mouse, of a notebook (from its row) or of notes (from the list), onto a notebook of the
 * navigation rail, or for a notebook onto the strip at the tree's foot to go to the top level. Rows and the strip
 * tell where they are ([register], in the window's pixels); the source tells where the pointer is. The host decides
 * what may be dropped where ([canDrop]) and what a drop does ([onDrop]).
 */
internal class NotebookDragState {
    var item by mutableStateOf<DragItem?>(null)
        private set
    var pointer by mutableStateOf(Offset.Zero)
        private set

    private val rows = mutableStateMapOf<String, Rect>()
    private var strip by mutableStateOf<Rect?>(null)

    /** Places that open on a drag held over them, rather than take a drop: the icon-only rail's notebooks item. */
    private val springs = mutableStateMapOf<String, Rect>()

    var canDrop: (DragItem, DropTarget) -> Boolean = { _, _ -> true }
    var onDrop: (DragItem, DropTarget) -> Unit = { _, _ -> }

    fun register(
        id: String,
        bounds: Rect,
    ) {
        rows[id] = bounds
    }

    fun unregister(id: String) {
        rows.remove(id)
    }

    fun registerSpring(
        id: String,
        bounds: Rect,
    ) {
        springs[id] = bounds
    }

    fun unregisterSpring(id: String) {
        springs.remove(id)
    }

    /** Whether the pointer is over the row or the spring place with this id, whatever can be dropped there. */
    fun isOver(id: String): Boolean = (rows[id] ?: springs[id])?.contains(pointer) == true

    fun registerStrip(bounds: Rect?) {
        strip = bounds
    }

    /** What letting go now would drop onto, if it can be dropped there. */
    val hover: DropTarget?
        get() {
            val dragged = item ?: return null
            val target =
                when {
                    strip?.contains(pointer) == true -> {
                        DropTarget.TopLevel
                    }

                    else -> {
                        rows.entries
                            .firstOrNull { it.value.contains(pointer) }
                            ?.key
                            ?.let(DropTarget::OnNotebook)
                    }
                } ?: return null
            return target.takeIf { canDrop(dragged, it) }
        }

    fun start(
        dragged: DragItem,
        at: Offset,
    ) {
        pointer = at
        item = dragged
    }

    fun moveTo(at: Offset) {
        pointer = at
    }

    fun end() {
        item = null
    }

    /** Lets go: onto what is under the pointer if that takes it, then the drag is over either way. */
    fun drop() {
        val dragged = item
        val target = hover
        item = null
        if (dragged != null && target != null) onDrop(dragged, target)
    }
}

internal val LocalNotebookDrag = staticCompositionLocalOf<NotebookDragState?> { null }

/** Makes this a place to drop on: it tells the drag where it is, and shows when it is the one under the pointer. */
@Composable
internal fun Modifier.notebookDropTarget(
    drag: NotebookDragState?,
    id: String,
): Modifier {
    if (drag == null) return this
    DisposableEffect(drag, id) { onDispose { drag.unregister(id) } }
    val hovered = drag.hover == DropTarget.OnNotebook(id)
    return this
        .onGloballyPositioned { drag.register(id, it.boundsInWindow()) }
        .then(
            if (hovered) {
                // The row that takes the drop: tinted and outlined, so it reads at a glance and not by colour alone.
                Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
            } else {
                Modifier
            },
        )
}

/**
 * Lets the mouse drag whatever this is on: [item] is what, null where nothing can be dragged now. A click stays a
 * click: a drag starts only once the pointer has moved. Dropped by letting go; Esc, or the pointer let go over
 * nothing, ends it.
 */
@Composable
internal fun Modifier.draggableToNotebook(
    drag: NotebookDragState?,
    item: () -> DragItem?,
): Modifier {
    if (drag == null) return this
    var origin by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { origin = it.positionInWindow() }
        .pointerInput(drag) {
            awaitEachGesture {
                // The first pass, ahead of the row: once it is a drag, the row must not take it for a click.
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (down.type != PointerType.Mouse || !currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
                val dragged = item() ?: return@awaitEachGesture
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
                            drag.start(dragged, origin + change.position)
                        }
                        if (started) {
                            change.consume()
                            // Esc ends the drag while the button is still down.
                            if (change.pressed && drag.item != null) drag.moveTo(origin + change.position)
                        }
                        if (!change.pressed) {
                            if (started) drag.drop()
                            break
                        }
                    }
                } finally {
                    drag.end()
                }
            }
        }
}

/** The strip at the tree's foot, shown while a notebook is dragged; dropped on it, the notebook goes to the top. */
@Composable
internal fun TopLevelDropStrip(drag: NotebookDragState) {
    val dragged = drag.item as? DragItem.NotebookItem ?: return
    if (!drag.canDrop(dragged, DropTarget.TopLevel)) return
    val hovered = drag.hover == DropTarget.TopLevel
    DisposableEffect(drag) { onDispose { drag.registerStrip(null) } }
    Surface(
        shape = MaterialTheme.shapes.large,
        color =
            if (hovered) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            },
        modifier =
            Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .fillMaxWidth()
                .height(48.dp)
                .onGloballyPositioned { drag.registerStrip(it.boundsInWindow()) },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(stringResource(Res.string.notebook_top_level), style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** What follows the pointer during a drag: the name of what is dragged. Over the whole window; Esc ends the drag. */
@Composable
internal fun NotebookDragGhost(drag: NotebookDragState) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }) {
        val dragged = drag.item ?: return@Box
        OnShortcut(Shortcut.Close) { drag.end() }
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.inverseSurface,
            modifier =
                Modifier.offset {
                    val at = drag.pointer - origin
                    IntOffset(at.x.roundToInt() + POINTER_GAP, at.y.roundToInt() + POINTER_GAP)
                },
        ) {
            val text =
                when (dragged) {
                    is DragItem.NotebookItem -> {
                        stringResource(Res.string.notebook_drag_move, dragged.label)
                    }

                    is DragItem.NotesItem -> {
                        if (dragged.ids.size > 1) {
                            pluralStringResource(Res.plurals.notebook_drag_notes, dragged.ids.size, dragged.ids.size)
                        } else {
                            stringResource(Res.string.notebook_drag_move, dragged.label)
                        }
                    }
                }
            Text(
                text,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

private const val POINTER_GAP = 12

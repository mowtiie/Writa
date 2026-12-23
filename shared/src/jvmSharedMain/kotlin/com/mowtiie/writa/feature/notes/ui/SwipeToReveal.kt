package com.mowtiie.writa.feature.notes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.LocalShortcuts
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import kotlin.math.abs
import kotlin.math.roundToInt

/** Where a swiped item rests: closed, open with its actions showing, or swiped all the way. */
internal enum class RevealValue { Closed, Open, Dismissed }

/** A button behind a swiped item. */
internal class RevealAction(
    val label: String,
    val icon: DrawableResource,
    val onClick: () -> Unit,
)

/**
 * A list item that reveals actions when swiped towards its start, the Material 3 swipe-to-reveal pattern: a partial
 * swipe stops with [actions] as tonal pills as tall as the item and [primary] as a tertiary pill at the end; a full
 * swipe runs [primary]. Only one item should be open at a time: [onOpened] tells the caller this one opened, and
 * [closeRequested] closes it again.
 *
 * The buttons exist only while the item is moved, so screen readers do not meet them; the item itself must offer the
 * same actions as custom accessibility actions, as Material asks of every swipe.
 *
 * [content] learns whether the item is moved (it then takes the revealed shape) and gets a way to close it, for a tap
 * on the open item.
 *
 * An item [inPlace] narrows from its end instead of sliding, so its start (an icon and a short name) stays in view,
 * and it stops at its buttons: there is no full swipe. That suits a short item that stays where it is after its
 * primary action, such as one that asks to confirm first.
 *
 * With [enabled] false the item cannot be swiped, for example while the list is selecting notes. On the desktop
 * ([LocalShortcuts]) it never can: there the right-click menu has the same actions.
 */
@Composable
internal fun SwipeToReveal(
    actions: List<RevealAction>,
    primary: RevealAction,
    closeRequested: Boolean,
    onOpened: () -> Unit,
    modifier: Modifier = Modifier,
    inPlace: Boolean = false,
    enabled: Boolean = true,
    content: @Composable (moved: Boolean, close: () -> Unit) -> Unit,
) {
    val swipes = enabled && LocalShortcuts.current == null
    val state = remember { AnchoredDraggableState(RevealValue.Closed) }
    val scope = rememberCoroutineScope()
    val spring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val close: () -> Unit = { scope.launch { state.animateTo(RevealValue.Closed, spring) } }
    val toStart = if (LocalLayoutDirection.current == LayoutDirection.Ltr) -1f else 1f
    // The buttons are pills as tall as the item, with a width set by PILL_RATIO.
    var itemHeight by remember { mutableIntStateOf(0) }
    val buttonWidth =
        with(LocalDensity.current) { (itemHeight.toDp() * PILL_RATIO).coerceIn(MinButtonWidth, MaxButtonWidth) }
    val revealWidth = SideGap + (buttonWidth + ButtonGap) * actions.size + buttonWidth

    val currentPrimary by rememberUpdatedState(primary.onClick)
    val currentOnOpened by rememberUpdatedState(onOpened)
    LaunchedEffect(state) {
        snapshotFlow { state.settledValue }.collect { value ->
            when (value) {
                RevealValue.Open -> currentOnOpened()

                // Swiped all the way: the primary action, usually taking the item off the list.
                RevealValue.Dismissed -> currentPrimary()

                RevealValue.Closed -> Unit
            }
        }
    }
    LaunchedEffect(closeRequested) {
        snapshotFlow { closeRequested && state.settledValue == RevealValue.Open }
            .filter { it }
            .collect { state.animateTo(RevealValue.Closed, spring) }
    }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val width = constraints.maxWidth.toFloat()
        val revealPx = with(density) { revealWidth.toPx() }
        LaunchedEffect(width, revealPx, toStart, inPlace) {
            state.updateAnchors(
                DraggableAnchors {
                    RevealValue.Closed at 0f
                    RevealValue.Open at toStart * revealPx
                    if (!inPlace) RevealValue.Dismissed at toStart * width
                },
            )
        }
        val offset = if (state.offset.isNaN()) 0f else state.offset
        val moved = abs(offset) > 0.5f

        if (moved) {
            // A full swipe past the open buttons leaves only the primary one, growing with the finger.
            val pastOpen = abs(offset) > revealPx + with(density) { buttonWidth.toPx() } / 2
            Row(
                horizontalArrangement = Arrangement.spacedBy(ButtonGap, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.matchParentSize(),
            ) {
                if (!pastOpen) {
                    for (action in actions) {
                        // A pill as tall as the item, in the tonal secondary colour.
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier =
                                Modifier
                                    .fillMaxHeight()
                                    .width(buttonWidth)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                                    .clickable(role = Role.Button) {
                                        action.onClick()
                                        close()
                                    },
                        ) {
                            Icon(
                                painterResource(action.icon),
                                contentDescription = action.label,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
                val primaryWidth = with(density) { (abs(offset) - SideGap.toPx()).coerceAtLeast(0f).toDp() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .fillMaxHeight()
                            .width(if (pastOpen) primaryWidth else buttonWidth)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiaryContainer)
                            .clickable(role = Role.Button, onClick = primary.onClick),
                ) {
                    Icon(
                        painterResource(primary.icon),
                        contentDescription = primary.label,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }

        val placed =
            if (inPlace) {
                Modifier.width(with(density) { (width - abs(offset)).coerceAtLeast(0f).toDp() })
            } else {
                Modifier.absoluteOffset { IntOffset(offset.roundToInt(), 0) }
            }
        Box(
            placed
                .onSizeChanged { itemHeight = it.height }
                .anchoredDraggable(
                    state = state,
                    orientation = Orientation.Horizontal,
                    enabled = swipes,
                    flingBehavior = AnchoredDraggableDefaults.flingBehavior(state, animationSpec = spring),
                ),
        ) { content(moved, close) }
    }
}

/** The space between the moved item and the first button. */
private val SideGap = 8.dp

/** A button's width over its height. */
private const val PILL_RATIO = 0.56f

private val MinButtonWidth = 35.dp
private val MaxButtonWidth = 88.dp

private val ButtonGap = 4.dp

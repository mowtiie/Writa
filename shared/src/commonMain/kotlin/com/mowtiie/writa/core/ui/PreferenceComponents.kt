package com.mowtiie.writa.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** One row of a [PreferenceGroup]. */
sealed interface Preference {
    /** A title and a summary, optionally led by an icon. Opens something when [onClick] is set; otherwise only shows. */
    data class Action(
        val title: String,
        val summary: String?,
        val onClick: (() -> Unit)? = null,
        val icon: DrawableResource? = null,
    ) : Preference

    /** A setting that is on or off, with a switch at the end. The whole row flips it. */
    data class Toggle(
        val title: String,
        val summary: String?,
        val checked: Boolean,
        val onCheckedChange: (Boolean) -> Unit,
    ) : Preference
}

/**
 * A titled group of settings, drawn as Material segmented list items: one filled container per row, separated by small
 * gaps, with the group's outer corners rounded. Rows left out by the caller (for example a setting this device does not
 * have) simply are not in [items], so the corners always fit the rows that are shown.
 */
@Composable
fun PreferenceGroup(
    title: StringResource?,
    items: List<Preference>,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    Column(modifier.fillMaxWidth().padding(horizontal = GroupMargin)) {
        title?.let { PreferenceHeader(it) }
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            items.forEachIndexed { index, item ->
                val shapes = ListItemDefaults.segmentedShapes(index = index, count = items.size)
                when (item) {
                    is Preference.Action -> ActionItem(item, shapes)
                    is Preference.Toggle -> ToggleItem(item, shapes)
                }
            }
        }
    }
}

@Composable
private fun PreferenceHeader(title: StringResource) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            Modifier
                .fillMaxWidth()
                // In line with the text inside the rows.
                .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp)
                .semantics { heading() },
    )
}

@Composable
private fun ActionItem(
    item: Preference.Action,
    shapes: ListItemShapes,
) {
    val colors = groupColors()
    val leading: (@Composable () -> Unit)? = item.icon?.let { { Icon(painterResource(it), contentDescription = null) } }
    val supporting: (@Composable () -> Unit)? = item.summary?.let { { Text(it) } }
    val onClick = item.onClick
    if (onClick != null) {
        SegmentedListItem(
            onClick = onClick,
            shapes = shapes,
            colors = colors,
            leadingContent = leading,
            supportingContent = supporting,
        ) { Text(item.title) }
    } else {
        SegmentedListItem(
            shapes = shapes,
            colors = colors,
            leadingContent = leading,
            supportingContent = supporting,
        ) { Text(item.title) }
    }
}

/**
 * A switch row. It uses the clickable list item rather than the checked one: that one is read out as a checkbox and
 * fills the row as selected while it is on, which suits a checklist, not a setting.
 */
@Composable
private fun ToggleItem(
    item: Preference.Toggle,
    shapes: ListItemShapes,
) {
    SegmentedListItem(
        onClick = { item.onCheckedChange(!item.checked) },
        shapes = shapes,
        colors = groupColors(),
        supportingContent = item.summary?.let { { Text(it) } },
        trailingContent = { Switch(checked = item.checked, onCheckedChange = null) },
        modifier =
            Modifier.semantics {
                role = Role.Switch
                toggleableState = ToggleableState(item.checked)
            },
    ) { Text(item.title) }
}

/** Filled rows that stand out from the screen's background, as the segmented list samples have them. */
@Composable
private fun groupColors() =
    ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)

/** The space between the screen's edges and a group. */
private val GroupMargin = 16.dp

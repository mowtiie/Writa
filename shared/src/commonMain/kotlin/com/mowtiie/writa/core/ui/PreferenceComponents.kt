package com.mowtiie.writa.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_arrow_drop_down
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
        val icon: DrawableResource? = null,
        /** False greys the row out (a setting this build cannot change); its summary says why. */
        val enabled: Boolean = true,
    ) : Preference

    /**
     * One of a few [options] (the theme): the chosen one shown at the row's end with a ▾, and the row opens a menu of
     * them beside it, the chosen one ticked. No dialog for a choice of three.
     */
    data class Choice(
        val title: String,
        val options: List<String>,
        val selected: Int,
        val onSelect: (Int) -> Unit,
        val icon: DrawableResource? = null,
    ) : Preference
}

/**
 * Whether a group shows its title. A page that is already named for what it holds (a category in the desktop's
 * settings) says [false], so the name is not said twice.
 */
val LocalShowGroupTitles = staticCompositionLocalOf { true }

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
        if (LocalShowGroupTitles.current) title?.let { PreferenceHeader(it) }
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            items.forEachIndexed { index, item ->
                val shapes = ListItemDefaults.segmentedShapes(index = index, count = items.size)
                when (item) {
                    is Preference.Action -> ActionItem(item, shapes)
                    is Preference.Toggle -> ToggleItem(item, shapes)
                    is Preference.Choice -> ChoiceItem(item, shapes)
                }
            }
        }
    }
}

@Composable
private fun PreferenceHeader(title: StringResource) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmallEmphasized,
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
        enabled = item.enabled,
        shapes = shapes,
        colors = groupColors(),
        leadingContent = item.icon?.let { { Icon(painterResource(it), contentDescription = null) } },
        supportingContent = item.summary?.let { { Text(it) } },
        trailingContent = { Switch(checked = item.checked, onCheckedChange = null, enabled = item.enabled) },
        modifier =
            Modifier.semantics {
                role = Role.Switch
                toggleableState = ToggleableState(item.checked)
            },
    ) { Text(item.title) }
}

/**
 * A choice row. Its menu opens at the row's end, under the chosen option; it is read out as a drop-down list whose
 * state is the chosen option. Whether it is open survives the screen being restored.
 */
@Composable
private fun ChoiceItem(
    item: Preference.Choice,
    shapes: ListItemShapes,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val current = item.options.getOrNull(item.selected).orEmpty()
    SegmentedListItem(
        onClick = { open = true },
        shapes = shapes,
        colors = groupColors(),
        leadingContent = item.icon?.let { { Icon(painterResource(it), contentDescription = null) } },
        trailingContent = {
            Box {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(current, style = MaterialTheme.typography.labelLarge)
                    Icon(painterResource(Res.drawable.ic_arrow_drop_down), contentDescription = null)
                }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    item.options.forEachIndexed { index, option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            leadingIcon = menuItemTick(index == item.selected),
                            onClick = {
                                open = false
                                item.onSelect(index)
                            },
                            modifier = Modifier.semantics { selected = index == item.selected },
                        )
                    }
                }
            }
        },
        modifier =
            Modifier.semantics {
                role = Role.DropdownList
                stateDescription = current
            },
    ) { Text(item.title) }
}

/** Filled rows that stand out from the screen's background, as the segmented list samples have them. */
@Composable
private fun groupColors() =
    ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        // A greyed-out row stays part of its group.
        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    )

/** The space between the screen's edges and a group. */
private val GroupMargin = 16.dp

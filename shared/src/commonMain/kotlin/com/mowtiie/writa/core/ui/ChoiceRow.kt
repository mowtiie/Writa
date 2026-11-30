package com.mowtiie.writa.core.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * One option of a single-choice list, such as in a dialog: a Material single-select list item with a leading radio
 * button. It is read out as a radio button, and the chosen option shows it twice (its radio button and a filled row),
 * so the choice never depends on colour alone. Put the options in a `Modifier.selectableGroup()`.
 */
@Composable
fun ChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListItem(
        selected = selected,
        onClick = onClick,
        // The dialog's own colour behind the options; the chosen one is filled as selected.
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = { RadioButton(selected = selected, onClick = null) },
        // A dialog already insets its content, so the row adds only enough to keep the fill around the radio button.
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        modifier = modifier,
    ) { Text(label) }
}

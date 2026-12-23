package com.mowtiie.writa.feature.notes.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.core.ui.MenuEntry
import com.mowtiie.writa.core.ui.WritaMenu
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_check
import com.mowtiie.writa.shared.generated.resources.ic_close
import com.mowtiie.writa.shared.generated.resources.tag_filter_all
import com.mowtiie.writa.shared.generated.resources.tag_filter_any
import com.mowtiie.writa.shared.generated.resources.tag_filter_clear
import com.mowtiie.writa.shared.generated.resources.tag_filter_match_all
import com.mowtiie.writa.shared.generated.resources.tag_filter_match_any
import com.mowtiie.writa.shared.generated.resources.tag_filter_more
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** How many tags the row shows before More… (picked ones always show). */
private const val TAGS_SHOWN = 8

/**
 * A list's tag filter, under its search (Notes, Archive, Trash; Apple Notes' and Bear's tags-where-you-browse): the
 * list's tags as chips, most used first, the rest under More…; a click picks or unpicks one, and the list keeps the
 * notes that have them, together with the search. With a pick, Clear starts with them all again; with two or more,
 * All / Any chooses whether a note needs every picked tag or one of them; both come first, so they
 * show however long the row is. Nothing shows for a list without tags.
 */
@Composable
internal fun TagFilterRow(
    state: TagFilterState,
    actions: TagFilterActions,
    modifier: Modifier = Modifier,
) {
    if (state.tags.isEmpty()) return
    val picked = state.tags.filter { Tags.key(it.name) in state.selected }
    val shown = (picked + state.tags.filterNot { it in picked }.take((TAGS_SHOWN - picked.size).coerceAtLeast(0)))
    val more = state.tags.filterNot { it in shown }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
    ) {
        if (state.isActive) {
            AssistChip(
                onClick = actions.onClear,
                label = { Text(stringResource(Res.string.tag_filter_clear)) },
                leadingIcon = { Icon(painterResource(Res.drawable.ic_close), null, Modifier.size(16.dp)) },
            )
        }
        // Next to Clear, so it shows however many tags follow.
        if (state.selected.size >= 2) MatchButtons(state.matchAll, actions.onMatchAllChange)
        for (tag in shown) {
            val key = Tags.key(tag.name)
            val selected = key in state.selected
            FilterChip(
                selected = selected,
                onClick = { actions.onToggle(key) },
                label = { Text("#${tag.name}") },
                leadingIcon =
                    if (selected) {
                        { Icon(painterResource(Res.drawable.ic_check), null, Modifier.size(16.dp)) }
                    } else {
                        null
                    },
            )
        }
        if (more.isNotEmpty()) MoreTags(more, state.selected, actions.onToggle)
    }
}

/** All and Any (of the picked tags) as one connected pair, as tall as the chips beside it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MatchButtons(
    matchAll: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        for (all in listOf(true, false)) {
            // Short on screen, so the picked tags stay in view; screen readers hear which choice it is.
            val meaning = stringResource(if (all) Res.string.tag_filter_match_all else Res.string.tag_filter_match_any)
            ToggleButton(
                checked = all == matchAll,
                onCheckedChange = { onChange(all) },
                shapes =
                    if (all) {
                        ButtonGroupDefaults.connectedLeadingButtonShapes()
                    } else {
                        ButtonGroupDefaults.connectedTrailingButtonShapes()
                    },
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier =
                    Modifier.height(32.dp).semantics {
                        role = Role.RadioButton
                        contentDescription = meaning
                    },
            ) {
                Text(
                    stringResource(if (all) Res.string.tag_filter_all else Res.string.tag_filter_any),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/** More…: the list's other tags, to pick from a menu. */
@Composable
private fun MoreTags(
    tags: List<TagCount>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        AssistChip(onClick = { open = true }, label = { Text(stringResource(Res.string.tag_filter_more, tags.size)) })
        WritaMenu(
            expanded = open,
            onDismissRequest = { open = false },
            groups =
                {
                    listOf(
                        tags.map { tag ->
                            val key = Tags.key(tag.name)
                            MenuEntry(
                                "#${tag.name}",
                                trailingIcon = { Text(tag.count.toString()) },
                                selected = key in selected,
                            ) {
                                open = false
                                onToggle(key)
                            }
                        },
                    )
                },
        )
    }
}

package com.mowtiie.writa.feature.notes.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mowtiie.writa.feature.notes.TagPath
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_check
import com.mowtiie.writa.shared.generated.resources.ic_close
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
 * list's top-level tags as chips, most used first, and those under each picked one, the rest under More…; a click picks or unpicks one, and the list keeps the
 * notes that have them, together with the search. With a pick, Clear starts with them all again; with two or more,
 * "Match all" / "Match any" says whether a note needs every picked tag or one of them; both come first, so they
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
        // A tag and one under it are one choice between them: the lower one.
        if (Tags.narrowed(state.selected).size >= 2) {
            val label = if (state.matchAll) Res.string.tag_filter_match_all else Res.string.tag_filter_match_any
            AssistChip(
                onClick = { actions.onMatchAllChange(!state.matchAll) },
                label = { Text(stringResource(label)) },
            )
        }
        for (tag in shown) {
            val key = Tags.key(tag.name)
            val selected = key in state.selected
            FilterChip(
                selected = selected,
                onClick = { actions.onToggle(key) },
                label = { TagLabel(tag.name) },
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

/** A tag on a chip: a long path shortened from the start, and read out whole. */
@Composable
private fun TagLabel(tag: String) {
    val shown = TagPath.shortened(tag)
    val modifier = if (shown == tag) Modifier else Modifier.semantics { contentDescription = "#$tag" }
    Text("#$shown", modifier = modifier)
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
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (tag in tags) {
                val key = Tags.key(tag.name)
                DropdownMenuItem(
                    text = { TagLabel(tag.name) },
                    trailingIcon = { Text(tag.count.toString()) },
                    leadingIcon =
                        if (key in selected) {
                            { Icon(painterResource(Res.drawable.ic_check), null, Modifier.size(18.dp)) }
                        } else {
                            null
                        },
                    onClick = {
                        open = false
                        onToggle(key)
                    },
                )
            }
        }
    }
}

package com.mowtiie.writa.feature.notes.ui

import androidx.lifecycle.SavedStateHandle
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.TagPath
import com.mowtiie.writa.feature.notes.Tags
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

/** A tag in a list's filter row: its name as written, and how many of the list's notes have it. */
data class TagCount(
    val name: String,
    val count: Int,
)

/**
 * A list's tag filter: the chips it offers, which tags are picked (by [Tags.key]), and whether a note needs all of
 * them or any.
 */
data class TagFilterState(
    val tags: List<TagCount> = emptyList(),
    val selected: Set<String> = emptySet(),
    val matchAll: Boolean = true,
) {
    val isActive: Boolean get() = selected.isNotEmpty()
}

/** What the user can do with a list's tag filter. */
class TagFilterActions(
    val onToggle: (key: String) -> Unit = {},
    val onMatchAllChange: (Boolean) -> Unit = {},
    val onClear: () -> Unit = {},
)

/** The picked tags and whether all are needed. */
class TagChoice(
    val selected: Set<String>,
    val matchAll: Boolean,
)

/**
 * The tag filter of Notes, Archive and Trash: the picked tags and all / any survive the app being restored
 * ([savedState]), as the search does.
 */
class TagFilter(
    private val savedState: SavedStateHandle,
) {
    private val selected = MutableStateFlow(savedState.get<ArrayList<String>>(KEY_TAGS)?.toSet() ?: emptySet())
    private val matchAll = MutableStateFlow(savedState[KEY_MATCH_ALL] ?: true)

    val choice: Flow<TagChoice> = combine(selected, matchAll, ::TagChoice)

    /**
     * The filter row for [notes] (the whole list, whatever is filtered out), given the [choice]: the top-level tags,
     * and the tags right under each picked one. Each counts the notes under it, most first. The picked ones and
     * their children come before the rest.
     */
    fun state(
        notes: List<Note>,
        choice: TagChoice,
    ): TagFilterState {
        val used = Tags.usage(notes.map { Tags.withAncestors(it.tags) }).map { (name, count) -> TagCount(name, count) }
        // A picked tag whose notes have all gone (or left this list) stays, so it can be unpicked.
        val gone = choice.selected.filter { key -> used.none { Tags.key(it.name) == key } }.map { TagCount(it, 0) }

        fun picked(name: String?) = name != null && Tags.key(name) in choice.selected

        val chips =
            (used + gone).filter { TagPath.depth(it.name) == 0 || picked(it.name) || picked(TagPath.parent(it.name)) }
        val (near, rest) =
            chips.partition { chip -> picked(chip.name) || TagPath.ancestors(chip.name).any(::picked) }
        return TagFilterState(near + rest, choice.selected, choice.matchAll)
    }

    /** Only [key] picked (the Tags page's "Show in Notes"). */
    fun only(key: String) = set(setOf(key))

    val actions =
        TagFilterActions(
            // Unpicking a tag unpicks what was picked under it too.
            onToggle = { key ->
                val picked = selected.value
                val next =
                    if (key in picked) {
                        picked.filterNot { TagPath.isUnder(it, key) }.toSet()
                    } else {
                        picked + key
                    }
                set(next)
            },
            onMatchAllChange = { all ->
                savedState[KEY_MATCH_ALL] = all
                matchAll.value = all
            },
            onClear = { set(emptySet()) },
        )

    private fun set(keys: Set<String>) {
        savedState[KEY_TAGS] = ArrayList(keys)
        selected.value = keys
    }

    private companion object {
        const val KEY_TAGS = "filterTags"
        const val KEY_MATCH_ALL = "filterMatchAll"
    }
}

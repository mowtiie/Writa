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
 * A list's tag filter: the tags its notes have (most used first), which are picked (by [Tags.key]), and whether a
 * note needs all of them or any.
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

    /** The filter row for [notes] (the whole list, whatever is filtered out), given the [choice]. */
    fun state(
        notes: List<Note>,
        choice: TagChoice,
    ): TagFilterState {
        val used = Tags.usage(notes.map { it.tags }).map { (name, count) -> TagCount(name, count) }
        // A picked tag that is on no note itself stays, so it can be unpicked: a level above some tags, or one
        // whose notes have all gone (or left this list).
        val others =
            choice.selected
                .filter { key -> used.none { Tags.key(it.name) == key } }
                .map { key ->
                    val below = used.firstOrNull { TagPath.isUnder(it.name, key) }
                    val name =
                        below?.let { TagPath.parts(it.name).take(TagPath.parts(key).size).joinToString("/") } ?: key
                    TagCount(name, notes.count { Tags.matches(it.tags, key) })
                }
        return TagFilterState(used + others, choice.selected, choice.matchAll)
    }

    /** Only [key] picked (the Tags page's "Show in Notes"). */
    fun only(key: String) = set(setOf(key))

    val actions =
        TagFilterActions(
            onToggle = { key -> set(if (key in selected.value) selected.value - key else selected.value + key) },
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

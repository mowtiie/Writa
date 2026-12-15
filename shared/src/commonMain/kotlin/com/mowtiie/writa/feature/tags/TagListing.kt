package com.mowtiie.writa.feature.tags

import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.Tags

/** A tag on the Tags screen, with how many notes have it in the list, in the archive and in the trash. */
data class TagSummary(
    val name: String,
    val inNotes: Int,
    val archived: Int,
    val trashed: Int,
) {
    val total: Int get() = inNotes + archived + trashed

    companion object {
        /**
         * Every tag on any of the notes, and the [standalone] ones that have none, most used first and then by name. A tag spelled differently on different
         * notes is one tag, named as in the list first, then the archive, then the trash.
         */
        fun of(
            active: List<Note>,
            archived: List<Note>,
            trashed: List<Note>,
            standalone: List<String> = emptyList(),
        ): List<TagSummary> {
            val counts = listOf(active, archived, trashed).map { notes -> Tags.usage(notes.map { it.tags }) }
            val names = LinkedHashMap<String, String>()
            for (usage in counts) for (name in usage.keys) names.getOrPut(Tags.key(name)) { name }
            // Tags made with no note, last, so a spelling on a note wins.
            for (name in standalone) names.getOrPut(Tags.key(name)) { name }

            fun countIn(
                usage: Map<String, Int>,
                key: String,
            ) = usage.entries.firstOrNull { Tags.key(it.key) == key }?.value ?: 0
            return names
                .map { (key, name) ->
                    TagSummary(name, countIn(counts[0], key), countIn(counts[1], key), countIn(counts[2], key))
                }.sortedWith(
                    compareByDescending<TagSummary> { it.total }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name },
                )
        }
    }
}

/** The orders the Tags screen offers. Most used first is the default. */
enum class TagSort {
    MOST_USED,
    NAME_AZ,
    NAME_ZA,
    LEAST_USED,
}

/** Why the Tags screen has nothing to show. */
sealed interface TagsEmpty {
    data object NoTags : TagsEmpty

    data class NoMatchForSearch(
        val search: String,
    ) : TagsEmpty
}

/** The tags to show: those matching [search] (anywhere in the name, ignoring case and a leading `#`), in [sort] order. */
fun List<TagSummary>.shown(
    search: String,
    sort: TagSort,
): List<TagSummary> {
    val needle = search.trim().removePrefix("#").trim()
    val matching = if (needle.isEmpty()) this else filter { it.name.contains(needle, ignoreCase = true) }
    val byName = compareBy(String.CASE_INSENSITIVE_ORDER, TagSummary::name)
    return when (sort) {
        TagSort.MOST_USED -> matching.sortedWith(compareByDescending<TagSummary> { it.total }.then(byName))
        TagSort.LEAST_USED -> matching.sortedWith(compareBy<TagSummary> { it.total }.then(byName))
        TagSort.NAME_AZ -> matching.sortedWith(byName)
        TagSort.NAME_ZA -> matching.sortedWith(byName.reversed())
    }
}

/** Why nothing is shown, or null while loading and whenever something is. */
fun emptyReason(
    isLoaded: Boolean,
    total: Int,
    shown: Int,
    search: String,
): TagsEmpty? =
    when {
        !isLoaded || shown > 0 -> null
        total == 0 || search.isBlank() -> TagsEmpty.NoTags
        else -> TagsEmpty.NoMatchForSearch(search.trim())
    }

package com.mowtiie.writa.feature.tags

/** The orders the Tags screen offers. Most used first is the default. */
enum class TagSort {
    MOST_USED,
    NAME_AZ,
    NAME_ZA,
    LEAST_USED,
}

/** Narrows the Tags screen by where a tag's notes are. No filter shows every tag. */
enum class TagFilter {
    /** At least one note in the list (not archived or trashed). */
    IN_NOTES,

    /** At least one archived note. */
    ARCHIVED,

    /** Only on trashed notes: nothing in the list or the archive has it any more. */
    TRASHED_ONLY,
    ;

    fun matches(tag: TagSummary): Boolean =
        when (this) {
            IN_NOTES -> tag.inNotes > 0
            ARCHIVED -> tag.archived > 0
            TRASHED_ONLY -> tag.inNotes == 0 && tag.archived == 0 && tag.trashed > 0
        }
}

/** Why the Tags screen has nothing to show. */
sealed interface TagsEmpty {
    data object NoTags : TagsEmpty

    data class NoMatchForSearch(
        val search: String,
    ) : TagsEmpty

    data class NoMatchForFilter(
        val filter: TagFilter,
    ) : TagsEmpty
}

/** The tags to show: those matching [search] (anywhere in the name, ignoring case) and [filter], in [sort] order. */
fun List<TagSummary>.shown(
    search: String,
    filter: TagFilter?,
    sort: TagSort,
): List<TagSummary> {
    val needle = search.trim().removePrefix("#").trim()
    val matching =
        this.filter { tag ->
            (needle.isEmpty() || tag.name.contains(needle, ignoreCase = true)) &&
                (filter == null || filter.matches(tag))
        }
    val byName = compareBy(String.CASE_INSENSITIVE_ORDER, TagSummary::name)
    return when (sort) {
        TagSort.MOST_USED -> matching.sortedWith(compareByDescending<TagSummary> { it.total }.then(byName))
        TagSort.LEAST_USED -> matching.sortedWith(compareBy<TagSummary> { it.total }.then(byName))
        TagSort.NAME_AZ -> matching.sortedWith(byName)
        TagSort.NAME_ZA -> matching.sortedWith(byName.reversed())
    }
}

/** Why nothing is shown, or null while loading and whenever something is. A search is named before a filter. */
fun emptyReason(
    isLoaded: Boolean,
    total: Int,
    shown: Int,
    search: String,
    filter: TagFilter?,
): TagsEmpty? =
    when {
        !isLoaded || shown > 0 -> null
        total == 0 -> TagsEmpty.NoTags
        search.isNotBlank() -> TagsEmpty.NoMatchForSearch(search.trim())
        filter != null -> TagsEmpty.NoMatchForFilter(filter)
        else -> TagsEmpty.NoTags
    }

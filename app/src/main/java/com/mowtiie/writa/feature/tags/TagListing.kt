package com.mowtiie.writa.feature.tags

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

package com.mowtiie.writa.feature.tags

import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.TagNode
import com.mowtiie.writa.feature.notes.TagPath
import com.mowtiie.writa.feature.notes.TagTree
import com.mowtiie.writa.feature.notes.Tags

/** A tag on the Tags screen, with how many notes have it in the list, in the archive and in the trash. */
data class TagSummary(
    val name: String,
    val inNotes: Int,
    val archived: Int,
    val trashed: Int,
) {
    val total: Int get() = inNotes + archived + trashed

    /** This level's own part of [name], the full path. */
    val part: String get() = TagPath.name(name)

    val depth: Int get() = TagPath.depth(name)

    companion object {
        /**
         * Every tag on any of the notes, and every level above one, most used first and then by name. Each counts
         * the notes under it. A tag spelled differently on different notes is one tag, named as in the list first,
         * then the archive, then the trash.
         */
        fun of(
            active: List<Note>,
            archived: List<Note>,
            trashed: List<Note>,
        ): List<TagSummary> {
            fun flatten(nodes: List<TagNode>): List<TagSummary> =
                nodes.flatMap { node ->
                    val inTrash = node.under.count { it.isTrashed }
                    val inArchive = node.under.count { it.archived && !it.isTrashed }
                    val summary =
                        TagSummary(node.path, node.under.size - inArchive - inTrash, inArchive, inTrash)
                    listOf(summary) + flatten(node.children)
                }
            return flatten(TagTree.of(active + archived + trashed)).sortedWith(comparator(TagSort.MOST_USED))
        }
    }
}

/** A row of the Tags screen's tree. */
data class TagEntry(
    val tag: TagSummary,
    val hasChildren: Boolean = false,
    val isOpen: Boolean = false,
    /** False while searching, which keeps every branch with a match open. */
    val canToggle: Boolean = hasChildren,
)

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

/**
 * The tree as rows: the top-level tags in [sort] order, each followed by its children when [isOpen] says so.
 * [search] keeps the matches ([Tags.matchesTyped]) and the levels above them, all open.
 */
fun List<TagSummary>.rows(
    search: String,
    sort: TagSort,
    isOpen: (tag: String) -> Boolean,
): List<TagEntry> {
    val summaries = associateBy { Tags.key(it.name) }
    return TagTree.rows(sortedWith(comparator(sort)).map { it.name }, search, isOpen).map { row ->
        TagEntry(summaries.getValue(Tags.key(row.tag)), row.hasChildren, row.isOpen, row.canToggle)
    }
}

private fun comparator(sort: TagSort): Comparator<TagSummary> {
    val byName = compareBy(String.CASE_INSENSITIVE_ORDER, TagSummary::part)
    return when (sort) {
        TagSort.MOST_USED -> compareByDescending<TagSummary> { it.total }.then(byName)
        TagSort.LEAST_USED -> compareBy<TagSummary> { it.total }.then(byName)
        TagSort.NAME_AZ -> byName
        TagSort.NAME_ZA -> byName.reversed()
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

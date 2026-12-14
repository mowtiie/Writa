package com.mowtiie.writa.feature.notes

import com.mowtiie.writa.core.ui.markdown.MarkdownLimits
import com.mowtiie.writa.core.ui.markdown.MarkdownPlain

/** What the user asked of the notes list. Filtering and sorting happen on the device, never on the server. */
data class NoteListQuery(
    val search: String = "",
    /** The [Tags.key] of the one tag the notes must have, or null for every note. */
    val tagKey: String? = null,
    val sort: Sort = Sort.NEWEST,
    /** The [Tags.key]s picked in the tag filter: a note must have all of them, or any of them ([matchAll] false). */
    val tags: Set<String> = emptySet(),
    val matchAll: Boolean = true,
)

/**
 * Notes with their searchable text lowercased once, so typing in the search box does not lowercase every note
 * again. The text is encrypted in the database, so search cannot run in SQL; build this off the main thread.
 */
class SearchableNotes(
    private val notes: List<Note>,
) {
    private val haystacks: Map<Long, String> = notes.associate { it.id to haystackOf(it) }

    /** Pinned notes first, then the chosen order; ties keep the order the notes came in (newest first). */
    fun apply(query: NoteListQuery): List<Note> {
        val needle = query.search.trim().lowercase()
        val tagSearch = tagSearched(needle)
        val matching =
            notes.filter { note ->
                Tags.matches(note.tags, query.tagKey) &&
                    Tags.matchesFilter(note.tags, query.tags, query.matchAll) &&
                    (
                        needle.isEmpty() ||
                            needle in haystacks.getValue(note.id) ||
                            (tagSearch != null && note.tags.any(tagSearch))
                    )
            }
        return sorted(matching, query.sort).sortedByDescending { it.pinned }
    }

    /**
     * What `#work` in the search asks of a tag: that it is `work` or under it (`#work/`: only under). Null for a
     * search that names no tag, such as a heading's `# Title`.
     */
    private fun tagSearched(needle: String): ((String) -> Boolean)? {
        if (!needle.startsWith('#') || needle.getOrNull(1)?.isWhitespace() != false) return null
        val path = Tags.clean(needle)
        if (path.isEmpty()) return null
        val onlyUnder = needle.endsWith(TagPath.SEPARATOR)
        return { tag -> TagPath.isUnder(tag, path) && !(onlyUnder && Tags.key(tag) == Tags.key(path)) }
    }

    private fun sorted(
        list: List<Note>,
        sort: Sort,
    ): List<Note> =
        when (sort) {
            Sort.NEWEST -> list
            Sort.OLDEST -> list.asReversed()
            Sort.TITLE_AZ -> list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            Sort.TITLE_ZA -> list.sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title })
        }

    private fun haystackOf(note: Note): String =
        listOfNotNull(note.title, note.content, note.content?.let(::plainContent), note.tags.joinToString(" "))
            .joinToString("\n")
            .lowercase()

    /**
     * The content without Markdown syntax, searched next to the content as written: a phrase split by syntax
     * (`**bold** text`, `[the docs](url)`) still matches, and so does a search for the syntax itself (`- [ ]`). Null
     * when stripping would change nothing or the note is too long to parse.
     */
    private fun plainContent(content: String): String? {
        if (content.none { it in SYNTAX } || !MarkdownLimits.mayFormat(content)) return null
        return MarkdownPlain.strip(content)
    }

    private companion object {
        /** Characters that can start Markdown syntax; a note without any of them is already plain text. */
        const val SYNTAX = "*_`#[]>~|!<\\="
    }
}

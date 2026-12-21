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
 * The searchable text of notes, kept between changes of the notes, so a change to one does not strip and lowercase
 * all the others again. For one coroutine at a time.
 */
class SearchTextCache {
    private class Entry(
        val title: String,
        val content: String?,
        val tags: List<String>,
        val text: String,
    )

    private val entries = HashMap<Long, Entry>()

    fun of(note: Note): String {
        entries[note.id]?.let {
            if (it.title == note.title && it.content == note.content && it.tags == note.tags) return it.text
        }
        return build(note).also { entries[note.id] = Entry(note.title, note.content, note.tags, it) }
    }

    private fun build(note: Note): String =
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

/**
 * Notes to search, filter and sort. The text is encrypted in the database, so search cannot run in SQL; use this off
 * the main thread. A note's text is only prepared once something is searched for, and [texts] keeps it.
 */
class SearchableNotes(
    private val notes: List<Note>,
    private val texts: SearchTextCache = SearchTextCache(),
) {
    /** Pinned notes first, then the chosen order; ties keep the order the notes came in (newest first). */
    fun apply(query: NoteListQuery): List<Note> {
        val needle = query.search.trim().lowercase()
        val matching =
            notes.filter { note ->
                Tags.matches(note.tags, query.tagKey) &&
                    Tags.matchesFilter(note.tags, query.tags, query.matchAll) &&
                    (needle.isEmpty() || needle in texts.of(note))
            }
        return sorted(matching, query.sort).sortedByDescending { it.pinned }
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
}

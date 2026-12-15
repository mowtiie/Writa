package com.mowtiie.writa.feature.notebooks

/** A notebook a search found, with the names from the top level down to it. */
data class NotebookMatch(
    val notebook: Notebook,
    val path: List<String>,
) {
    val id: String get() = notebook.id
    val name: String get() = notebook.name

    /** The path as one line, such as `Work › Clients`. */
    fun pathText(separator: String = " › "): String = path.joinToString(separator)
}

/** Finds a notebook by name for "Go to notebook" and the search of the Notebooks screen. Pure, so it is easy to test. */
object NotebookFinder {
    /**
     * The notebooks matching [query], best first. Every word of the query must be in the notebook's path, ignoring
     * case. A word in the name ranks above one only in a notebook above it, a name that starts with it above one
     * that only holds it, and an exact name first. Ties go to the notebooks in [recent] (the latest first), then to
     * the shallower, then by path. An empty query lists [recent] first, then the rest by path.
     */
    fun find(
        notebooks: List<Notebook>,
        query: String,
        recent: List<String> = emptyList(),
        limit: Int = DEFAULT_LIMIT,
    ): List<NotebookMatch> {
        val live = notebooks.filter { it.deletedAt == null }
        val words =
            query
                .trim()
                .lowercase()
                .split(WHITESPACE)
                .filter { it.isNotEmpty() }
        val recentRank = recent.withIndex().associate { (index, id) -> id to index }
        return live
            .mapNotNull { notebook ->
                val path = NotebookTree.path(live, notebook.id).map { it.name }
                if (path.isEmpty()) return@mapNotNull null
                val score = score(notebook.name, path, words) ?: return@mapNotNull null
                Ranked(NotebookMatch(notebook, path), score, recentRank[notebook.id] ?: Int.MAX_VALUE)
            }.sortedWith(
                compareBy<Ranked> { it.score }
                    .thenBy { it.recent }
                    // Listing everything, the paths keep each notebook beside the ones inside it.
                    .thenBy { if (words.isEmpty()) 0 else it.match.path.size }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.match.pathText() },
            ).take(limit)
            .map { it.match }
    }

    /**
     * The notebooks of [ids] that still exist, in that order: the pinned or recent ones, without any that were
     * deleted (here or on another device) since.
     */
    fun existing(
        notebooks: List<Notebook>,
        ids: List<String>,
    ): List<NotebookMatch> {
        val live = notebooks.filter { it.deletedAt == null }
        val byId = live.associateBy { it.id }
        return ids
            .distinct()
            .mapNotNull { id ->
                val notebook = byId[id] ?: return@mapNotNull null
                NotebookMatch(notebook, NotebookTree.path(live, id).map { it.name })
            }
    }

    private class Ranked(
        val match: NotebookMatch,
        val score: Int,
        val recent: Int,
    )

    /** How well the words match, lower the better; null when a word is nowhere in the path. */
    private fun score(
        name: String,
        path: List<String>,
        words: List<String>,
    ): Int? {
        if (words.isEmpty()) return 0
        val lowerName = name.lowercase()
        val lowerPath = path.joinToString(" › ").lowercase()
        var total = 0
        for (word in words) {
            total +=
                when {
                    lowerName == word -> EXACT
                    lowerName.startsWith(word) -> STARTS
                    lowerName.split(WHITESPACE).any { it.startsWith(word) } -> WORD_STARTS
                    lowerName.contains(word) -> CONTAINS
                    lowerPath.contains(word) -> ABOVE
                    else -> return null
                }
        }
        return total
    }

    private val WHITESPACE = Regex("\\s+")
    private const val DEFAULT_LIMIT = 50
    private const val EXACT = 0
    private const val STARTS = 1
    private const val WORD_STARTS = 2
    private const val CONTAINS = 3
    private const val ABOVE = 4
}

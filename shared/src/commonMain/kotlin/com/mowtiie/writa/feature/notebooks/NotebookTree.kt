package com.mowtiie.writa.feature.notebooks

/** How the Notebooks screen orders the notebooks of a level. Pinned ones come first either way. */
enum class NotebookSort { NAME, MOST_NOTES }

/** One row of the notebook tree: a notebook, how deep it sits, and what it holds. */
data class NotebookNode(
    val notebook: Notebook,
    /** 0 at the top level. */
    val depth: Int,
    /** The notebooks directly inside it. */
    val childCount: Int,
    /** The notes directly in it (not in the notebooks inside it). */
    val noteCount: Int,
    val isOpen: Boolean,
    /** The notes in it and in every notebook inside it, at any depth. */
    val subtreeCount: Int = noteCount,
    /** Pinned to the top of its level, on this device. */
    val pinned: Boolean = false,
) {
    val id: String get() = notebook.id
    val name: String get() = notebook.name
    val hasChildren: Boolean get() = childCount > 0

    /** The count to show: a closed notebook counts what is inside it too, so none of its notes is hidden. */
    val shownCount: Int get() = if (hasChildren && !isOpen) subtreeCount else noteCount
}

/** The notebooks as a tree, read from the flat list that is stored. Pure, so it is easy to test. */
object NotebookTree {
    const val MAX_NAME_LENGTH = 60
    const val MAX_DESCRIPTION_LENGTH = 200

    /** A description as stored: trimmed and not longer than [MAX_DESCRIPTION_LENGTH]; line breaks are kept. */
    fun cleanDescription(raw: String?): String = raw.orEmpty().trim().take(MAX_DESCRIPTION_LENGTH)

    /** A name as stored: whitespace folded and trimmed, and not longer than [MAX_NAME_LENGTH]. */
    fun clean(raw: String?): String =
        raw
            .orEmpty()
            .replace(WHITESPACE, " ")
            .trim()
            .take(MAX_NAME_LENGTH)
            .trim()

    private val WHITESPACE = Regex("\\s+")

    /** Names compare ignoring case, among the notebooks with the same parent. */
    fun key(name: String): String = name.lowercase()

    /**
     * The notebooks directly inside [parentId] (the top level for null), by name. A notebook whose parent is gone
     * (deleted on another device) counts as top-level, so it is never lost from view.
     */
    fun childrenOf(
        notebooks: List<Notebook>,
        parentId: String?,
    ): List<Notebook> {
        val known = notebooks.mapTo(HashSet()) { it.id }
        return notebooks
            .filter { it.deletedAt == null && effectiveParent(it, known) == parentId }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }

    /**
     * The rows to show, depth first: each notebook followed by what is inside it while it is in [open]. [noteCounts]
     * is the number of notes directly in each notebook id.
     */
    fun flatten(
        notebooks: List<Notebook>,
        open: Set<String>,
        noteCounts: Map<String, Int> = emptyMap(),
        /** The ids pinned on this device: they come first among the notebooks of their level. */
        pinned: Set<String> = emptySet(),
        sort: NotebookSort = NotebookSort.NAME,
    ): List<NotebookNode> {
        val live = notebooks.filter { it.deletedAt == null }
        val known = live.mapTo(HashSet()) { it.id }
        val byParent = live.groupBy { effectiveParent(it, known) }
        val rows = mutableListOf<NotebookNode>()
        val seen = HashSet<String>()
        val totals = HashMap<String, Int>()

        fun total(id: String): Int =
            totals[id] ?: run {
                // Set first, so a loop in bad data ends instead of recursing.
                totals[id] = noteCounts[id] ?: 0
                val sum = (noteCounts[id] ?: 0) + byParent[id].orEmpty().sumOf { total(it.id) }
                totals[id] = sum
                sum
            }

        fun ordered(list: List<Notebook>): List<Notebook> {
            val byName = compareBy<Notebook, String>(String.CASE_INSENSITIVE_ORDER) { it.name }
            val pinnedFirst = compareBy<Notebook> { it.id !in pinned }
            return when (sort) {
                NotebookSort.NAME -> list.sortedWith(pinnedFirst.then(byName))
                NotebookSort.MOST_NOTES -> list.sortedWith(pinnedFirst.thenByDescending { total(it.id) }.then(byName))
            }
        }

        fun visit(
            parentId: String?,
            depth: Int,
        ) {
            for (notebook in ordered(byParent[parentId].orEmpty())) {
                if (!seen.add(notebook.id)) continue
                val children = byParent[notebook.id].orEmpty().size
                val isOpen = notebook.id in open
                rows +=
                    NotebookNode(
                        notebook,
                        depth,
                        children,
                        noteCounts[notebook.id] ?: 0,
                        isOpen,
                        total(notebook.id),
                        notebook.id in pinned,
                    )
                if (isOpen) visit(notebook.id, depth + 1)
            }
        }
        visit(null, 0)
        return rows
    }

    /** The notebook and everything above it, from the top level down; empty if [id] is not a notebook. */
    fun path(
        notebooks: List<Notebook>,
        id: String?,
    ): List<Notebook> {
        val byId = notebooks.filter { it.deletedAt == null }.associateBy { it.id }
        val path = ArrayDeque<Notebook>()
        var current = id?.let(byId::get)
        while (current != null && path.size < MAX_DEPTH && path.none { it.id == current!!.id }) {
            path.addFirst(current)
            current = current.parentId?.let(byId::get)
        }
        return path.toList()
    }

    /**
     * The path of [id] as one line, such as `Work › Projects`, with [separator] between the names; null when [id] is
     * not a notebook (none, or gone), which reads as no notebook.
     */
    fun pathText(
        notebooks: List<Notebook>,
        id: String?,
        separator: String = " › ",
    ): String? = path(notebooks, id).takeIf { it.isNotEmpty() }?.joinToString(separator) { it.name }

    /**
     * The path as shown on a note card: the whole path when it is at most [maxLength] characters, otherwise its end
     * with the start cut off, such as `…/Projects/Writa`. Cut at a name, so no name is shown in part.
     */
    fun shortened(
        names: List<String>,
        separator: String = " › ",
        maxLength: Int = 28,
    ): String {
        val full = names.joinToString(separator)
        if (full.length <= maxLength || names.size <= 1) return full
        var kept = names.takeLast(1)
        for (count in 2..names.size) {
            val candidate = names.takeLast(count)
            if (("…$separator" + candidate.joinToString(separator)).length > maxLength) break
            kept = candidate
        }
        return "…$separator" + kept.joinToString(separator)
    }

    /** The ids of every notebook inside [id], at any depth. */
    fun descendantIds(
        notebooks: List<Notebook>,
        id: String,
    ): Set<String> {
        val found = LinkedHashSet<String>()
        val pending = ArrayDeque(listOf(id))
        while (pending.isNotEmpty() && found.size < notebooks.size) {
            for (child in childrenOf(notebooks, pending.removeFirst())) {
                if (child.id != id && found.add(child.id)) pending.addLast(child.id)
            }
        }
        return found
    }

    /** Whether a notebook named [name] is already directly inside [parentId], other than [except]. */
    fun nameTaken(
        notebooks: List<Notebook>,
        parentId: String?,
        name: String,
        except: String? = null,
    ): Boolean {
        val wanted = key(clean(name))
        return childrenOf(notebooks, parentId).any { it.id != except && key(it.name) == wanted }
    }

    /** The notes in each notebook, by id; a note filed in a notebook that is gone is not counted. */
    fun noteCounts(
        notebooks: List<Notebook>,
        notebookIdOfNotes: List<String?>,
    ): Map<String, Int> {
        val live = notebooks.filter { it.deletedAt == null }.mapTo(HashSet()) { it.id }
        return notebookIdOfNotes
            .filterNotNull()
            .filter { it in live }
            .groupingBy { it }
            .eachCount()
    }

    private fun effectiveParent(
        notebook: Notebook,
        known: Set<String>,
    ): String? = notebook.parentId?.takeIf { it in known && it != notebook.id }

    private const val MAX_DEPTH = 64
}

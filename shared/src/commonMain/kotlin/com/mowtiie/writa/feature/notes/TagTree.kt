package com.mowtiie.writa.feature.notes

/** One level of the tag tree. */
data class TagNode(
    /** This level's own part of the path. */
    val part: String,
    val path: String,
    /** The notes tagged with exactly [path]. */
    val own: List<Note>,
    /** The notes tagged [path] or anything below it, each once. */
    val under: List<Note>,
    /** By name, ignoring case. */
    val children: List<TagNode>,
)

/** One line of a tag tree as shown. */
data class TagBranchRow(
    val tag: String,
    val hasChildren: Boolean,
    val isOpen: Boolean,
    /** False while searching, which keeps every branch with a match open. */
    val canToggle: Boolean,
)

object TagTree {
    /**
     * The tree of [tags], which hold every level ([Tags.withAncestors]), as lines: each top-level tag followed by its
     * children when [isOpen] says so, siblings in the order they come in. What is [typed] in a search keeps the
     * matches and the levels above them, all open.
     */
    fun rows(
        tags: List<String>,
        typed: String,
        isOpen: (tag: String) -> Boolean,
    ): List<TagBranchRow> {
        val searching = Tags.clean(typed).isNotEmpty()
        val kept =
            if (searching) {
                val found = tags.filter { Tags.matchesTyped(it, typed) }
                val wanted = Tags.withAncestors(found).mapTo(HashSet(), Tags::key)
                tags.filter { Tags.key(it) in wanted }
            } else {
                tags
            }
        val children = kept.groupBy { tag -> TagPath.parent(tag)?.let(Tags::key) }

        fun under(parent: String?): List<TagBranchRow> =
            children[parent].orEmpty().flatMap { tag ->
                val key = Tags.key(tag)
                val hasChildren = key in children
                val open = hasChildren && (searching || isOpen(tag))
                val row = TagBranchRow(tag, hasChildren, open, canToggle = hasChildren && !searching)
                listOf(row) + if (open) under(key) else emptyList()
            }
        return under(null)
    }

    /**
     * The top-level tags of [notes], with everything below them. A level spelled differently on different notes is
     * one tag, named as on the first note that has it; notes keep the order they came in.
     */
    fun of(notes: List<Note>): List<TagNode> {
        val root = Level("", "")
        notes.forEachIndexed { index, note ->
            for (tag in note.tags) {
                var level = root
                for (part in TagPath.parts(tag)) {
                    level = level.child(part)
                    level.under += index
                }
                level.own += index
            }
        }
        return root.nodes(notes)
    }

    private class Level(
        val part: String,
        val path: String,
    ) {
        val own = LinkedHashSet<Int>()
        val under = LinkedHashSet<Int>()
        private val children = LinkedHashMap<String, Level>()

        fun child(name: String): Level =
            children.getOrPut(Tags.key(name)) {
                Level(name, if (path.isEmpty()) name else "$path${TagPath.SEPARATOR}$name")
            }

        fun nodes(notes: List<Note>): List<TagNode> =
            children.values
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.part })
                .map { level ->
                    TagNode(
                        part = level.part,
                        path = level.path,
                        own = level.own.map(notes::get),
                        under = level.under.map(notes::get),
                        children = level.nodes(notes),
                    )
                }
    }
}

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

object TagTree {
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

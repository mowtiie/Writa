package com.mowtiie.writa.feature.notes

object Tags {
    /** The longest one level of a tag can be; see [TagPath]. */
    const val MAX_TAG_LENGTH = 30

    /** Whether [typed] can go in a tag name field: no level of it is too long. */
    fun fits(typed: String): Boolean = !TagPath.isShortened(typed)

    fun clean(raw: String?): String = if (raw == null) "" else TagPath.tidy(raw)

    fun key(tag: String): String = tag.lowercase()

    fun contains(
        tags: Collection<String>,
        tag: String,
    ): Boolean {
        val wanted = key(tag)
        return tags.any { key(it) == wanted }
    }

    fun add(
        tags: List<String>,
        raw: String?,
    ): List<String> {
        val tag = clean(raw)
        val rejected = tag.isEmpty() || contains(tags, tag)
        return if (rejected) tags else tags + tag
    }

    fun normalize(raw: Collection<String>?): List<String> = raw.orEmpty().fold(emptyList(), ::add)

    fun sameTags(
        a: List<String>,
        b: List<String>,
    ): Boolean = a.size == b.size && a.map(::key).toSet() == b.map(::key).toSet()

    /**
     * Whether a note with [noteTags] belongs in the view of the tag with [selectedKey], which takes in the tags
     * under it; null is every note.
     */
    fun matches(
        noteTags: List<String>,
        selectedKey: String?,
    ): Boolean = selectedKey == null || noteTags.any { TagPath.isUnder(it, selectedKey) }

    /**
     * The picked [keys] that filter: picking a tag under a picked one narrows that one to it, so the one above no
     * longer counts by itself.
     */
    fun narrowed(keys: Set<String>): Set<String> =
        keys.filterTo(LinkedHashSet()) { key -> keys.none { it != key && TagPath.isUnder(it, key) } }

    /**
     * Whether a note with [noteTags] passes a filter of [keys], [narrowed]: all of them, or any ([all] false); none
     * passes all.
     */
    fun matchesFilter(
        noteTags: List<String>,
        keys: Set<String>,
        all: Boolean,
    ): Boolean {
        if (keys.isEmpty()) return true
        if (all) return keys.all { matches(noteTags, it) }
        return narrowed(keys).any { matches(noteTags, it) }
    }

    /** [tags] with every level above each of them, parents first, each once: `work` is a tag while `work/a` is. */
    fun withAncestors(tags: List<String>): List<String> = tags.flatMap { TagPath.ancestors(it) + it }.distinctBy(::key)

    /**
     * Whether [tag] is found by what is [typed] in a tag field or search: anywhere in its path, ignoring case and a
     * leading `#`. Ending in `/`, such as `work/`, it finds what is under that level.
     */
    fun matchesTyped(
        tag: String,
        typed: String,
    ): Boolean {
        val path = key(clean(typed))
        if (path.isEmpty()) return true
        if (!typed.trimEnd().endsWith(TagPath.SEPARATOR)) return path in key(tag)
        val slash = TagPath.SEPARATOR
        return "$slash$path$slash" in "$slash${key(tag)}"
    }

    /** How many of [tags] are under [tag], at any level. */
    fun countUnder(
        tags: Collection<String>,
        tag: String,
    ): Int = tags.count { key(it) != key(tag) && TagPath.isUnder(it, tag) }

    fun usage(tagsPerNote: Iterable<List<String>>): Map<String, Int> {
        val spelling = LinkedHashMap<String, String>()
        val counts = LinkedHashMap<String, Int>()
        for (tag in tagsPerNote.flatten()) {
            val key = key(tag)
            spelling.getOrPut(key) { tag }
            counts[key] = (counts[key] ?: 0) + 1
        }
        return counts.keys
            .sortedWith(
                compareByDescending<String> { counts.getValue(it) }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { spelling.getValue(it) },
            ).associate { spelling.getValue(it) to counts.getValue(it) }
    }
}

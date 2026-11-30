package com.mowtiie.writa.feature.notes

object Tags {
    const val MAX_TAG_LENGTH = 30

    private val whitespaceRun = Regex("\\s+")

    fun clean(raw: String?): String {
        if (raw == null) return ""
        return raw
            .trim()
            .replace(whitespaceRun, " ")
            .trimStart { it == '#' || it.isWhitespace() }
            .take(MAX_TAG_LENGTH)
            .trim()
    }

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

    /** Whether a note with [noteTags] belongs in the view of the tag with [selectedKey]; null is every note. */
    fun matches(
        noteTags: List<String>,
        selectedKey: String?,
    ): Boolean = selectedKey == null || noteTags.any { key(it) == selectedKey }

    /** Whether a note with [noteTags] passes a filter of [keys]: all of them, or any ([all] false); none passes all. */
    fun matchesFilter(
        noteTags: List<String>,
        keys: Set<String>,
        all: Boolean,
    ): Boolean {
        if (keys.isEmpty()) return true
        val own = noteTags.mapTo(HashSet(), ::key)
        return if (all) own.containsAll(keys) else keys.any { it in own }
    }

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

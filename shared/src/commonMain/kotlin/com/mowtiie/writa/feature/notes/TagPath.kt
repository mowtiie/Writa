package com.mowtiie.writa.feature.notes

/**
 * A tag is a path of parts joined by [SEPARATOR], such as `work/projects`. Only the note's own tags are stored:
 * `work` exists because `work/projects` does. Parts are matched ignoring case, like whole tags ([Tags.key]).
 */
object TagPath {
    const val SEPARATOR = '/'

    private val whitespaceRun = Regex("\\s+")

    /**
     * [raw] as it is written to a note: a leading `#` dropped, spaces around each part trimmed, each part cut to
     * [Tags.MAX_TAG_LENGTH] and empty parts dropped. The path as a whole has no limit.
     */
    fun tidy(raw: String): String =
        rawParts(raw)
            .map { it.take(Tags.MAX_TAG_LENGTH).trim() }
            .filter { it.isNotEmpty() }
            .joinToString(SEPARATOR.toString())

    /** Whether [tidy] has to cut a part of [raw] short. */
    fun isShortened(raw: String): Boolean = rawParts(raw).any { it.length > Tags.MAX_TAG_LENGTH }

    /** The parts of a tidy tag, top level first. */
    fun parts(tag: String): List<String> = tag.split(SEPARATOR)

    /** The last part of [tag]: what it is called under its parent. */
    fun name(tag: String): String = tag.substringAfterLast(SEPARATOR)

    /** How many tags are above [tag]; a top-level tag is at 0. */
    fun depth(tag: String): Int = tag.count { it == SEPARATOR }

    fun parent(tag: String): String? = if (SEPARATOR in tag) tag.substringBeforeLast(SEPARATOR) else null

    /** The tags above [tag], top level first: `a`, `a/b` for `a/b/c`. */
    fun ancestors(tag: String): List<String> = generateSequence(parent(tag), ::parent).toList().asReversed()

    /** The longest tag shown in full on a card or a filter chip. */
    private const val SHOWN_LENGTH = 24

    /**
     * [tag] as a card or chip shows it: a long path loses levels from the start (`…/projects/writa`), as few as
     * fit. Its own name is always whole.
     */
    fun shortened(tag: String): String {
        if (tag.length <= SHOWN_LENGTH) return tag
        val parts = parts(tag)
        if (parts.size == 1) return tag
        var kept = parts.last()
        for (part in parts.subList(1, parts.lastIndex).asReversed()) {
            val longer = "$part$SEPARATOR$kept"
            if (longer.length + 2 > SHOWN_LENGTH) break
            kept = longer
        }
        return "…$SEPARATOR$kept"
    }

    /** Whether [tag] is [ancestor] itself or anywhere below it. */
    fun isUnder(
        tag: String,
        ancestor: String,
    ): Boolean {
        val key = Tags.key(tag)
        val wanted = Tags.key(ancestor)
        return key == wanted || key.startsWith(wanted + SEPARATOR)
    }

    /** [tag] with its leading [from] replaced by [to], or unchanged when it isn't under [from]. */
    fun rename(
        tag: String,
        from: String,
        to: String,
    ): String {
        if (!isUnder(tag, from)) return tag
        // By parts, not by length: lowercasing can change how long a string is.
        return (listOf(to) + parts(tag).drop(parts(from).size)).joinToString(SEPARATOR.toString())
    }

    /**
     * [tag] once the level [removed] is taken out of the tree: what is under it moves up one, and [removed] itself
     * is gone (null). Other tags are unchanged.
     */
    fun withoutLevel(
        tag: String,
        removed: String,
    ): String? {
        if (!isUnder(tag, removed)) return tag
        if (Tags.key(tag) == Tags.key(removed)) return null
        val kept = parts(tag).toMutableList().apply { removeAt(depth(removed)) }
        return kept.joinToString(SEPARATOR.toString())
    }

    /** What [tag] is called once under [parent]; null is the top level. */
    fun movedTo(
        tag: String,
        parent: String?,
    ): String = if (parent == null) name(tag) else "$parent$SEPARATOR${name(tag)}"

    /**
     * Whether [tag] can go under [parent] (null: to the top level): somewhere it is not already, and never under
     * itself.
     */
    fun canMove(
        tag: String,
        parent: String?,
    ): Boolean {
        val now = parent(tag)
        if (parent == null) return now != null
        return !isUnder(parent, tag) && (now == null || Tags.key(now) != Tags.key(parent))
    }

    /** The parts of [raw] before they are cut: whitespace collapsed, empty ones and the leading `#` gone. */
    private fun rawParts(raw: String): List<String> {
        val parts = mutableListOf<String>()
        for (piece in raw.replace(whitespaceRun, " ").split(SEPARATOR)) {
            var part = piece.trim()
            if (parts.isEmpty()) part = part.trimStart { it == '#' || it.isWhitespace() }
            if (part.isNotEmpty()) parts += part
        }
        return parts
    }
}

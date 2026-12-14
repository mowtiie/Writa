package com.mowtiie.writa.feature.settings.importer

import com.mowtiie.writa.feature.notes.noteDate
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

/**
 * What a Markdown file says about its note above the text: a `---` front matter block (Joplin, Obsidian, Jekyll) or
 * Logseq's `key:: value` lines. Keys are lower case, and a single value is a list of one.
 */
internal class NoteProperties(
    private val values: Map<String, List<String>>,
    /** The keys whose value was written on one line, rather than as a list. */
    private val scalars: Set<String>,
    /** The text without the block. */
    val body: String,
) {
    val title: String? get() = first("title")

    val tags: List<String>
        get() {
            val key = if ("tags" in values) "tags" else "tag"
            val listed = values[key] ?: return emptyList()
            // `tags: a, b` is one value, while a tag in a list may have a comma of its own. Logseq writes `[[a]]`
            // as often as `a`.
            return listed
                .flatMap { if (key in scalars) it.split(',') else listOf(it) }
                .map { it.trim().removeSurrounding("[[", "]]").trim() }
                .filter { it.isNotEmpty() }
        }

    fun created(zone: ZoneId): String? = date(listOf("created", "date", "created_at"), zone)

    fun updated(zone: ZoneId): String? = date(listOf("updated", "modified", "updated_at"), zone)

    val pinned: Boolean get() = flag("pinned")

    val archived: Boolean get() = flag("archived")

    private fun flag(key: String): Boolean = first(key).equals("true", ignoreCase = true)

    private fun first(key: String): String? = values[key]?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }

    private fun date(
        keys: List<String>,
        zone: ZoneId,
    ): String? = keys.firstNotNullOfOrNull { key -> first(key)?.let { readDate(it, zone) } }

    companion object {
        // A key starts with a letter, so prose and list items are not taken for one.
        private val yamlKey = Regex("""^(\p{L}[\p{L}\p{N} _.-]*?):(?:\s+(.*?))?\s*$""")
        private val logseqKey = Regex("""^(\p{L}[\p{L}\p{N}_-]*)::(?:\s+(.*?))?\s*$""")
        private val blockScalar = Regex("[>|][+-]?")
        private val escapedQuote = Regex("""\\(["\\])""")

        /** [text] (with `\n` line ends) split into its properties and the rest. */
        fun of(text: String): NoteProperties = frontMatter(text) ?: logseq(text)

        /**
         * A hand-written subset of YAML: scalars, quoted and folded ones, and lists. A block with a line that is none
         * of these is not front matter but a note that starts with a rule, and is left as it is.
         */
        private fun frontMatter(text: String): NoteProperties? {
            val lines = text.split('\n')
            if (lines.first().trimEnd() != "---") return null
            val end = (1 until lines.size).firstOrNull { lines[it].trimEnd() == "---" || lines[it].trimEnd() == "..." }
            if (end == null) return null
            val values = mutableMapOf<String, List<String>>()
            val scalars = mutableSetOf<String>()
            var i = 1
            while (i < end) {
                val line = lines[i++]
                if (line.isBlank() || line.startsWith("#")) continue
                val match = yamlKey.find(line) ?: return null
                // Everything indented (or a list item) under the key belongs to it.
                val block = mutableListOf<String>()
                while (i < end && (lines[i].isBlank() || lines[i].first() in " \t" || lines[i].startsWith("- "))) {
                    if (lines[i].isNotBlank()) block += lines[i].trim()
                    i++
                }
                val key = match.groupValues[1].lowercase()
                val value = match.groupValues[2]
                values[key] = valueOf(value, block)
                if (value.isNotEmpty() && !value.startsWith("[")) scalars += key
            }
            if (values.isEmpty()) return null
            return NoteProperties(values, scalars, body(lines.drop(end + 1)))
        }

        /** The text after a block, without the blank line that usually sets it off. Any more are the note's own. */
        private fun body(lines: List<String>): String =
            lines.drop(if (lines.firstOrNull()?.isBlank() == true) 1 else 0).joinToString("\n")

        private fun valueOf(
            value: String,
            block: List<String>,
        ): List<String> =
            when {
                value.matches(blockScalar) -> {
                    listOf(block.joinToString(if (value.startsWith('>')) " " else "\n"))
                }

                value.startsWith("[") && value.endsWith("]") && !value.startsWith("[[") -> {
                    value
                        .drop(1)
                        .dropLast(1)
                        .split(',')
                        .map { unquote(it.trim()) }
                        .filter { it.isNotEmpty() }
                }

                value.isNotEmpty() -> {
                    listOf(unquote((listOf(value) + block).joinToString(" ")))
                }

                // A list; anything else nested under a key is a shape we do not read.
                block.all { it.startsWith("-") } -> {
                    block.map { unquote(it.removePrefix("-").trim()) }
                }

                else -> {
                    emptyList()
                }
            }

        private fun unquote(value: String): String =
            when {
                value.length < 2 -> value
                value.startsWith('\'') && value.endsWith('\'') -> value.drop(1).dropLast(1).replace("''", "'")
                value.startsWith('"') && value.endsWith('"') -> value.drop(1).dropLast(1).replace(escapedQuote, "$1")
                else -> value
            }

        private fun logseq(text: String): NoteProperties {
            val lines = text.split('\n')
            val properties = lines.map(logseqKey::find).takeWhile { it != null }.filterNotNull()
            if (properties.isEmpty()) return NoteProperties(emptyMap(), emptySet(), text)
            val values = properties.associate { it.groupValues[1].lowercase() to listOf(it.groupValues[2]) }
            return NoteProperties(values, values.keys, body(lines.drop(properties.size)))
        }

        /**
         * ISO-8601, Joplin's `yyyy-MM-dd HH:mm:ssZ`, or either without an offset, which is then in [zone]. A date
         * alone is noon there, so it reads as that day in nearby zones too.
         */
        private fun readDate(
            value: String,
            zone: ZoneId,
        ): String? {
            val iso = if (value.length > 10 && value[10] == ' ') value.replaceRange(10, 11, "T") else value
            val instant =
                parseOrNull { OffsetDateTime.parse(iso).toInstant() }
                    ?: parseOrNull { LocalDateTime.parse(iso).atZone(zone).toInstant() }
                    ?: parseOrNull {
                        LocalDate
                            .parse(iso)
                            .atTime(LocalTime.NOON)
                            .atZone(zone)
                            .toInstant()
                    }
            return noteDate(instant?.atOffset(ZoneOffset.UTC)?.toInstant()?.toString())
        }

        private fun <T> parseOrNull(parse: () -> T): T? =
            try {
                parse()
            } catch (_: DateTimeParseException) {
                null
            }
    }
}

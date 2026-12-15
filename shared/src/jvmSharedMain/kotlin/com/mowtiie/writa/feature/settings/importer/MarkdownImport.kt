package com.mowtiie.writa.feature.settings.importer

import com.mowtiie.writa.core.ui.markdown.MarkdownLimits
import com.mowtiie.writa.core.ui.markdown.MarkdownPlain
import com.mowtiie.writa.core.ui.markdown.NoteLinks
import com.mowtiie.writa.feature.notebooks.NotebookTree
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.feature.notes.cache.NewNote
import com.mowtiie.writa.feature.notes.noteDate
import com.mowtiie.writa.feature.settings.backup.MarkdownExport
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.time.Instant
import java.time.ZoneId

/** A file picked for import. [path] is from the folder or zip that was picked, with `/` between its parts. */
class MarkdownFile(
    val path: String,
    val bytes: ByteArray,
    val modifiedAt: Instant? = null,
)

/** What a note's folder becomes: the notebooks it goes in, a tag, or nothing. */
enum class FolderTags {
    /** The folders are notebooks, nested as they were. */
    Notebooks,
    FullPath,
    LastFolder,
    None,
}

data class MarkdownImportOptions(
    val folderTags: FolderTags = FolderTags.Notebooks,
    /** Whether `#tags` written in the text become tags of the note. */
    val inlineTags: Boolean = false,
)

/** What the files hold, for the user to confirm. */
data class MarkdownImportResult(
    /** Newest first. */
    val notes: List<NewNote>,
    /** Files that are not text this app can read. */
    val unreadable: List<String>,
    /** Files with neither a title of their own nor any text. */
    val empty: List<String>,
    /** Tags that were longer than a tag may be, as they were written. */
    val shortenedTags: List<String>,
    /** How many files are not Markdown (attachments, mostly). */
    val otherFiles: Int,
)

/**
 * Reads the Markdown files of other note apps (Joplin, Obsidian, Bear, Notion, Logseq, plain folders). A note's text
 * is changed only by taking out the properties and the heading that became its title, and by [ImportedLinks].
 */
class MarkdownImport(
    private val zone: ZoneId,
) {
    private class Parsed(
        val path: String,
        val title: String,
        val body: String,
        val tags: List<String>,
        val createdAt: String?,
        val updatedAt: String?,
        val pinned: Boolean,
        val archived: Boolean,
        val notebookPath: List<String>,
    )

    fun read(
        files: List<MarkdownFile>,
        options: MarkdownImportOptions = MarkdownImportOptions(),
    ): MarkdownImportResult {
        val parsed = mutableListOf<Parsed>()
        val unreadable = mutableListOf<String>()
        val empty = mutableListOf<String>()
        val shortened = linkedSetOf<String>()
        var otherFiles = 0
        for (file in files) {
            val path = file.path.replace('\\', '/').trimStart('/')
            // Apps keep their settings and deleted notes in hidden folders, and macOS adds its own to zips.
            if (path.split('/').any { it.startsWith('.') || it == "__MACOSX" }) continue
            if (path.substringAfterLast('.', "").lowercase() !in EXTENSIONS) {
                otherFiles++
                continue
            }
            val text = decode(file.bytes)
            if (text == null) {
                unreadable += path
                continue
            }
            val note = parse(path, text, file.modifiedAt, options, shortened)
            if (note == null) empty += path else parsed += note
        }
        val links = ImportedLinks(parsed.associate { it.path to it.title })
        val notes =
            parsed.map { note ->
                NewNote(
                    title = note.title,
                    content = links.rewrite(note.body, note.path).ifBlank { null },
                    tags = note.tags,
                    pinned = note.pinned,
                    archived = note.archived,
                    createdAt = note.createdAt,
                    updatedAt = note.updatedAt,
                    notebookPath = note.notebookPath,
                )
            }
        // An undated note will be dated now, so it is the newest there is.
        val newestFirst = notes.sortedByDescending { it.createdAt?.let(Instant::parse) ?: Instant.MAX }
        return MarkdownImportResult(newestFirst, unreadable, empty, shortened.toList(), otherFiles)
    }

    /** [notes] split into those to add and those already here: the same title and the same text. */
    fun splitDuplicates(
        notes: List<NewNote>,
        existing: List<Note>,
    ): Pair<List<NewNote>, List<NewNote>> {
        fun key(
            title: String,
            content: String?,
        ) = title.trim() to content.orEmpty().replace("\r\n", "\n").trim()

        val here = existing.mapTo(HashSet()) { key(it.title, it.content) }
        return notes.partition { key(it.title, it.content) !in here }
    }

    /** Null for a file with nothing to make a note of. */
    private fun parse(
        path: String,
        text: String,
        modifiedAt: Instant?,
        options: MarkdownImportOptions,
        shortened: MutableSet<String>,
    ): Parsed? {
        val properties = NoteProperties.of(text)
        var body = properties.body
        var title = properties.title?.replace(lineBreaks, " ")
        if (title == null) {
            val first = body.trimStart('\n').substringBefore('\n')
            val heading =
                heading
                    .find(first)
                    ?.groupValues
                    ?.get(1)
                    ?.let { MarkdownPlain.strip(it) }
                    ?.takeIf { it.isNotBlank() }
            if (heading != null) {
                title = heading
                body = body.trimStart('\n').removePrefix(first).trimStart('\n')
            }
        }
        if (title == null && body.isBlank()) return null

        // In a Writa export the archive is a folder, which is not a folder of the notes.
        val foldered = if (properties.archived) path.removePrefix("${MarkdownExport.ARCHIVE}/") else path
        val written = properties.tags + folderTags(foldered, options.folderTags) + inlineTags(body, options)
        val tags =
            written.map { raw ->
                if (raw
                        .trim()
                        .replace(whitespace, " ")
                        .trimStart('#', ' ')
                        .length > Tags.MAX_TAG_LENGTH
                ) {
                    shortened += raw
                }
                Tags.clean(raw).trimEnd('/', ' ')
            }

        val modified = noteDate(modifiedAt?.toString())
        val created = properties.created(zone)
        val updated = properties.updated(zone)
        return Parsed(
            path = path,
            title = title ?: plainName(path),
            body = body,
            tags = Tags.normalize(tags),
            createdAt = created ?: updated ?: modified,
            updatedAt = updated ?: modified.takeIf { created == null },
            pinned = properties.pinned,
            archived = properties.archived,
            notebookPath = if (options.folderTags == FolderTags.Notebooks) folders(foldered) else emptyList(),
        )
    }

    /** The folders a file was in, outermost first, as notebook names. */
    private fun folders(path: String): List<String> =
        path
            .split('/')
            .dropLast(1)
            .map { NotebookTree.clean(it.replace(notionId, "")) }
            .filter { it.isNotEmpty() }

    private fun folderTags(
        path: String,
        choice: FolderTags,
    ): List<String> {
        val folders = path.split('/').dropLast(1).map { it.replace(notionId, "") }
        return when {
            folders.isEmpty() || choice == FolderTags.None || choice == FolderTags.Notebooks -> emptyList()
            choice == FolderTags.LastFolder -> listOf(folders.last())
            else -> listOf(folders.joinToString("/"))
        }
    }

    /** `#tag`, `#tag/sub` and Bear's `#two words#`, outside code. A number alone (`#42`) is not a tag. */
    private fun inlineTags(
        body: String,
        options: MarkdownImportOptions,
    ): List<String> {
        if (!options.inlineTags || body.length > MarkdownLimits.MAX_FORMATTED_CHARS || '#' !in body) return emptyList()
        val code = NoteLinks.codeRanges(body)
        val closed = closedTag.findAll(body).toList()
        val open =
            openTag.findAll(body).filter { match ->
                closed.none { match.range.first in it.range } && match.groupValues[1].any(Char::isLetter)
            }
        return (closed + open)
            .filter { match -> code.none { match.range.first in it } }
            .sortedBy { it.range.first }
            .map { it.groupValues[1] }
    }

    /** UTF-8, or UTF-16 with its byte-order mark, with `\n` line ends; null for anything else. */
    private fun decode(bytes: ByteArray): String? {
        fun startsWith(vararg mark: Int) =
            bytes.size >= mark.size && mark.indices.all { bytes[it] == mark[it].toByte() }

        val (charset, skip) =
            when {
                startsWith(0xEF, 0xBB, 0xBF) -> Charsets.UTF_8 to 3
                startsWith(0xFF, 0xFE) -> Charsets.UTF_16LE to 2
                startsWith(0xFE, 0xFF) -> Charsets.UTF_16BE to 2
                else -> Charsets.UTF_8 to 0
            }
        val text =
            try {
                // A new decoder reports what it cannot read rather than replacing it.
                charset.newDecoder().decode(ByteBuffer.wrap(bytes, skip, bytes.size - skip)).toString()
            } catch (_: CharacterCodingException) {
                return null
            }
        // A null character means this is not text, whatever the file is called.
        if ('\u0000' in text) return null
        return text.replace("\r\n", "\n").replace('\r', '\n')
    }

    private companion object {
        val EXTENSIONS = setOf("md", "markdown")
        val whitespace = Regex("\\s+")
        val lineBreaks = Regex("""\s*\n\s*""")
        val heading = Regex("""^#[ \t]+(.+?)(?:[ \t]+#+)?[ \t]*$""")
        val openTag = Regex("""(?<!\S)#([\p{L}\p{M}\p{N}_/-]+)""")
        val closedTag = Regex("""(?<!\S)#([^\s#](?:[^#\n]*[^\s#])?)#(?=$|[\s.,;:!?)])""", RegexOption.MULTILINE)
    }
}

/** The id Notion adds to the name of every file and folder it exports. */
private val notionId = Regex(""" [0-9a-f]{32}$""")

/** The name of the file at [path], without its extension or Notion's id. */
internal fun plainName(path: String): String {
    val name = path.substringAfterLast('/').substringBeforeLast('.')
    return name.replace(notionId, "").trim().ifEmpty { name }
}

package com.mowtiie.writa.feature.settings.backup

import com.mowtiie.writa.feature.notebooks.Notebook
import com.mowtiie.writa.feature.notebooks.NotebookTree
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.noteDate
import java.io.OutputStream
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Notes as a zip of Markdown files, in the shape Obsidian and Joplin read: one file per note, named after its title,
 * with its tags and dates as front matter and its text as written. A note's notebooks are its folders, nested as the
 * notebooks are, and archived notes are in `Archive/` (with their notebooks inside it). Writa's own import gets the
 * same notes back from it.
 */
internal object MarkdownExport {
    const val ARCHIVE = "Archive"

    private const val MAX_NAME_CHARS = 100

    /** Unpacked on a phone or Linux, a name is limited in bytes, and one character can take four. */
    private const val MAX_NAME_BYTES = 200

    private val refused = Regex("""[\\/:*?"<>|\p{Cc}]""")
    private val control = Regex("""\p{Cc}""")

    /** Names Windows keeps for itself, with or without an extension. */
    private val reserved = Regex("""(?i)(con|prn|aux|nul|com\d|lpt\d)(\..*)?""")

    /** Writes the zip to [out], which stays open. */
    fun write(
        out: OutputStream,
        notes: List<Note>,
        notebooks: List<Notebook> = emptyList(),
    ) {
        val zip = ZipOutputStream(out)
        val taken = HashSet<String>()
        for (note in notes) {
            val folder = (if (note.archived) "$ARCHIVE/" else "") + folderOf(note, notebooks)
            val entry = ZipEntry(unused(folder, fileName(note.title), taken))
            // What an app without front matter goes by.
            val changed = noteDate(note.updatedAt) ?: noteDate(note.createdAt)
            if (changed != null) entry.time = Instant.parse(changed).toEpochMilli()
            zip.putNextEntry(entry)
            zip.write(text(note).encodeToByteArray())
            zip.closeEntry()
        }
        zip.finish()
        zip.flush()
    }

    /** The folders of the notebooks a note is in, each followed by a `/`; none for a note in no notebook. */
    private fun folderOf(
        note: Note,
        notebooks: List<Notebook>,
    ): String = NotebookTree.path(notebooks, note.notebookId).joinToString("") { fileName(it.name) + "/" }

    fun text(note: Note): String =
        buildString {
            append("---\n")
            append("title: ").append(quoted(note.title)).append('\n')
            if (note.tags.isNotEmpty()) {
                append("tags:\n")
                note.tags.forEach { append("  - ").append(quoted(it)).append('\n') }
            }
            noteDate(note.createdAt)?.let { append("created: ").append(it).append('\n') }
            noteDate(note.updatedAt)?.let { append("updated: ").append(it).append('\n') }
            if (note.pinned) append("pinned: true\n")
            if (note.archived) append("archived: true\n")
            append("---\n")
            val content = note.content.orEmpty()
            if (content.isNotEmpty()) append('\n').append(content)
        }

    private fun quoted(value: String): String {
        val line = value.replace(control, " ")
        return "\"" + line.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    }

    /** [title] as a file name Windows and Android take, without its extension. */
    fun fileName(title: String): String {
        var name = cut(title.replace(refused, "_").trim()).trimEnd('.', ' ')
        // A leading dot would hide the file.
        if (name.startsWith('.')) name = "_" + name.drop(1)
        if (reserved.matches(name)) name = "_$name"
        return name.ifEmpty { "Note" }
    }

    private fun cut(name: String): String {
        var end = 0
        var bytes = 0
        var characters = 0
        while (end < name.length && characters < MAX_NAME_CHARS) {
            val length = Character.charCount(name.codePointAt(end))
            bytes += name.substring(end, end + length).encodeToByteArray().size
            if (bytes > MAX_NAME_BYTES) break
            end += length
            characters++
        }
        return name.substring(0, end)
    }

    /** `name.md`, or `name (2).md` and so on: Windows takes names that differ only in case for the same file. */
    private fun unused(
        folder: String,
        name: String,
        taken: MutableSet<String>,
    ): String {
        var path = "$folder$name.md"
        var number = 2
        while (!taken.add(path.lowercase())) path = "$folder$name (${number++}).md"
        return path
    }
}

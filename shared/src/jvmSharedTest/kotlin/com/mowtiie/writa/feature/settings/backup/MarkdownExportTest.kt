package com.mowtiie.writa.feature.settings.backup

import com.mowtiie.writa.feature.notebooks.Notebook
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.cache.NewNote
import com.mowtiie.writa.feature.settings.importer.FolderTags
import com.mowtiie.writa.feature.settings.importer.ImportLoader
import com.mowtiie.writa.feature.settings.importer.MarkdownImport
import com.mowtiie.writa.feature.settings.importer.MarkdownImportOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.time.ZoneOffset
import java.util.zip.ZipInputStream

class MarkdownExportTest {
    private fun note(
        title: String,
        content: String? = "Text",
        tags: List<String> = emptyList(),
        pinned: Boolean = false,
        archived: Boolean = false,
        createdAt: String = "2026-01-02T03:04:05Z",
        updatedAt: String? = null,
        notebookId: String? = null,
    ) = Note(1, title, content, tags, pinned, archived, createdAt, updatedAt, null, notebookId = notebookId)

    private fun zip(
        notes: List<Note>,
        notebooks: List<Notebook> = emptyList(),
    ): ByteArray = ByteArrayOutputStream().also { MarkdownExport.write(it, notes, notebooks) }.toByteArray()

    private fun names(zip: ByteArray): List<String> =
        ZipInputStream(zip.inputStream()).use { input -> generateSequence { input.nextEntry?.name }.toList() }

    private fun importAgain(notes: List<Note>): List<NewNote> {
        val bytes = zip(notes)
        val loader = ImportLoader()
        loader.add(PickedFile("writa_notes.zip", null) { bytes.inputStream() })
        return MarkdownImport(ZoneOffset.ofHours(-5)).read(loader.result().files).notes
    }

    private fun asNew(note: Note) =
        NewNote(note.title, note.content, note.tags, note.pinned, note.archived, note.createdAt, note.updatedAt)

    @Test
    fun `a file has its title, tags and dates as front matter, then the text as written`() {
        val text =
            MarkdownExport.text(
                note(
                    "Plans: \"2026\"",
                    "# Heading\n\n[[Other]]",
                    listOf("work", "a, b"),
                    pinned = true,
                    updatedAt = "2026-02-03T04:05:06+00:00",
                ),
            )

        assertEquals(
            "---\ntitle: \"Plans: \\\"2026\\\"\"\ntags:\n  - \"work\"\n  - \"a, b\"\n" +
                "created: 2026-01-02T03:04:05Z\nupdated: 2026-02-03T04:05:06Z\npinned: true\n---\n\n" +
                "# Heading\n\n[[Other]]",
            text,
        )
    }

    private val work = Notebook("w", "Work", null, "t", null)
    private val projects = Notebook("p", "Projects", "w", "t", null)

    @Test
    fun `a note is in the folders of its notebooks and an archived one under Archive`() {
        val notes =
            listOf(
                note("Plan", notebookId = "p"),
                note("Old", archived = true, notebookId = "w"),
                note("Loose"),
                // A notebook that is gone reads as none.
                note("Orphan", notebookId = "gone"),
            )

        val names = names(zip(notes, listOf(work, projects)))

        assertEquals(listOf("Work/Projects/Plan.md", "Archive/Work/Old.md", "Loose.md", "Orphan.md"), names)
    }

    @Test
    fun `a notebook name with a character a folder cannot have is made safe`() {
        val odd = Notebook("o", "a/b: c?", null, "t", null)

        assertEquals(listOf("a_b_ c_/Note.md"), names(zip(listOf(note("Note", notebookId = "o")), listOf(odd))))
    }

    @Test
    fun `importing an export gives back the notebooks as folders to make`() {
        val bytes =
            zip(
                listOf(note("Plan", notebookId = "p"), note("Old", archived = true, notebookId = "w")),
                listOf(work, projects),
            )
        val loader = ImportLoader()
        loader.add(PickedFile("writa_notes.zip", null) { bytes.inputStream() })

        val read = MarkdownImport(ZoneOffset.UTC).read(loader.result().files).notes

        assertEquals(listOf("Work", "Projects"), read.first { it.title == "Plan" }.notebookPath)
        val old = read.first { it.title == "Old" }
        assertEquals(listOf("Work"), old.notebookPath)
        assertTrue(old.archived)
    }

    @Test
    fun `importing an export gives back the same notes`() {
        val notes =
            listOf(
                note("Plain", createdAt = "2026-01-10T00:00:00Z"),
                note("Quotes \" and \\ back\\slashes", "a\n", listOf("a, b", "c: d", "[e]", "true")),
                note("Two  spaces # not a comment", "\n\nStarts after blank lines\n\n"),
                note("A rule first", "---\ntitle: not this one\n---\n", pinned = true),
                note("A heading first", "# Another title\nText", updatedAt = "2026-03-01T10:00:00Z"),
                note("Logseq-like", "key:: value"),
                note("Empty", content = null),
                note("Put away", "Old", listOf("Personal/Tech"), archived = true, pinned = true),
                note("Links", "[[Plain]] [web](https://example.com/a.md) `[[Put away]]` #tag"),
                note(".hidden / name?", "x"),
                note("Ünï 😀 " + "long ".repeat(60).trim(), "y"),
                note("Same", "one"),
                note("same", "two"),
            )

        val back = importAgain(notes)

        assertEquals(notes.map(::asNew).sortedBy { it.title }, back.sortedBy { it.title })
    }

    @Test
    fun `file names are safe, short, different and keep archived notes apart`() {
        val names =
            names(
                zip(
                    listOf(
                        note("a/b:c*?\"<>|d"),
                        note("Trailing dots..."),
                        note(".env"),
                        note("CON"),
                        note("Same"),
                        note("SAME"),
                        note("same", archived = true),
                        note("x".repeat(300)),
                        note("..."),
                    ),
                ),
            )

        assertEquals(
            listOf(
                "a_b_c______d.md",
                "Trailing dots.md",
                "_env.md",
                "_CON.md",
                "Same.md",
                "SAME (2).md",
                "Archive/same.md",
                "x".repeat(100) + ".md",
                "Note.md",
            ),
            names,
        )
        assertTrue(MarkdownExport.fileName("😀".repeat(100)).encodeToByteArray().size <= 200)
    }

    @Test
    fun `another app's Archive folder is still a folder`() {
        val loader = ImportLoader()
        loader.add(PickedFile("Archive/a.md", null) { "Text".byteInputStream() })

        val note =
            MarkdownImport(ZoneOffset.UTC)
                .read(loader.result().files, MarkdownImportOptions(folderTags = FolderTags.FullPath))
                .notes
                .single()

        assertEquals(listOf("Archive"), note.tags)
        assertTrue(!note.archived)
    }
}

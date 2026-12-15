package com.mowtiie.writa.feature.settings.importer

import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.cache.NewNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.ZoneOffset

/** The reader on the compatibility fixtures, one source app at a time, and its rules on small texts. */
class MarkdownImportTest {
    private val import = MarkdownImport(ZoneOffset.ofHours(8))

    private fun fixtures(folder: String): List<MarkdownFile> {
        val readme = File(requireNotNull(javaClass.classLoader?.getResource("markdown-compat/README.md")).toURI())
        val root = File(readme.parentFile, folder)
        return root
            .walk()
            .filter { it.isFile }
            .map { MarkdownFile(it.relativeTo(root).invariantSeparatorsPath, it.readBytes()) }
            .sortedBy { it.path }
            .toList()
    }

    private fun file(
        path: String,
        text: String,
        modifiedAt: Instant? = null,
    ) = MarkdownFile(path, text.encodeToByteArray(), modifiedAt)

    private fun read(
        vararg files: MarkdownFile,
        options: MarkdownImportOptions = MarkdownImportOptions(),
    ) = import.read(files.toList(), options)

    private fun single(
        text: String,
        options: MarkdownImportOptions = MarkdownImportOptions(),
    ) = read(file("Name.md", text), options = options).notes.single()

    /** Folders as tags, the way imports worked before notebooks. */
    private val asTags = MarkdownImportOptions(folderTags = FolderTags.FullPath)

    private fun MarkdownImportResult.note(title: String): NewNote = notes.single { it.title == title }

    // ---------------------------- the source apps ----------------------------

    @Test
    fun `a Joplin export keeps titles, folders, tags and dates`() {
        val result = import.read(fixtures("joplin-frontmatter"), asTags)

        val router = result.note("Router setup")
        assertEquals(listOf("home", "how to", "Personal/Tech"), router.tags)
        assertEquals("2025-03-01T09:05:00Z", router.createdAt)
        assertEquals("2025-03-04T18:20:11Z", router.updatedAt)
        assertTrue(router.content!!.startsWith("## Contents\n"))
        // A link to another exported file points at its note; a heading link is left for the renderer.
        assertTrue("See [[Weekly plan: home|the shopping list]]." in router.content!!)
        assertTrue("[Step 1](#step-1)" in router.content!!)
        val long =
            result.note(
                "A very long meeting title that Joplin folds over two lines because it is longer than the width it " +
                    "writes YAML at",
            )
        assertEquals(listOf("a tag that is far longer than", "Work"), long.tags)
        assertEquals(listOf("a tag that is far longer than thirty characters"), result.shortenedTags)
        // Newest first.
        assertEquals(listOf("Weekly plan: home", long.title, "Router setup"), result.notes.map { it.title })
    }

    @Test
    fun `a plain Joplin export counts its attachments`() {
        val result = import.read(fixtures("joplin-markdown"), asTags)

        assertEquals(listOf("Trip"), result.notes.map { it.title })
        assertEquals(listOf("Notes"), result.notes.single().tags)
        assertTrue("![receipt.png](../_resources/" in result.notes.single().content!!)
        assertEquals(1, result.otherFiles)
    }

    @Test
    fun `an Obsidian vault reads both tag forms and keeps its links working`() {
        val result = import.read(fixtures("obsidian"), asTags)

        val home = result.note("Home")
        assertEquals(listOf("index", "area/home"), home.tags)
        assertEquals("Go to [[Garden|the garden]]", home.content!!.substringBefore(" or"))
        assertTrue("[[Garden#Spring jobs]]" in home.content!!)
        assertTrue("![[img.png]]" in home.content!!)
        val garden = result.note("Garden")
        assertEquals(listOf("garden", "Projects"), garden.tags)
        // A date alone is noon here, and a time with an offset keeps it.
        assertEquals("2025-04-12T04:00:00Z", garden.createdAt)
        assertEquals("2025-05-01T23:30:00Z", garden.updatedAt)
        assertEquals(1, result.otherFiles)
    }

    @Test
    fun `inline tags are read only when asked, and only outside code and links`() {
        val result = import.read(fixtures("obsidian"), MarkdownImportOptions(FolderTags.None, inlineTags = true))

        assertEquals(listOf("garden", "todo", "seeds/beans"), result.note("Garden").tags)
    }

    @Test
    fun `a Bear note takes its title from the heading`() {
        val result = import.read(fixtures("bear"), MarkdownImportOptions(inlineTags = true))

        val note = result.notes.single()
        assertEquals("Reading list", note.title)
        assertEquals(listOf("books/to read", "books"), note.tags)
        assertTrue(note.content!!.startsWith("#books/to read# #books\n"))
    }

    @Test
    fun `a Notion export loses the ids and links its pages`() {
        val result = import.read(fixtures("notion"), asTags)

        val trip = result.note("Trip planning")
        val packing = result.note("Packing list")
        assertEquals(emptyList<String>(), trip.tags)
        assertEquals(listOf("Trip planning"), packing.tags)
        assertTrue("See the [[Packing list]]." in trip.content!!)
        assertTrue("- [[Trip planning|Back]]" in packing.content!!)
        assertTrue("Missing%20page%2000000000000000000000000000000000.md)" in packing.content!!)
    }

    @Test
    fun `Logseq properties become the title and tags`() {
        val result = import.read(fixtures("logseq"), MarkdownImportOptions(FolderTags.None))

        val ideas = result.note("Writa ideas")
        assertEquals(listOf("ideas", "app"), ideas.tags)
        assertTrue(ideas.content!!.startsWith("- First block\n"))
        assertTrue("collapsed:: true" in ideas.content!!)
        assertEquals("2026_01_05", result.notes.single { it != ideas }.title)
    }

    @Test
    fun `every encoding reads the same, and what is not text is reported`() {
        val result = import.read(fixtures("encodings"))

        assertEquals(List(4) { "Héllo ✓" }, result.notes.map { it.title })
        assertEquals(setOf("Line one 😀\nLine two\n"), result.notes.map { it.content }.toSet())
        assertEquals(listOf("latin1.md"), result.unreadable)
        assertEquals(listOf("empty.md"), result.empty)
    }

    // ---------------------------- the rules ----------------------------

    @Test
    fun `a title comes from the properties, then a first heading, then the file name`() {
        assertEquals("Given", single("---\ntitle: Given\n---\n# Heading\n").title)
        assertEquals("# Heading\n", single("---\ntitle: Given\n---\n# Heading\n").content)
        assertEquals("Heading", single("\n# **Heading** #\n\nText").title)
        assertEquals("Text", single("\n# **Heading** #\n\nText").content)
        assertEquals("Name", single("Text\n# Later").title)
        assertEquals("Name", single("## Section\nText").title)
    }

    @Test
    fun `a note that starts with a rule is not mistaken for front matter`() {
        for (text in listOf("---\nJust text\n---\nMore", "---\ntitle: x\nunclosed", "---\n\n---\nMore")) {
            assertEquals(text, single(text).content)
        }
    }

    @Test
    fun `an unreadable date is left out, and the file's own time stands in for a missing one`() {
        val time = Instant.parse("2025-06-07T08:09:10Z")

        val dated = read(file("a.md", "---\ncreated: last week\n---\nText", time)).notes.single()
        val undated = single("Text")

        assertEquals("2025-06-07T08:09:10Z", dated.createdAt)
        assertEquals("2025-06-07T08:09:10Z", dated.updatedAt)
        assertNull(undated.createdAt)
        assertNull(undated.updatedAt)
    }

    @Test
    fun `a time without an offset is this zone's`() {
        assertEquals("2025-01-01T01:30:00Z", single("---\ncreated: 2025-01-01 09:30\n---\nx").createdAt)
    }

    @Test
    fun `a title alone is still a note`() {
        assertNull(single("---\ntitle: Only a title\n---\n").content)
        assertEquals("Only a heading", single("# Only a heading\n").title)
        assertEquals(listOf("blank.md"), read(file("blank.md", " \n\n")).empty)
    }

    @Test
    fun `hidden folders are passed over without a word`() {
        val result = read(file(".obsidian/x.md", "x"), file(".trash/y.md", "y"), file("__MACOSX/z.md", "z"))

        assertTrue(result.notes.isEmpty())
        assertEquals(0, result.otherFiles)
    }

    @Test
    fun `the folder tag can be the whole path, the last folder or none`() {
        fun tags(choice: FolderTags) =
            read(file("A/B/n.md", "x"), options = MarkdownImportOptions(choice)).notes.single().tags

        assertEquals(listOf("A/B"), tags(FolderTags.FullPath))
        assertEquals(listOf("B"), tags(FolderTags.LastFolder))
        assertEquals(emptyList<String>(), tags(FolderTags.None))
    }

    @Test
    fun `links in code, to the web or outside the import are left alone`() {
        val text = "`[a](b.md)` [b](https://example.com/b.md) [c](c.md) [d](../b.md)\n\n```\n[[b]] [a](b.md)\n```\n"

        val note = read(file("a.md", text), file("b.md", "# Bee\nx")).notes.single { it.title == "a" }

        assertEquals(text, note.content)
    }

    @Test
    fun `links follow a note to the title it ended up with`() {
        val text = "[[b]] [[B#Part]] [[b|bee]] | [[b\\|x]] | [e](<sub/b c.md#part>) [[other]]"

        val note =
            read(file("a.md", text), file("b.md", "# Bee\nx"), file("sub/b c.md", "y"))
                .notes
                .single { it.title == "a" }

        assertEquals("[[Bee]] [[Bee#Part]] [[Bee|bee]] | [[Bee\\|x]] | [[b c#part|e]] [[other]]", note.content)
    }

    @Test
    fun `a note already here with the same title and text is set apart`() {
        fun note(
            title: String,
            content: String?,
        ) = Note(1, title, content, emptyList(), false, false, "", null, null)

        fun new(
            title: String,
            content: String?,
        ) = NewNote(title, content, emptyList(), false, false)

        val (add, duplicates) =
            import.splitDuplicates(
                listOf(new("A", "one"), new("A", "two"), new("B", null)),
                listOf(note("A", "one\r\n"), note("B", "")),
            )

        assertEquals(listOf("two"), add.map { it.content })
        assertEquals(listOf("A", "B"), duplicates.map { it.title })
    }

    @Test
    fun `folders become nested notebooks unless asked for tags`() {
        val result = import.read(fixtures("joplin-frontmatter"))

        val router = result.note("Router setup")
        assertEquals(listOf("Personal", "Tech"), router.notebookPath)
        assertEquals(listOf("home", "how to"), router.tags)
        // Asked for tags, the notebooks are not made.
        assertEquals(
            emptyList<String>(),
            import.read(fixtures("joplin-frontmatter"), asTags).note("Router setup").notebookPath,
        )
    }

    @Test
    fun `a Notion page's folder is a notebook without the id Notion adds`() {
        val packing = import.read(fixtures("notion")).note("Packing list")

        assertEquals(listOf("Trip planning"), packing.notebookPath)
        assertEquals(emptyList<String>(), packing.tags)
    }

    @Test
    fun `a notebook name is cleaned and an empty folder name leaves a level out`() {
        val notes =
            import
                .read(
                    listOf(file("  Work   Stuff /  /a.md", "# A\nText"), file("x".repeat(100) + "/b.md", "# B\nText")),
                ).notes

        assertEquals(listOf("Work Stuff"), notes.first { it.title == "A" }.notebookPath)
        assertEquals(
            60,
            notes
                .first { it.title == "B" }
                .notebookPath
                .single()
                .length,
        )
    }
}

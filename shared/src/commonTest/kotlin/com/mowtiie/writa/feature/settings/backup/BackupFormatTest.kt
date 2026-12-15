package com.mowtiie.writa.feature.settings.backup

import kotlinx.io.Buffer
import kotlinx.io.RawSink
import kotlinx.io.RawSource
import kotlinx.io.buffered
import kotlinx.io.readByteArray
import kotlinx.io.writeString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class BackupFormatTest {
    private val format = BackupFormat()
    private val exportedAt = Instant.parse(GoldenFiles.EXPORTED_AT)

    private fun writeBytes(notes: List<BackupNote>): ByteArray {
        val out = Buffer()
        format.write(out, notes, exportedAt)
        return out.readByteArray()
    }

    private fun write(vararg notes: BackupNote): String = writeBytes(notes.toList()).decodeToString()

    private fun read(json: String): List<BackupNote> = format.read(Buffer().apply { writeString(json) })

    private fun note(
        title: String = "t",
        content: String = "c",
        createdAt: String? = null,
        tags: List<String> = emptyList(),
        pinned: Boolean = false,
        archived: Boolean = false,
    ) = BackupNote(title, content, createdAt, tags, pinned, archived)

    private fun root(text: String) = Json.parseToJsonElement(text).jsonObject

    // ---------------------------- files the 2.0 app wrote ----------------------------

    @Test
    fun theFilesTheAndroidAppWroteAreWrittenByteForByte() {
        assertContentEquals(GoldenFiles.FULL.encodeToByteArray(), writeBytes(GoldenFiles.notes))
        assertContentEquals(GoldenFiles.EMPTY.encodeToByteArray(), writeBytes(emptyList()))
    }

    @Test
    fun theFilesTheAndroidAppWroteAreReadBackExactly() {
        assertEquals(GoldenFiles.notes, read(GoldenFiles.FULL))
        assertEquals(emptyList(), read(GoldenFiles.EMPTY))
    }

    @Test
    fun lineSeparatorsAreEscapedEvenWhenAWriteSplitsThem() {
        // Long enough that the encoder hands the text over in several writes, at every possible split point.
        for (padding in 0 until 3) {
            val content = "x".repeat(8_190 + padding) + "  ".repeat(5_000)
            val text = write(note(content = content))

            assertFalse(' ' in text || ' ' in text)
            assertEquals(content, read(text).single().content)
        }
    }

    // ---------------------------- notebooks ----------------------------

    @Test
    fun aNotesNotebooksAreWrittenAsAPathAndReadBack() {
        val filed = note(title = "In a notebook").copy(notebook = listOf("Work", "Projects"))

        val text = write(filed, note(title = "Loose"))

        val entries = root(text).getValue("notes").jsonArray.map { it.jsonObject }
        assertEquals(
            listOf("Work", "Projects"),
            entries[0].getValue("notebook").jsonArray.map { it.jsonPrimitive.content },
        )
        // A note in no notebook has no key, so its entry is what older versions wrote.
        assertFalse("notebook" in entries[1])
        assertEquals(listOf(listOf("Work", "Projects"), emptyList()), read(text).map { it.notebook })
    }

    @Test
    fun aNotebookOfTheWrongTypeOrWithBlankNamesIsDropped() {
        val read =
            read(
                """{"version":1,"notes":[
                {"title":"a","content":"","notebook":"Work"},
                {"title":"b","content":"","notebook":["Work"," ",3,"Home"]}]}""",
            )

        assertEquals(listOf(emptyList(), listOf("Work", "Home")), read.map { it.notebook })
    }

    // ---------------------------- writing ----------------------------

    @Test
    fun theFileHasTheDocumentedStructureAndNoIds() {
        val file = root(write(note("T", "C", createdAt = "2026-01-01T00:00:00Z")))

        assertEquals(
            1,
            file
                .getValue("version")
                .jsonPrimitive.content
                .toInt(),
        )
        assertEquals(
            exportedAt.toEpochMilliseconds(),
            file
                .getValue("exportedAt")
                .jsonPrimitive.content
                .toLong(),
        )
        val entry =
            file
                .getValue("notes")
                .jsonArray
                .single()
                .jsonObject
        assertEquals(setOf("title", "content", "createdAt"), entry.keys)
        assertEquals("T", entry.getValue("title").jsonPrimitive.content)
        assertFalse("id" in entry)
    }

    @Test
    fun optionalFieldsAreWrittenOnlyWhenSet() {
        val plain =
            root(write(note()))
                .getValue("notes")
                .jsonArray
                .single()
                .jsonObject
        val full =
            root(write(note(tags = listOf("a", "b"), pinned = true, archived = true)))
                .getValue("notes")
                .jsonArray
                .single()
                .jsonObject

        assertEquals(setOf("title", "content"), plain.keys)
        assertEquals(setOf("title", "content", "pinned", "archived", "tags"), full.keys)
        assertEquals(listOf("a", "b"), full.getValue("tags").jsonArray.map { it.jsonPrimitive.content })
    }

    @Test
    fun theEditDateIsWrittenAndReadBack() {
        val dated = note("T", createdAt = "2026-01-01T00:00:00Z").copy(updatedAt = "2026-02-01T00:00:00Z")

        val text = write(dated)

        assertTrue(text.contains("\"updatedAt\": \"2026-02-01T00:00:00Z\""))
        assertEquals(dated, read(text).single())
    }

    @Test
    fun anEmptyBackupIsStillAValidFile() {
        assertEquals(JsonArray(emptyList()), root(write()).getValue("notes"))
        assertEquals(emptyList(), read(write()))
    }

    @Test
    fun writingFlushesButLeavesTheStreamOpenForTheCaller() {
        val out = ClosingSink()

        format.write(out.buffered(), listOf(note()), exportedAt)

        assertFalse(out.closed)
        assertTrue(out.received.size > 0)
    }

    // ---------------------------- the round trip ----------------------------

    @Test
    fun exportedNotesComeBackExactly() {
        val notes =
            listOf(
                note("First", "line one\nline two", createdAt = "2026-01-01T00:00:00Z"),
                note("Unicode é中文 😀", "quote \" backslash \\ tab \t slash /"),
                note("Empty content", ""),
                note("Flags", "x", tags = listOf("Work", "Home Office"), pinned = true, archived = true),
                note("Control", "bell \u0007 separator   end"),
            )

        assertEquals(notes, read(write(*notes.toTypedArray())))
    }

    @Test
    fun markdownComesBackExactly() {
        val notes = listOf(note("Markdown", GoldenFiles.MARKDOWN), note("Literal", "2 * 3 # not a heading _x_"))

        assertEquals(notes, read(write(*notes.toTypedArray())))
    }

    @Test
    fun aHugeBackupStreamsThrough() {
        val big = "x".repeat(5_000_000)
        val notes = List(2_000) { note("Note $it", "body $it") } + note("Big", big)

        val back = read(write(*notes.toTypedArray()))

        assertEquals(2_001, back.size)
        assertEquals("Note 1999", back[1999].title)
        assertEquals(big, back.last().content)
    }

    @Test
    fun readingLeavesTheStreamOpenForTheCaller() {
        val input = ClosingSource(write(note()).encodeToByteArray())

        format.read(input.buffered())

        assertFalse(input.closed)
    }

    // ---------------------------- reading what other files hold ----------------------------

    @Test
    fun theKeysMayComeInAnyOrder() {
        val reordered =
            """{"notes":[{"content":"c","title":"t","tags":["a"],"pinned":true}],"exportedAt":1,"version":1}"""

        assertEquals(listOf(note("t", "c", tags = listOf("a"), pinned = true)), read(reordered))
    }

    @Test
    fun aNewerVersionAfterTheNotesIsStillRejected() {
        val error =
            assertFailsWith<UnsupportedBackupVersionException> { read("""{"notes":[{"title":"t"}],"version":2}""") }

        assertEquals(2, error.version)
    }

    @Test
    fun aNewerVersionBeforeTheNotesIsRejectedToo() {
        assertFailsWith<UnsupportedBackupVersionException> { read("""{"version":99,"notes":[]}""") }
    }

    @Test
    fun aVersionWrittenAsTextOrWithAZeroFractionIsReadAsTheNumber() {
        assertEquals(1, read("""{"version":"1","notes":[{"title":"t"}]}""").size)
        assertEquals(1, read("""{"version":1.0,"notes":[{"title":"t"}]}""").size)
    }

    @Test
    fun aByteOrderMarkAndLeadingSpacesAreSkipped() {
        val file = "  \n " + write(note("t"))

        assertEquals(listOf("t"), read(file).map { it.title })
    }

    @Test
    fun aFileWithoutAVersionIsAccepted() {
        assertEquals(1, read("""{"notes":[{"title":"t"}]}""").size)
    }

    @Test
    fun entriesWithoutAUsableTitleAreSkipped() {
        val json =
            """{"version":1,"notes":[
                {"content":"no title"},
                {"title":null},
                {"title":42},
                {"title":true},
                {"title":"  "},
                {"title":"keep","content":"c"}
            ]}"""

        assertEquals(listOf("keep"), read(json).map { it.title })
    }

    @Test
    fun unknownFieldsAndNestedValuesAreIgnored() {
        val json =
            """{"version":1,"future":{"a":[1,2,{"b":null}]},"notes":[
                {"title":"t","content":"c","extra":{"deep":{"deeper":[1,2,3]}},"list":[[],[{}]],"createdAt":5}
            ]}"""

        assertEquals(listOf(note("t", "c")), read(json))
    }

    @Test
    fun entriesThatAreNotObjectsAreSkipped() {
        assertEquals(listOf("keep"), read("""{"notes":["text",7,null,[1],{"title":"keep"},true]}""").map { it.title })
    }

    @Test
    fun valuesOfTheWrongTypeAreIgnored() {
        val json =
            """{"notes":[{"title":"t","content":5,"pinned":"yes","archived":1,"tags":"work","createdAt":false}]}"""

        assertEquals(listOf(note("t", "")), read(json))
    }

    @Test
    fun flagsWrittenAsTextAreNotFlags() {
        assertEquals(listOf(note("t", "")), read("""{"notes":[{"title":"t","pinned":"true","archived":"false"}]}"""))
    }

    @Test
    fun onlyTextTagsAreKeptAndTheyAreCleanedUp() {
        val json = """{"notes":[{"title":"t","tags":[1," #Work ","work",null,{"x":1},"Home",true]}]}"""

        assertEquals(listOf("Work", "Home"), read(json).single().tags)
    }

    @Test
    fun notesFromSeveralArraysAreAllKept() {
        assertEquals(listOf("a", "b"), read("""{"notes":[{"title":"a"}],"notes":[{"title":"b"}]}""").map { it.title })
    }

    // ---------------------------- files that are not backups ----------------------------

    @Test
    fun aFileWithoutAUsableNotesArrayIsRejected() {
        for (json in listOf("""{"version":1}""", """{"notes":null}""", """{"notes":{}}""", """{"notes":"x"}""", "{}")) {
            assertFailsWith<InvalidBackupException>(json) { read(json) }
        }
    }

    @Test
    fun filesThatAreNotJsonObjectsAreRejected() {
        val files =
            listOf("not json at all", "[1,2,3]", "", "  ", "null", "42", "\"text\"", "{", """{"notes":[{"title":"t"""")
        for (json in files) {
            assertFailsWith<InvalidBackupException>(json) { read(json) }
        }
    }

    @Test
    fun aVersionThatIsNotANumberIsRejected() {
        val files =
            listOf(
                """{"version":"abc","notes":[]}""",
                """{"version":1.5,"notes":[]}""",
                """{"version":null,"notes":[]}""",
                """{"version":true,"notes":[]}""",
                """{"version":[1],"notes":[]}""",
            )
        for (json in files) {
            assertFailsWith<InvalidBackupException>(json) { read(json) }
        }
    }

    @Test
    fun aFileCutOffInTheMiddleIsRejected() {
        val whole = write(note("a", "x".repeat(1000)), note("b"))

        val error = assertFailsWith<InvalidBackupException> { read(whole.substring(0, whole.length / 2)) }

        assertEquals("The backup file is cut off", error.message)
    }

    private class ClosingSink : RawSink {
        val received = Buffer()
        var closed = false

        override fun write(
            source: Buffer,
            byteCount: Long,
        ) = received.write(source, byteCount)

        override fun flush() = Unit

        override fun close() {
            closed = true
        }
    }

    private class ClosingSource(
        bytes: ByteArray,
    ) : RawSource {
        private val inner = Buffer().apply { write(bytes) }
        var closed = false

        override fun readAtMostTo(
            sink: Buffer,
            byteCount: Long,
        ): Long = inner.readAtMostTo(sink, byteCount)

        override fun close() {
            closed = true
        }
    }
}

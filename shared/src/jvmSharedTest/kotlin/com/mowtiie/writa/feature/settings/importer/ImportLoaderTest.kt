package com.mowtiie.writa.feature.settings.importer

import com.mowtiie.writa.feature.settings.backup.PickedFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.ZoneOffset
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ImportLoaderTest {
    private fun zip(vararg entries: Pair<String, String>): ByteArray =
        zipBytes(entries.map { it.first to it.second.encodeToByteArray() })

    private fun zipBytes(entries: List<Pair<String, ByteArray>>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            for ((name, bytes) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private fun picked(
        path: String,
        bytes: ByteArray,
    ) = PickedFile(path, null) { bytes.inputStream() }

    private fun load(
        vararg files: PickedFile,
        limits: ImportLimits = ImportLimits(),
    ): LoadedFiles = ImportLoader(limits).apply { files.forEach(::add) }.result()

    private fun paths(loaded: LoadedFiles) = loaded.files.map { it.path }

    @Test
    fun `a zipped Notion export imports like the folder it was`() {
        val readme = File(requireNotNull(javaClass.classLoader?.getResource("markdown-compat/README.md")).toURI())
        val root = File(readme.parentFile, "notion")
        val entries =
            root
                .walk()
                .filter { it.isFile }
                .map { it.relativeTo(root).invariantSeparatorsPath to it.readBytes() }
                .toList()

        val loaded = load(picked("Export-1.zip", zipBytes(entries)))
        val result = MarkdownImport(ZoneOffset.UTC).read(loaded.files)

        assertEquals(setOf("Trip planning", "Packing list"), result.notes.map { it.title }.toSet())
    }

    @Test
    fun `notes keep their bytes, and other files are only counted`() {
        val loaded = load(picked("a.zip", zip("n.md" to "Text", "pic.png" to "xxxx")))

        assertEquals(listOf("n.md", "pic.png"), paths(loaded))
        assertEquals(listOf(4, 0), loaded.files.map { it.bytes.size })
    }

    @Test
    fun `a folder that only wraps the zip is dropped`() {
        val wrapped = zip("Vault/a.md" to "a", "Vault/Sub/b.md" to "b", "__MACOSX/Vault/._a.md" to "x")

        assertTrue(paths(load(picked("Vault.zip", wrapped))).containsAll(listOf("a.md", "Sub/b.md")))
        // Any other folder is a folder of the notes.
        assertEquals(listOf("Work/a.md"), paths(load(picked("notes.zip", zip("Work/a.md" to "a")))))
    }

    @Test
    fun `entries that climb out of the zip are left out`() {
        val loaded = load(picked("a.zip", zip("../up.md" to "1", "a/../../up.md" to "2", "/ok.md" to "3")))

        assertEquals(listOf("ok.md"), paths(loaded))
    }

    @Test
    fun `a note too large is skipped and named`() {
        val limits = ImportLimits(noteBytes = 4)

        val loaded = load(picked("a.zip", zip("big.md" to "12345", "ok.md" to "1234")), limits = limits)
        val loose = load(picked("big.md", "12345".encodeToByteArray()), limits = limits)

        assertEquals(listOf("ok.md"), paths(loaded))
        assertEquals(listOf("big.md"), loaded.tooLarge)
        assertEquals(listOf("big.md"), loose.tooLarge)
        assertTrue(loose.files.isEmpty())
    }

    @Test
    fun `too many files, or too much to unpack, stops the import`() {
        val two = zip("a.md" to "1234", "b.md" to "1234")

        for (
        limits in
        listOf(ImportLimits(files = 1), ImportLimits(allNoteBytes = 5), ImportLimits(unpackedBytes = 5))
        ) {
            assertThrows(ImportTooLargeException::class.java) { load(picked("a.zip", two), limits = limits) }
        }
        // Attachments count towards what a zip unpacks to.
        assertThrows(ImportTooLargeException::class.java) {
            load(picked("a.zip", zip("big.png" to "123456")), limits = ImportLimits(unpackedBytes = 5))
        }
    }

    @Test
    fun `a zip inside a picked folder is not opened`() {
        val loaded = load(picked("sub/old.zip", zip("n.md" to "Text")))

        assertEquals(listOf("sub/old.zip"), paths(loaded))
    }
}

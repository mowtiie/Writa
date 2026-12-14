package com.mowtiie.writa.feature.settings.importer

import com.mowtiie.writa.feature.settings.backup.PickedFile
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipInputStream

/** More than an import takes: the folder or zip picked is not a set of notes. */
class ImportTooLargeException : IOException("Too much to import")

/** How much an import will read. */
data class ImportLimits(
    val files: Int = 20_000,
    val noteBytes: Int = 5 * 1024 * 1024,
    val allNoteBytes: Long = 100L * 1024 * 1024,
    /** Everything a zip unpacks to, attachments included, so a zip made to explode is given up on. */
    val unpackedBytes: Long = 2L * 1024 * 1024 * 1024,
    val folderDepth: Int = 32,
)

/** What was read, for [MarkdownImport]. Only notes have their bytes; other files are only counted. */
class LoadedFiles(
    val files: List<MarkdownFile>,
    /** Notes too large to read. */
    val tooLarge: List<String>,
)

/** Reads picked files, opening zips, within [limits]. One loader reads one import. */
class ImportLoader(
    private val limits: ImportLimits = ImportLimits(),
) {
    private val files = mutableListOf<MarkdownFile>()
    private val tooLarge = mutableListOf<String>()
    private var count = 0
    private var noteBytes = 0L
    private var unpackedBytes = 0L

    fun result() = LoadedFiles(files, tooLarge)

    /** @throws ImportTooLargeException @throws IOException */
    fun add(file: PickedFile) {
        // A zip inside a picked folder is one more attachment; only a picked zip is opened.
        if (file.path.endsWith(".zip", ignoreCase = true) && '/' !in file.path) {
            addZip(file)
            return
        }
        count()
        val bytes = if (isNote(file.path)) file.open().use { readNote(file.path, it) } ?: return else NO_BYTES
        files += MarkdownFile(file.path, bytes, file.modifiedAt)
    }

    private fun addZip(zip: PickedFile) {
        val entries = mutableListOf<MarkdownFile>()
        ZipInputStream(zip.open().buffered()).use { input ->
            while (true) {
                val entry = input.nextEntry ?: break
                if (entry.isDirectory) continue
                count()
                val path = safePath(entry.name)
                if (path != null && isNote(path)) {
                    val bytes = readNote(path, input)
                    if (bytes != null) {
                        unpacked(bytes.size.toLong())
                        entries += MarkdownFile(path, bytes, entry.lastModifiedTime?.toInstant())
                    }
                } else if (path != null) {
                    entries += MarkdownFile(path, NO_BYTES)
                }
                // Reads past what is left of the entry, which closing it would do unmeasured.
                drain(input)
            }
        }
        files += withoutWrapper(entries, zip.path.dropLast(".zip".length))
    }

    /** Zipping a folder puts it inside the zip under its own name, which is not a folder of the notes. */
    private fun withoutWrapper(
        entries: List<MarkdownFile>,
        zipName: String,
    ): List<MarkdownFile> {
        val wrapper = "$zipName/"
        val kept = entries.filterNot { it.path.startsWith("__MACOSX/") }
        if (kept.isEmpty() || !kept.all { it.path.startsWith(wrapper, ignoreCase = true) }) return entries
        return kept.map { MarkdownFile(it.path.substring(wrapper.length), it.bytes, it.modifiedAt) }
    }

    /** [name] as a path inside the zip, or null for one that climbs out of it or goes too deep. */
    private fun safePath(name: String): String? {
        val parts = name.replace('\\', '/').split('/').filter { it.isNotEmpty() && it != "." }
        val unsafe = parts.isEmpty() || parts.size > limits.folderDepth || parts.any { it == ".." }
        return if (unsafe) null else parts.joinToString("/")
    }

    private fun isNote(path: String): Boolean {
        val extension = path.substringAfterLast('.', "")
        return extension.equals("md", ignoreCase = true) || extension.equals("markdown", ignoreCase = true)
    }

    private fun count() {
        if (++count > limits.files) throw ImportTooLargeException()
    }

    private fun unpacked(bytes: Long) {
        unpackedBytes += bytes
        if (unpackedBytes > limits.unpackedBytes) throw ImportTooLargeException()
    }

    /** The bytes of a note, or null (and noted) if it is too large. */
    private fun readNote(
        path: String,
        input: InputStream,
    ): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            if (out.size() + read > limits.noteBytes) {
                unpacked((out.size() + read).toLong())
                tooLarge += path
                return null
            }
            out.write(buffer, 0, read)
        }
        noteBytes += out.size()
        if (noteBytes > limits.allNoteBytes) throw ImportTooLargeException()
        return out.toByteArray()
    }

    private fun drain(input: InputStream) {
        val buffer = ByteArray(BUFFER)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) return
            unpacked(read.toLong())
        }
    }

    private companion object {
        const val BUFFER = 64 * 1024
        val NO_BYTES = ByteArray(0)
    }
}

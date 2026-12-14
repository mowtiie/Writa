package com.mowtiie.writa.desktop

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.mowtiie.writa.core.assets.AssetReader
import com.mowtiie.writa.core.database.AppDatabase
import com.mowtiie.writa.core.database.TransactionRunner
import com.mowtiie.writa.feature.settings.backup.DocumentOpener
import com.mowtiie.writa.feature.settings.backup.PickedFile
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import java.time.Instant

/**
 * Where the app keeps its data: `%LOCALAPPDATA%\Mowtiie\Writa` (vendor, then app, as Chrome and Edge lay theirs
 * out). Not `%LOCALAPPDATA%\Writa`: the installer puts the program there. Local, not roaming, because the notes cache
 * is tied to this computer's keys. Falls back to `~/.writa` where that variable is missing. `./gradlew :desktop:run`
 * sets [DATA_DIR_PROPERTY] to a folder in the build, so development runs never touch the real notes.
 */
object DesktopDirs {
    const val DATA_DIR_PROPERTY = "writa.dataDir"

    val data: File by lazy {
        val override = System.getProperty(DATA_DIR_PROPERTY)?.takeIf { it.isNotBlank() }
        val base = System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() }
        when {
            override != null -> File(override)
            base != null -> File(File(base, "Mowtiie"), "Writa")
            else -> File(System.getProperty("user.home"), ".writa")
        }.also { it.mkdirs() }
    }
}

/** [TransactionRunner] over Room's driver API: the DAO calls in [run] share one write transaction. */
class DriverTransactionRunner(
    private val database: AppDatabase,
) : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> T): T =
        database.useWriterConnection { transactor -> transactor.immediateTransaction { block() } }
}

/** The text files bundled into the app's resources by the build (the licence and the setup SQL). */
class ResourceAssetReader(
    private val ioDispatcher: CoroutineDispatcher,
) : AssetReader {
    override suspend fun read(name: String): String =
        withContext(ioDispatcher) {
            val stream =
                ResourceAssetReader::class.java.getResourceAsStream("/$name") ?: throw FileNotFoundException(name)
            stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
}

/** Backup files on disk: the "uri" is a file path, from the native file dialog. */
class FileDocuments(
    private val ioDispatcher: CoroutineDispatcher,
) : DocumentOpener {
    override suspend fun write(
        uri: String,
        block: suspend (OutputStream) -> Unit,
    ) = withContext(ioDispatcher) { File(uri).outputStream().buffered().use { block(it) } }

    override suspend fun <T> read(
        uri: String,
        block: suspend (InputStream) -> T,
    ): T = withContext(ioDispatcher) { File(uri).inputStream().buffered().use { block(it) } }

    override suspend fun <T> files(
        uri: String,
        block: (Sequence<PickedFile>) -> T,
    ): T =
        withContext(ioDispatcher) {
            val picked = File(uri)
            if (!picked.exists()) throw FileNotFoundException(uri)
            val found =
                if (picked.isDirectory) {
                    picked
                        .walkTopDown()
                        // Hidden folders hold settings and deleted notes, which the import passes over anyway.
                        .onEnter { it == picked || (!it.name.startsWith('.') && !Files.isSymbolicLink(it.toPath())) }
                        .filter { it.isFile }
                        .map { pickedFile(it, it.relativeTo(picked).invariantSeparatorsPath) }
                } else {
                    sequenceOf(pickedFile(picked, picked.name))
                }
            block(found)
        }

    private fun pickedFile(
        file: File,
        path: String,
    ) = PickedFile(path, file.lastModified().takeIf { it > 0 }?.let(Instant::ofEpochMilli)) { file.inputStream() }
}

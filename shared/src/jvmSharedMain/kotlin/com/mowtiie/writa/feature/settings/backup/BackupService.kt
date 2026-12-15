package com.mowtiie.writa.feature.settings.backup

import com.mowtiie.writa.feature.notebooks.NotebookRepository
import com.mowtiie.writa.feature.notebooks.NotebookTree
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.NoteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.io.asSink
import kotlinx.io.asSource
import kotlinx.io.buffered
import java.io.InputStream
import java.io.OutputStream
import java.time.Clock
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.time.toKotlinInstant

/**
 * Export and import of the notes as a plain-text backup file. Both work on the notes on this device: import adds
 * new notes (it merges, never deletes), which are uploaded like any other when there is an account.
 */
class BackupService(
    private val notes: NoteRepository,
    private val codec: BackupCodec,
    private val clock: Clock,
    private val ioDispatcher: CoroutineDispatcher,
    /** Where notes' notebooks are read from and made; without it, backups carry no notebooks. */
    private val notebooks: NotebookRepository? = null,
) {
    /** How many notes an export would contain. */
    suspend fun exportableCount(): Int = exportable().size

    /** Writes every note that is not in the trash, archived ones included. */
    suspend fun export(out: OutputStream) {
        val all = notebooks?.observeNotebooks()?.first().orEmpty()
        val backup =
            exportable().map { note ->
                BackupRules.toBackupNote(note, NotebookTree.path(all, note.notebookId).map { it.name })
            }
        withContext(
            ioDispatcher,
        ) { codec.write(out.asSink().buffered(), backup, clock.instant().toKotlinInstant()) }
    }

    /** Writes the same notes as [export] as a zip of Markdown files, see [MarkdownExport]. */
    suspend fun exportMarkdown(out: OutputStream) {
        val notes = exportable()
        val all = notebooks?.observeNotebooks()?.first().orEmpty()
        withContext(ioDispatcher) { MarkdownExport.write(out, notes, all) }
    }

    /** The notes of a backup, for the user to confirm. Throws [InvalidBackupException] or [UnsupportedBackupVersionException]. */
    suspend fun read(input: InputStream): List<BackupNote> =
        withContext(ioDispatcher) { codec.read(input.asSource().buffered()) }

    /**
     * Adds [backup] to the notes on this device, in its order above the existing ones. They are uploaded like any
     * new note when there is an account, so importing works offline. Returns how many went in.
     */
    suspend fun import(backup: List<BackupNote>): Int {
        val fresh = backup.map(BackupRules::toNewNote)
        return notes.createAll(notebooks?.fileInto(fresh) ?: fresh)
    }

    private suspend fun exportable(): List<Note> =
        BackupRules.selectForExport(notes.observeActive().first() + notes.observeArchived().first())

    fun suggestedFileName(): String = "writa_backup_${FILE_STAMP.format(clock.instant())}.json"

    fun suggestedMarkdownFileName(): String = "writa_notes_${FILE_STAMP.format(clock.instant())}.zip"

    private companion object {
        val FILE_STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss").withZone(ZoneOffset.UTC)
    }
}

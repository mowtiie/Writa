package com.mowtiie.writa.feature.settings.backup

import com.mowtiie.writa.core.di.IoDispatcher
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
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.toKotlinInstant

/**
 * Export and import of the notes as a plain-text backup file. Both work on the notes on this device: import adds
 * new notes (it merges, never deletes), which are uploaded like any other when there is an account.
 */
@Singleton
class BackupService
    @Inject
    constructor(
        private val notes: NoteRepository,
        private val codec: BackupCodec,
        private val clock: Clock,
        @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    ) {
        /** How many notes an export would contain. */
        suspend fun exportableCount(): Int = exportable().size

        /** Writes every note that is not in the trash, archived ones included. */
        suspend fun export(out: OutputStream) {
            val backup = exportable().map(BackupRules::toBackupNote)
            withContext(
                ioDispatcher,
            ) { codec.write(out.asSink().buffered(), backup, clock.instant().toKotlinInstant()) }
        }

        /** The notes of a backup, for the user to confirm. Throws [InvalidBackupException] or [UnsupportedBackupVersionException]. */
        suspend fun read(input: InputStream): List<BackupNote> =
            withContext(ioDispatcher) { codec.read(input.asSource().buffered()) }

        /**
         * Adds [backup] to the notes on this device, in its order above the existing ones. They are uploaded like any
         * new note when there is an account, so importing works offline. Returns how many went in.
         */
        suspend fun import(backup: List<BackupNote>): Int = notes.createAll(backup.map(BackupRules::toNewNote))

        private suspend fun exportable(): List<Note> =
            BackupRules.selectForExport(notes.observeActive().first() + notes.observeArchived().first())

        fun suggestedFileName(): String = "writa_backup_${FILE_STAMP.format(clock.instant())}.json"

        private companion object {
            val FILE_STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss").withZone(ZoneOffset.UTC)
        }
    }

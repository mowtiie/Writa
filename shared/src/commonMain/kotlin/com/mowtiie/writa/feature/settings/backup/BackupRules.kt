package com.mowtiie.writa.feature.settings.backup

import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.feature.notes.cache.NewNote
import com.mowtiie.writa.feature.notes.noteDate
import kotlinx.io.IOException

/** The file is not a backup: it is malformed, or has no notes array. */
class InvalidBackupException(
    message: String,
    cause: Throwable? = null,
) : IOException(message, cause)

/** The backup was made by a newer version of the app than this one understands. */
class UnsupportedBackupVersionException(
    val version: Int,
) : IOException("Backup version $version is newer than this app understands")

/** A note as the file holds it. No ids are exported. */
data class BackupNote(
    val title: String,
    val content: String,
    val createdAt: String?,
    val tags: List<String>,
    val pinned: Boolean,
    val archived: Boolean,
    val updatedAt: String? = null,
    /** The notebooks the note was in, outermost first; none for a note in no notebook. */
    val notebook: List<String> = emptyList(),
)

/** One entry of the `notes` array as read from the file; anything of the wrong type has already been dropped. */
data class RawBackupNote(
    val title: String?,
    val content: String?,
    val createdAt: String?,
    val pinned: Boolean?,
    val archived: Boolean?,
    val tags: List<String>?,
    val updatedAt: String? = null,
    val notebook: List<String>? = null,
)

/** What was read from the file, in whatever order its keys came. A null [notes] means there was no array. */
data class RawBackup(
    val version: Int?,
    val notes: List<RawBackupNote>?,
)

/** The rules of the backup format, on already-read values. */
object BackupRules {
    const val VERSION = 1

    /**
     * The notes of a valid backup. Entries without a usable title are skipped.
     * @throws UnsupportedBackupVersionException if the file is from a newer format
     * @throws InvalidBackupException if there is no notes array
     */
    fun interpret(raw: RawBackup): List<BackupNote> {
        if (raw.version != null && raw.version > VERSION) throw UnsupportedBackupVersionException(raw.version)
        val notes = raw.notes ?: throw InvalidBackupException("Backup has no notes array")
        return notes.mapNotNull(::accept)
    }

    private fun accept(raw: RawBackupNote): BackupNote? {
        val title = raw.title?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return BackupNote(
            title = title,
            content = raw.content.orEmpty(),
            createdAt = raw.createdAt,
            tags = Tags.normalize(raw.tags),
            pinned = raw.pinned ?: false,
            archived = raw.archived ?: false,
            updatedAt = raw.updatedAt,
            notebook =
                raw.notebook
                    .orEmpty()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() },
        )
    }

    /** Trashed notes are not exported; archived ones are. */
    fun selectForExport(notes: List<Note>): List<Note> = notes.filterNot { it.isTrashed }

    /** A backup note to create on this device, keeping its dates. One without a usable date is dated now. */
    fun toNewNote(note: BackupNote): NewNote =
        NewNote(
            title = note.title,
            content = note.content.ifEmpty { null },
            tags = note.tags,
            pinned = note.pinned,
            archived = note.archived,
            createdAt = noteDate(note.createdAt),
            updatedAt = noteDate(note.updatedAt),
            notebookPath = note.notebook,
        )

    /** [notebook] is the names of the notebooks the note is in, outermost first. */
    fun toBackupNote(
        note: Note,
        notebook: List<String> = emptyList(),
    ): BackupNote =
        BackupNote(
            title = note.title,
            content = note.content.orEmpty(),
            createdAt = note.createdAt.takeIf { it.isNotEmpty() },
            tags = note.tags,
            pinned = note.pinned,
            archived = note.archived,
            updatedAt = note.updatedAt,
            notebook = notebook,
        )
}

package com.mowtiie.writa.feature.notes

import com.mowtiie.writa.core.database.NoteIds
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

enum class SyncState {
    Synced,

    /** Exists only on this device, or has changes the server does not have yet. */
    Pending,

    /** The server refused the upload; the note waits for the user. */
    Failed,

    /** Nobody is signed in: the note is kept on this device and nothing is waiting to upload. */
    Local,
}

data class Note(
    val id: Long,
    val title: String,
    val content: String?,
    val tags: List<String>,
    val pinned: Boolean,
    val archived: Boolean,
    val createdAt: String,
    val updatedAt: String?,
    val deletedAt: String?,
    val syncState: SyncState = SyncState.Synced,
    /** The notebook the note is filed in; null for none, or when that notebook is gone. */
    val notebookId: String? = null,
) {
    /** Notes created offline get a temporary id until the server assigns one. */
    val isLocalOnly: Boolean get() = id <= NoteIds.FIRST_LOCAL

    val isTrashed: Boolean get() = deletedAt != null

    /** Changed after creation: `updatedAt` is later than `createdAt` by at least one second. */
    val isEdited: Boolean
        get() {
            val created = parseTimestamp(createdAt) ?: return false
            val updated = parseTimestamp(updatedAt) ?: return false
            return updated - created >= EDITED_AFTER
        }

    private companion object {
        val EDITED_AFTER: Duration = 1.seconds

        /** Timestamps carry an offset (`+00:00` from the server, `Z` from this device). */
        fun parseTimestamp(value: String?): Instant? = value?.let(Instant::parseOrNull)
    }
}

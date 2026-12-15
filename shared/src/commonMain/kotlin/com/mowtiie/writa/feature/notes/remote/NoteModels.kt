package com.mowtiie.writa.feature.notes.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A row of the server's `notes` table. Every column the server may send as null is nullable here. */
@Serializable
data class RemoteNote(
    val id: Long,
    val title: String,
    val content: String? = null,
    val tags: List<String>? = null,
    val pinned: Boolean? = null,
    val archived: Boolean? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("deleted_at") val deletedAt: String? = null,
    @SerialName("client_id") val clientId: String? = null,
    @SerialName("notebook_id") val notebookId: String? = null,
)

/** A note to create. `user_id` is never sent: the server fills it from the token. */
data class NoteInsert(
    val title: String,
    val content: String?,
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val notebookId: String? = null,
    val clientId: String? = null,
    val deletedAt: String? = null,
    /** Left out, the server dates the note when it arrives. */
    val createdAt: String? = null,
    val updatedAt: String? = null,
)

/** The columns to change; null means leave as it is. */
data class NotePatch(
    val title: String? = null,
    val content: String? = null,
    val tags: List<String>? = null,
    val pinned: Boolean? = null,
    val archived: Boolean? = null,
    val notebook: NotebookChange? = null,
    val deletedAt: DeletedAtChange? = null,
)

/** Files a note in [id], or in no notebook when null. Wrapped so "leave as it is" (no change at all) stays apart. */
data class NotebookChange(
    val id: String?,
)

sealed interface DeletedAtChange {
    data class MoveToTrash(
        val timestamp: String,
    ) : DeletedAtChange

    data object Restore : DeletedAtChange
}

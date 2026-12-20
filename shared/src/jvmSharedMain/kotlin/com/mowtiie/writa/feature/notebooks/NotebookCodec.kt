package com.mowtiie.writa.feature.notebooks

import com.mowtiie.writa.core.database.NotebookEntity
import com.mowtiie.writa.core.database.TagEntity
import com.mowtiie.writa.core.security.NoteCrypto
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.security.GeneralSecurityException

/** Turns notebooks and tags into encrypted rows and back, as `NoteCodec` does for notes. */
class NotebookCodec(
    private val crypto: NoteCrypto,
    private val json: Json,
) {
    @Throws(GeneralSecurityException::class)
    fun encode(notebook: Notebook): NotebookEntity =
        NotebookEntity(
            id = notebook.id,
            parentId = notebook.parentId,
            createdAt = notebook.createdAt,
            updatedAt = notebook.updatedAt,
            deletedAt = notebook.deletedAt,
            payload =
                crypto.encrypt(
                    key(notebook.id),
                    json.encodeToString(NotebookPayload(notebook.name, notebook.description)),
                ),
            dirty = notebook.dirty,
        )

    /** The notebook, or null if its name cannot be read any more. */
    fun decode(entity: NotebookEntity): Notebook? {
        val plain = crypto.decrypt(key(entity.id), entity.payload) ?: return null
        val payload =
            try {
                json.decodeFromString<NotebookPayload>(plain)
            } catch (_: SerializationException) {
                return null
            }
        return Notebook(
            id = entity.id,
            name = payload.name,
            parentId = entity.parentId,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt,
            deletedAt = entity.deletedAt,
            dirty = entity.dirty,
            description = payload.description,
        )
    }

    @Throws(GeneralSecurityException::class)
    fun encode(tag: TagRecord): TagEntity =
        TagEntity(
            id = tag.id,
            createdAt = tag.createdAt,
            updatedAt = tag.updatedAt,
            deletedAt = tag.deletedAt,
            payload = crypto.encrypt(tagKey(tag.id), json.encodeToString(NamePayload(tag.name))),
            dirty = tag.dirty,
        )

    fun decode(entity: TagEntity): TagRecord? {
        val name = nameOf(tagKey(entity.id), entity.payload) ?: return null
        return TagRecord(
            id = entity.id,
            name = name,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt,
            deletedAt = entity.deletedAt,
            dirty = entity.dirty,
        )
    }

    private fun nameOf(
        key: String,
        stored: String,
    ): String? {
        val plain = crypto.decrypt(key, stored) ?: return null
        return try {
            json.decodeFromString<NamePayload>(plain).name
        } catch (_: SerializationException) {
            null
        }
    }

    private fun key(id: String) = "notebook:$id"

    private fun tagKey(id: String) = "tag:$id"

    @Serializable
    private class NamePayload(
        val name: String,
    )

    /** What is kept of a notebook behind its key: older rows have no description. */
    @Serializable
    private class NotebookPayload(
        val name: String,
        val description: String = "",
    )
}

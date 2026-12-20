package com.mowtiie.writa.feature.notebooks

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A row of the server's `notebooks` table. */
@Serializable
data class RemoteNotebook(
    val id: String,
    val name: String,
    @SerialName("parent_id") val parentId: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("deleted_at") val deletedAt: String? = null,
    val description: String? = null,
)

/** A row of the server's `tags` table. */
@Serializable
data class RemoteTag(
    val id: String,
    val name: String,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("deleted_at") val deletedAt: String? = null,
)

fun RemoteNotebook.toNotebook() =
    Notebook(id, name, parentId, createdAt.orEmpty(), updatedAt, deletedAt, description = description.orEmpty())

fun RemoteTag.toTagRecord() = TagRecord(id, name, createdAt.orEmpty(), updatedAt, deletedAt)

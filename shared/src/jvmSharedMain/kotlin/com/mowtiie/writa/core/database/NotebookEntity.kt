package com.mowtiie.writa.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A notebook, which holds notes and other notebooks. Ids are UUIDs made on the device, so one made offline under
 * another made offline needs no renumbering. The name is encrypted in [payload]; the rest stays readable.
 */
@Entity(tableName = "notebooks")
data class NotebookEntity(
    @PrimaryKey val id: String,
    /** The notebook this one is inside, or null at the top level. */
    @ColumnInfo(name = "parent_id") val parentId: String?,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String?,
    /** Set when deleted, so other devices learn of it; the row is then hidden everywhere. */
    @ColumnInfo(name = "deleted_at") val deletedAt: String?,
    val payload: String,
    /** The server has not seen the latest change. */
    @ColumnInfo(defaultValue = "0") val dirty: Boolean = false,
    /** Goes up on every local change, so the sync engine can tell whether it changed while uploading. */
    @ColumnInfo(defaultValue = "0") val version: Long = 0,
)

/** A tag that exists in its own right, so it can have no notes. Which notes carry it stays on the notes. */
@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String?,
    @ColumnInfo(name = "deleted_at") val deletedAt: String?,
    val payload: String,
    @ColumnInfo(defaultValue = "0") val dirty: Boolean = false,
    @ColumnInfo(defaultValue = "0") val version: Long = 0,
)

package com.mowtiie.writa.feature.notebooks

/** A notebook: holds notes and other notebooks. [parentId] is null at the top level. */
data class Notebook(
    val id: String,
    val name: String,
    val parentId: String?,
    val createdAt: String,
    val updatedAt: String?,
    val deletedAt: String? = null,
    /** The server has not seen the latest change. */
    val dirty: Boolean = false,
)

/** A tag that exists on its own, whether or not a note carries it. */
data class TagRecord(
    val id: String,
    val name: String,
    val createdAt: String,
    val updatedAt: String?,
    val deletedAt: String? = null,
    val dirty: Boolean = false,
)

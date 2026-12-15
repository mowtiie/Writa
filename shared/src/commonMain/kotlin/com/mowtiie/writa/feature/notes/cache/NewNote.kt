package com.mowtiie.writa.feature.notes.cache

/** A note to create on this device, for example from a backup. */
data class NewNote(
    val title: String,
    val content: String?,
    val tags: List<String>,
    val pinned: Boolean,
    val archived: Boolean,
    /** When the note was first written and last edited, if it was before now. ISO-8601, see `noteDate`. */
    val createdAt: String? = null,
    val updatedAt: String? = null,
    /** The notebook it is filed in, once there is one. */
    val notebookId: String? = null,
    /** The names of the notebooks it goes in, outermost first, to be made or found; resolved into [notebookId]. */
    val notebookPath: List<String> = emptyList(),
)

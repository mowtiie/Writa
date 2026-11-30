package com.mowtiie.writa.feature.notes.cache

/** A note to create on this device, for example from a backup. */
data class NewNote(
    val title: String,
    val content: String?,
    val tags: List<String>,
    val pinned: Boolean,
    val archived: Boolean,
)

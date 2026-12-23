package com.mowtiie.writa.navigation

import kotlinx.serialization.Serializable

@Serializable
data object LoginRoute

@Serializable
data object NotesRoute

@Serializable
data object SettingsRoute

@Serializable
data object ArchiveRoute

@Serializable
data object TrashRoute

@Serializable
data object TagsRoute

/** The notebooks as a tree, each with its note count; one picked shows its notes ([NotebookRoute]). */
@Serializable
data object NotebooksRoute

@Serializable
data class EditorRoute(
    val noteId: Long = NEW_NOTE,
    /** For a new note, a tag it starts with: the tag view it was made from. Ignored for an existing note. */
    val tag: String? = null,
    /** A heading to show, when a link to the note named one. */
    val heading: String? = null,
    /** For a new note, the notebook it is filed in: the notebook view it was made from. Ignored for an existing note. */
    val notebook: String? = null,
    /** For a new note, whether it starts as a checklist with one empty item. Ignored for an existing note. */
    val checklist: Boolean = false,
) {
    companion object {
        /** The editor's "no note yet": a new note. Real ids are never -1. */
        const val NEW_NOTE = -1L

        /** The name the id has in the saved state, so a ViewModel can read it without Android types. */
        val NOTE_ID_KEY: String = serializer().descriptor.getElementName(0)

        /** The name the starting tag has in the saved state. */
        val TAG_KEY: String = serializer().descriptor.getElementName(1)

        /** The name the heading has in the saved state. */
        val HEADING_KEY: String = serializer().descriptor.getElementName(2)

        /** The name the starting notebook has in the saved state. */
        val NOTEBOOK_KEY: String = serializer().descriptor.getElementName(3)

        /** The name of the checklist start in the saved state. */
        val CHECKLIST_KEY: String = serializer().descriptor.getElementName(4)
    }
}

/** The notes list showing only the notes with [tag]. */
@Serializable
data class TagRoute(
    val tag: String,
) {
    companion object {
        /** The name the tag has in the saved state, where the list's ViewModel reads it. */
        val TAG_KEY: String = serializer().descriptor.getElementName(0)
    }
}

/** The notes list showing one notebook: the notes directly in it. */
@Serializable
data class NotebookRoute(
    val notebook: String,
) {
    companion object {
        /** The name the notebook's id has in the saved state, where the list's ViewModel reads it. */
        val NOTEBOOK_KEY: String = serializer().descriptor.getElementName(0)
    }
}

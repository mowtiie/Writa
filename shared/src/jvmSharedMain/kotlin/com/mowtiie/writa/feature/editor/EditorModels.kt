package com.mowtiie.writa.feature.editor

import androidx.compose.ui.text.TextRange
import com.mowtiie.writa.feature.notebooks.Notebook
import com.mowtiie.writa.feature.notes.Tags

/** The text, tags and pin of a note as the user has them in the editor. */
data class NoteDraft(
    val title: String = "",
    val content: String = "",
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    /** The notebook the note is filed in; null for none. */
    val notebookId: String? = null,
) {
    /** The same note, ignoring spaces around the text and the case and order of the tags. */
    fun sameAs(other: NoteDraft): Boolean =
        title.trim() == other.title.trim() &&
            content.trim() == other.content.trim() &&
            pinned == other.pinned &&
            notebookId == other.notebookId &&
            Tags.sameTags(tags, other.tags)
}

object TagEntry {
    /** A comma ends a tag, so several can be pasted at once. Blanks and tags the note already has are dropped. */
    fun commit(
        tags: List<String>,
        typed: String,
    ): List<String> = typed.split(',').fold(tags, Tags::add)

    /**
     * The tags offered in the tag picker: the note's own first, then those of other notes (most used first), each
     * once, keeping the ones that contain what was typed anywhere.
     */
    fun choices(
        known: List<String>,
        tags: List<String>,
        typed: String,
    ): List<String> {
        val wanted = Tags.key(Tags.clean(typed))
        return (tags + known.filterNot { Tags.contains(tags, it) })
            .distinctBy(Tags::key)
            .filter { Tags.key(it).contains(wanted) }
    }

    /**
     * [choices] in a fixed [order] of tag keys. Tags the order does not know yet, such as one just created, come
     * first, in the order [choices] has them.
     */
    fun inOrder(
        choices: List<String>,
        order: List<String>,
    ): List<String> {
        val position = order.withIndex().associate { (index, key) -> key to index }
        val (known, new) = choices.partition { Tags.key(it) in position }
        return new + known.sortedBy { position.getValue(Tags.key(it)) }
    }

    /** The tag the typed text would create, or null when it is blank or a tag of that name already exists. */
    fun creatable(
        known: List<String>,
        tags: List<String>,
        typed: String,
    ): String? {
        val tag = Tags.clean(typed)
        return tag.takeUnless { it.isEmpty() || Tags.contains(tags, it) || Tags.contains(known, it) }
    }
}

enum class EditorLoad { Loading, Ready, Unavailable }

sealed interface EditorMessage {
    data object SaveFailed : EditorMessage

    data object TrashFailed : EditorMessage

    /** Renaming the note pointed the links to it in [count] other notes at the new title. */
    data class LinksUpdated(
        val count: Int,
    ) : EditorMessage
}

sealed interface EditorEvent {
    data object Close : EditorEvent

    /** A `[[Title]]` link led to this note (or made it): open it, at [heading] if the link named one. */
    data class OpenNote(
        val id: Long,
        val heading: String? = null,
    ) : EditorEvent
}

/** Whether the editor shows the fields, the formatted note, or (on the desktop) both side by side. */
enum class EditorMode { Write, Preview, Split }

data class EditorUiState(
    val load: EditorLoad = EditorLoad.Ready,
    val isNew: Boolean = true,
    val draft: NoteDraft = NoteDraft(),
    val original: NoteDraft = NoteDraft(),
    /** What is typed in the tag picker's search. */
    val tagInput: String = "",
    /**
     * Tags the open tag picker keeps listing although no saved note has them: the note's own unsaved tags when it
     * opened, then the ones made in it, in that order. They stay listed, ticked or not, until the picker closes, so
     * unticking one does not make it vanish.
     */
    val pickerTags: List<String> = emptyList(),
    val archived: Boolean = false,
    val knownTags: List<String> = emptyList(),
    /** Every notebook, for the picker that files the note. */
    val notebooks: List<Notebook> = emptyList(),
    val titleMissing: Boolean = false,
    val isSaving: Boolean = false,
    val message: EditorMessage? = null,
    /** Where the cursor or selection is in the content, so it comes back after the app is restored. */
    val contentSelection: TextRange = TextRange.Zero,
    val mode: EditorMode = EditorMode.Write,
    /** When the stored note was last edited (a server timestamp), for the desktop's status line; null for a new note. */
    val updatedAt: String? = null,
    /** A `[[Title]]` link was followed to a note that doesn't exist: the title, while asking whether to create it. */
    val missingLink: String? = null,
    /** The other notes' titles, most recently edited first, for suggestions while a `[[` link is typed. */
    val noteTitles: List<String> = emptyList(),
    /** A heading the preview should scroll to, until it has. */
    val jumpTo: String? = null,
    /** The notes that link to this one (`[[Its title]]`), most recently edited first. */
    val backlinks: List<Backlink> = emptyList(),
) {
    val hasUnsavedChanges: Boolean get() = !draft.sameAs(original)

    /** The tags the picker offers for what is typed in its search. */
    val tagChoices: List<String> get() = TagEntry.choices(pickerTags + knownTags, draft.tags, tagInput)

    /** The new tag the picker offers to create from what is typed in its search. */
    val creatableTag: String? get() = TagEntry.creatable(pickerTags + knownTags, draft.tags, tagInput)
}

/** A note that links to the one open. */
data class Backlink(
    val id: Long,
    val title: String,
)

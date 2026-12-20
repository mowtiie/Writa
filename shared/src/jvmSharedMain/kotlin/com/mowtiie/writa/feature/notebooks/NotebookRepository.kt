package com.mowtiie.writa.feature.notebooks

import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.cache.NewNote
import com.mowtiie.writa.feature.notes.sync.SyncEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

/** What making a notebook came to. */
sealed interface NewNotebook {
    data class Created(
        val id: String,
    ) : NewNotebook

    /** A notebook with that name (whatever its case) is already in that place. */
    data class Exists(
        val id: String,
    ) : NewNotebook

    /** The name is empty once cleaned. */
    data object Invalid : NewNotebook
}

/** What renaming or moving a notebook came to. */
sealed interface NotebookEdit {
    data object Done : NotebookEdit

    /** Another notebook with that name is already in that place; nothing changed. Merge to put them together. */
    data class Clash(
        val otherId: String,
        val otherName: String,
    ) : NotebookEdit

    /** The name is empty once cleaned, or the notebook cannot go there (inside itself), or it is gone. */
    data object Invalid : NotebookEdit
}

/** What happens to the notes of a notebook that is deleted. The notebooks inside it move up a level either way. */
enum class DeleteMode {
    /** The notes move up a level, into the notebook it was in (or none). */
    MoveUp,

    /** The notes directly in it go to the trash. */
    TrashNotes,
}

/**
 * The notebooks the app shows. Like the notes they are written locally first and uploaded in the background; the
 * observers read the local copy.
 */
class NotebookRepository(
    private val cache: NotebookCache,
    private val notes: NoteRepository,
    private val syncEngine: SyncEngine,
) {
    fun observeNotebooks(): Flow<List<Notebook>> = cache.observeNotebooks()

    /** The notes directly in each notebook (trash and archive left out), by notebook id. */
    fun observeNoteCounts(): Flow<Map<String, Int>> =
        combine(cache.observeNotebooks(), notes.observeActive()) { notebooks, active ->
            NotebookTree.noteCounts(notebooks, active.map { it.notebookId })
        }.distinctUntilChanged()

    /** One notebook, or null while it does not exist (or is deleted). */
    fun observe(id: String): Flow<Notebook?> = cache.observeNotebooks().map { all -> all.firstOrNull { it.id == id } }

    /** Makes a notebook named [name] inside [parentId] (the top level for null). Throws if it cannot be stored. */
    suspend fun create(
        name: String,
        parentId: String?,
        description: String = "",
    ): NewNotebook {
        val clean = NotebookTree.clean(name)
        if (clean.isEmpty()) return NewNotebook.Invalid
        val all = cache.observeNotebooks().first()
        NotebookTree
            .childrenOf(all, parentId)
            .firstOrNull { NotebookTree.key(it.name) == NotebookTree.key(clean) }
            ?.let { return NewNotebook.Exists(it.id) }
        val id = UUID.randomUUID().toString()
        cache.saveNotebook(
            Notebook(id, clean, parentId, "", null, description = NotebookTree.cleanDescription(description)),
        )
        syncEngine.trigger()
        return NewNotebook.Created(id)
    }

    /** Files the notes [ids] in a notebook, for a drop on it. */
    suspend fun moveNotes(
        ids: Collection<Long>,
        notebookId: String?,
    ): Int = notes.moveToNotebook(ids, notebookId)

    /**
     * Files new notes in the notebooks their [NewNote.notebookPath] names, making the ones that are missing (a name
     * already in that place, whatever its case, is that notebook). The notes come back with [NewNote.notebookId] set.
     */
    suspend fun fileInto(newNotes: List<NewNote>): List<NewNote> {
        if (newNotes.none { it.notebookPath.isNotEmpty() }) return newNotes
        val known = HashMap<List<String>, String>()

        suspend fun resolve(path: List<String>): String? {
            var parent: String? = null
            val walked = mutableListOf<String>()
            for (raw in path) {
                val name = NotebookTree.clean(raw)
                if (name.isEmpty()) continue
                walked += NotebookTree.key(name)
                parent =
                    known.getOrPut(walked.toList()) {
                        when (val made = create(name, parent)) {
                            is NewNotebook.Created -> made.id
                            is NewNotebook.Exists -> made.id
                            NewNotebook.Invalid -> return parent
                        }
                    }
            }
            return parent
        }
        return newNotes.map { note ->
            if (note.notebookPath.isEmpty()) {
                note
            } else {
                note.copy(
                    notebookId = resolve(note.notebookPath),
                    notebookPath = emptyList(),
                )
            }
        }
    }

    // ---------------------------- renaming, moving, deleting ----------------------------

    /**
     * Renames a notebook. A notebook with that name (whatever its case) in the same place is a [NotebookEdit.Clash]
     * unless [merge]: then the two become one, [id]'s notes and notebooks going into the other.
     */
    suspend fun rename(
        id: String,
        name: String,
        merge: Boolean = false,
        /** The new description, or null to leave it as it is. */
        description: String? = null,
    ): NotebookEdit {
        val clean = NotebookTree.clean(name)
        val all = cache.observeNotebooks().first()
        val notebook = all.firstOrNull { it.id == id }
        if (clean.isEmpty() || notebook == null) return NotebookEdit.Invalid
        val described = description?.let(NotebookTree::cleanDescription) ?: notebook.description
        if (clean == notebook.name) {
            if (described != notebook.description) {
                cache.saveNotebook(notebook.copy(description = described))
                syncEngine.trigger()
            }
            return NotebookEdit.Done
        }
        val clash = clashIn(all, notebook.parentId, clean, except = id)
        if (clash != null) {
            if (!merge) return NotebookEdit.Clash(clash.id, clash.name)
            mergeInto(id, clash.id)
        } else {
            cache.saveNotebook(notebook.copy(name = clean, description = described))
        }
        syncEngine.trigger()
        return NotebookEdit.Done
    }

    /** Moves a notebook inside [parentId] (the top level for null), with the same answer to a name clash as [rename]. */
    suspend fun move(
        id: String,
        parentId: String?,
        merge: Boolean = false,
    ): NotebookEdit {
        val all = cache.observeNotebooks().first()
        val notebook = all.firstOrNull { it.id == id } ?: return NotebookEdit.Invalid
        if (parentId != null && all.none { it.id == parentId }) return NotebookEdit.Invalid
        // Not into itself, nor into a notebook inside it.
        if (parentId != null && (parentId == id || parentId in NotebookTree.descendantIds(all, id))) {
            return NotebookEdit.Invalid
        }
        val here = notebook.parentId?.takeIf { parent -> all.any { it.id == parent } }
        if (parentId == here) return NotebookEdit.Done
        val clash = clashIn(all, parentId, notebook.name, except = id)
        if (clash != null) {
            if (!merge) return NotebookEdit.Clash(clash.id, clash.name)
            mergeInto(id, clash.id)
        } else {
            cache.saveNotebook(notebook.copy(parentId = parentId))
        }
        syncEngine.trigger()
        return NotebookEdit.Done
    }

    /**
     * Deletes a notebook. The notebooks inside it move up into the one it was in (merging with one of the same
     * name there); its notes follow [mode]. Other devices learn of it when it uploads.
     */
    suspend fun delete(
        id: String,
        mode: DeleteMode,
    ) {
        val all = cache.observeNotebooks().first()
        val notebook = all.firstOrNull { it.id == id } ?: return
        val parent = notebook.parentId?.takeIf { parentId -> all.any { it.id == parentId } }
        for (child in NotebookTree.childrenOf(all, id)) {
            val same = clashIn(all, parent, child.name, except = child.id)
            if (same != null) mergeInto(child.id, same.id) else cache.saveNotebook(child.copy(parentId = parent))
        }
        val inside = notesIn(id)
        if (mode == DeleteMode.TrashNotes) notes.moveToTrash(inside.filterNot { it.isTrashed }.map { it.id })
        notes.moveToNotebook(inside.map { it.id }, parent)
        cache.deleteNotebook(id)
        syncEngine.trigger()
    }

    /** Puts [sourceId] into [targetId]: its notes and notebooks go there (those of the same name merge), then it goes. */
    private suspend fun mergeInto(
        sourceId: String,
        targetId: String,
    ) {
        val all = cache.observeNotebooks().first()
        for (child in NotebookTree.childrenOf(all, sourceId)) {
            val same = clashIn(all, targetId, child.name, except = child.id)
            if (same != null) mergeInto(child.id, same.id) else cache.saveNotebook(child.copy(parentId = targetId))
        }
        notes.moveToNotebook(notesIn(sourceId).map { it.id }, targetId)
        cache.deleteNotebook(sourceId)
    }

    private fun clashIn(
        all: List<Notebook>,
        parentId: String?,
        name: String,
        except: String,
    ): Notebook? =
        NotebookTree
            .childrenOf(all, parentId)
            .firstOrNull { it.id != except && NotebookTree.key(it.name) == NotebookTree.key(NotebookTree.clean(name)) }

    /** Every note filed directly in the notebook, in Notes, the Archive and the Trash. */
    private suspend fun notesIn(id: String): List<Note> =
        (notes.observeActive().first() + notes.observeArchived().first() + notes.observeTrashed().first())
            .filter { it.notebookId == id }
}

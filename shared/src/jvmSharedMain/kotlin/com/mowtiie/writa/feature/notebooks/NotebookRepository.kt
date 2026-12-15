package com.mowtiie.writa.feature.notebooks

import com.mowtiie.writa.feature.notes.NoteRepository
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
    ): NewNotebook {
        val clean = NotebookTree.clean(name)
        if (clean.isEmpty()) return NewNotebook.Invalid
        val all = cache.observeNotebooks().first()
        NotebookTree
            .childrenOf(all, parentId)
            .firstOrNull { NotebookTree.key(it.name) == NotebookTree.key(clean) }
            ?.let { return NewNotebook.Exists(it.id) }
        val id = UUID.randomUUID().toString()
        cache.saveNotebook(Notebook(id, clean, parentId, "", null))
        syncEngine.trigger()
        return NewNotebook.Created(id)
    }
}

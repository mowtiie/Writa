package com.mowtiie.writa.feature.notebooks

import com.mowtiie.writa.core.database.CacheMeta
import com.mowtiie.writa.core.database.CacheOwner
import com.mowtiie.writa.core.database.NoteDao
import com.mowtiie.writa.core.database.NotebookDao
import com.mowtiie.writa.core.database.TagDao
import com.mowtiie.writa.core.database.TransactionRunner
import com.mowtiie.writa.feature.notes.cache.CacheOwnerSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock

/** A notebook or tag with a change to upload, and the version it had, to tell whether it changed meanwhile. */
data class PendingNotebook(
    val notebook: Notebook,
    val version: Long,
)

data class PendingTag(
    val tag: TagRecord,
    val version: Long,
)

/**
 * The notebooks and tags kept on the device, with the changes the server has not seen. Like the notes they live
 * in Room and are written locally first. Their ids are made here, so they are valid on any account: signing in to
 * another account simply uploads them all (see [verify]).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class NotebookCache(
    private val notebooks: NotebookDao,
    private val tags: TagDao,
    private val meta: NoteDao,
    private val transactions: TransactionRunner,
    private val codec: NotebookCodec,
    private val ownerSource: CacheOwnerSource,
    private val clock: Clock,
) {
    private val mutex = Mutex()
    private var verifiedOwner: String? = null

    // ---------------------------- reading ----------------------------

    fun observeNotebooks(): Flow<List<Notebook>> =
        ownerSource.owner.flatMapLatest {
            guarded { notebooks.observeAll().map { rows -> rows.mapNotNull(codec::decode) }.distinctUntilChanged() }
        }

    fun observeTags(): Flow<List<TagRecord>> =
        ownerSource.owner.flatMapLatest {
            guarded { tags.observeAll().map { rows -> rows.mapNotNull(codec::decode) }.distinctUntilChanged() }
        }

    // ---------------------------- editing (offline first) ----------------------------

    /** Stores [notebook] as the local version, to be uploaded. Its `updatedAt` is left to the server. */
    suspend fun saveNotebook(notebook: Notebook) =
        locked {
            val old = notebooks.get(notebook.id)
            val created = old?.createdAt ?: notebook.createdAt.ifEmpty { clock.instant().toString() }
            notebooks.insert(
                codec.encode(notebook.copy(createdAt = created, dirty = true)).copy(version = (old?.version ?: 0) + 1),
            )
        }

    /** Deletes a notebook: it is hidden now and the server is told on the next upload. */
    suspend fun deleteNotebook(id: String) =
        locked {
            val old = notebooks.get(id) ?: return@locked
            val notebook = codec.decode(old) ?: return@locked
            val deleted = notebook.copy(deletedAt = clock.instant().toString(), dirty = true)
            notebooks.insert(codec.encode(deleted).copy(version = old.version + 1))
        }

    suspend fun saveTag(tag: TagRecord) =
        locked {
            val old = tags.get(tag.id)
            val created = old?.createdAt ?: tag.createdAt.ifEmpty { clock.instant().toString() }
            tags.insert(
                codec.encode(tag.copy(createdAt = created, dirty = true)).copy(version = (old?.version ?: 0) + 1),
            )
        }

    suspend fun deleteTag(id: String) =
        locked {
            val old = tags.get(id) ?: return@locked
            val tag = codec.decode(old) ?: return@locked
            val deleted = tag.copy(deletedAt = clock.instant().toString(), dirty = true)
            tags.insert(codec.encode(deleted).copy(version = old.version + 1))
        }

    // ---------------------------- uploading ----------------------------

    /** Notebooks to upload, parents before the notebooks inside them. */
    suspend fun pendingNotebooks(): List<PendingNotebook> =
        locked {
            if (verifiedOwner == CacheOwner.LOCAL) return@locked emptyList()
            val pending =
                notebooks.pending().mapNotNull { row ->
                    codec.decode(row)?.let { PendingNotebook(it, row.version) }
                }
            parentsFirst(pending)
        }

    suspend fun pendingTags(): List<PendingTag> =
        locked {
            if (verifiedOwner == CacheOwner.LOCAL) return@locked emptyList()
            tags.pending().mapNotNull { row -> codec.decode(row)?.let { PendingTag(it, row.version) } }
        }

    /** The server has [server]'s copy. If the notebook changed again meanwhile, that change stays to upload. */
    suspend fun notebookSynced(
        id: String,
        version: Long,
        server: Notebook,
    ) = locked {
        val old = notebooks.get(id) ?: return@locked
        if (old.version != version) return@locked
        if (server.deletedAt !=
            null
        ) {
            notebooks.delete(id)
        } else {
            notebooks.insert(codec.encode(server).copy(version = old.version))
        }
    }

    suspend fun tagSynced(
        id: String,
        version: Long,
        server: TagRecord,
    ) = locked {
        val old = tags.get(id) ?: return@locked
        if (old.version != version) return@locked
        if (server.deletedAt != null) tags.delete(id) else tags.insert(codec.encode(server).copy(version = old.version))
    }

    /** The server refuses this tag because another one has its name; the other one is the one that stays. */
    suspend fun tagDropped(id: String) = locked { tags.delete(id) }

    // ---------------------------- what the server sent ----------------------------

    /**
     * Brings the cache up to date with the server's lists. Records with changes waiting to upload keep their local
     * version; records only on this device stay until uploaded; every other record the server no longer has is
     * dropped. Server rows already deleted are kept hidden only while a local change is waiting.
     */
    suspend fun merge(
        serverNotebooks: List<Notebook>,
        serverTags: List<TagRecord>,
    ) = locked {
        val oldNotebooks = notebooks.everything().associateBy { it.id }
        val oldTags = tags.everything().associateBy { it.id }
        val freshNotebooks =
            serverNotebooks.filter { it.deletedAt == null && oldNotebooks[it.id]?.dirty != true }.map(codec::encode)
        val freshTags = serverTags.filter { it.deletedAt == null && oldTags[it.id]?.dirty != true }.map(codec::encode)
        val serverNotebookIds = serverNotebooks.mapTo(HashSet()) { it.id }
        val serverTagIds = serverTags.mapTo(HashSet()) { it.id }
        // A record deleted on the server leaves with it, unless it was changed here meanwhile.
        val goneNotebooks =
            oldNotebooks.values.filter { !it.dirty && (it.id !in serverNotebookIds || serverNotebooks.deleted(it.id)) }
        val goneTags = oldTags.values.filter { !it.dirty && (it.id !in serverTagIds || serverTags.deleted(it.id)) }
        transactions.run {
            goneNotebooks.forEach { notebooks.delete(it.id) }
            goneTags.forEach { tags.delete(it.id) }
            notebooks.insertAll(
                freshNotebooks.map { fresh ->
                    fresh.copy(version = oldNotebooks[fresh.id]?.version ?: 0)
                },
            )
            tags.insertAll(freshTags.map { fresh -> fresh.copy(version = oldTags[fresh.id]?.version ?: 0) })
        }
    }

    // ---------------------------- internals ----------------------------

    @JvmName("notebooksDeleted")
    private fun List<Notebook>.deleted(id: String) = any { it.id == id && it.deletedAt != null }

    @JvmName("tagsDeleted")
    private fun List<TagRecord>.deleted(id: String) = any { it.id == id && it.deletedAt != null }

    private fun parentsFirst(pending: List<PendingNotebook>): List<PendingNotebook> {
        val byId = pending.associateBy { it.notebook.id }

        fun depth(item: PendingNotebook): Int {
            var count = 0
            var parent = item.notebook.parentId
            // Only parents that are waiting to upload too matter: the others are on the server already.
            while (parent != null && parent in byId && count < MAX_DEPTH) {
                count++
                parent = byId.getValue(parent).notebook.parentId
            }
            return count
        }
        // A deleted notebook goes after the ones inside it, so a parent is never gone before its children are told.
        return pending.sortedWith(compareBy({ it.notebook.deletedAt != null }, { depth(it) }))
    }

    private suspend fun <T> guarded(source: () -> Flow<T>): Flow<T> {
        mutex.withLock { verify(ownerSource.owner.first()) }
        return source()
    }

    private suspend fun <T> locked(block: suspend () -> T): T =
        mutex.withLock {
            verify(ownerSource.owner.first())
            block()
        }

    /**
     * Signing out keeps everything. Signing in to an account these records were not last synced with marks all of
     * them for upload: their ids are UUIDs made here, so the new account takes them as they are.
     */
    private suspend fun verify(owner: String) {
        if (owner == verifiedOwner) return
        val stored = meta.meta(OWNER_KEY)
        if (owner != CacheOwner.LOCAL && stored != owner) {
            transactions.run {
                notebooks.everything().filter { !it.dirty }.forEach { notebooks.insert(it.copy(dirty = true)) }
                tags.everything().filter { !it.dirty }.forEach { tags.insert(it.copy(dirty = true)) }
                meta.putMeta(CacheMeta(OWNER_KEY, owner))
            }
        }
        verifiedOwner = owner
    }

    private companion object {
        const val OWNER_KEY = "records_owner"
        const val MAX_DEPTH = 64
    }
}

package com.mowtiie.writa.feature.notebooks

import com.mowtiie.writa.core.network.ApiException
import java.io.IOException

/**
 * Uploads and downloads notebooks and tags, which the notes depend on (a note's notebook must exist first), so the
 * sync engine pushes these before the notes and a refresh merges them before the notes. Last write wins: there is
 * no text to conflict on, only a name and a parent.
 */
class RecordSync(
    private val cache: NotebookCache,
    private val remote: NotebookRemoteDataSource,
) {
    /**
     * Uploads what is waiting. False if it stopped early on a network or server problem (the rest stays queued);
     * a record the server refuses for good is skipped, so it cannot block the others.
     */
    suspend fun push(): Boolean {
        for (pending in cache.pendingNotebooks()) {
            try {
                cache.notebookSynced(pending.notebook.id, pending.version, remote.upsert(pending.notebook).toNotebook())
            } catch (e: IOException) {
                if (isTransient(e)) return false
            }
        }
        for (pending in cache.pendingTags()) {
            try {
                cache.tagSynced(pending.tag.id, pending.version, remote.upsert(pending.tag).toTagRecord())
            } catch (e: IOException) {
                if (isTransient(e)) return false
                // Another tag has the name already (made on another device): that one stays. Notes carry names.
                if (e is ApiException && e.code == HTTP_CONFLICT) cache.tagDropped(pending.tag.id)
            }
        }
        return true
    }

    /** Downloads both lists and merges them into the cache. Throws on any network or server problem. */
    suspend fun refresh() {
        val notebooks = remote.fetchNotebooks().map { it.toNotebook() }
        val tags = remote.fetchTags().map { it.toTagRecord() }
        cache.merge(notebooks, tags)
    }

    private fun isTransient(error: IOException) =
        error !is ApiException || error.code in TRANSIENT_STATUSES || error.code >= HTTP_SERVER_ERROR

    private companion object {
        const val HTTP_CONFLICT = 409
        const val HTTP_SERVER_ERROR = 500
        val TRANSIENT_STATUSES = setOf(401, 408, 429)
    }
}

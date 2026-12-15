package com.mowtiie.writa.feature.notes

import com.mowtiie.writa.core.database.CacheOwner
import com.mowtiie.writa.core.database.DirtyMask
import com.mowtiie.writa.core.ui.markdown.NoteLinks
import com.mowtiie.writa.feature.notebooks.NotebookCache
import com.mowtiie.writa.feature.notebooks.RecordSync
import com.mowtiie.writa.feature.notebooks.TagRecord
import com.mowtiie.writa.feature.notes.cache.CacheOwnerSource
import com.mowtiie.writa.feature.notes.cache.NewNote
import com.mowtiie.writa.feature.notes.cache.NoteCache
import com.mowtiie.writa.feature.notes.remote.NoteRemoteDataSource
import com.mowtiie.writa.feature.notes.remote.toNote
import com.mowtiie.writa.feature.notes.sync.SyncEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import java.time.Clock
import java.util.UUID

/**
 * The notes the app shows. Room is the single source of truth: the observers read the cache, [refresh] and the
 * sync engine write into it, and no server response goes straight to the UI. Every edit is written locally first
 * (it throws if that fails, so a screen can stay open) and uploaded in the background.
 */
class NoteRepository(
    private val cache: NoteCache,
    private val remote: NoteRemoteDataSource,
    private val syncEngine: SyncEngine,
    private val clock: Clock,
    private val ownerSource: CacheOwnerSource,
    private val records: RecordSync? = null,
    /** Where tags that exist with no note are kept. Without it a tag lives only on notes. */
    private val tagRecords: NotebookCache? = null,
) {
    /** Whether someone is signed in to a server, so notes are backed up and synced. False for a notebook kept only here. */
    val isSyncing: Flow<Boolean> = ownerSource.owner.map { it != CacheOwner.LOCAL }.distinctUntilChanged()

    private val refreshLock = Mutex()
    private val _refreshState = MutableStateFlow<RefreshState>(RefreshState.Idle)

    val refreshState: StateFlow<RefreshState> = _refreshState.asStateFlow()

    private val _addedToAccount = MutableStateFlow<Int?>(null)

    /**
     * How many notes from this device a sign-in added to the account, known once a refresh has uploaded them and
     * kept until [onAddedToAccountShown].
     */
    val addedToAccount: StateFlow<Int?> = _addedToAccount.asStateFlow()

    fun onAddedToAccountShown() {
        _addedToAccount.value = null
    }

    // ---------------------------- reading ----------------------------

    fun observeActive(): Flow<List<Note>> = cache.observeActive()

    fun observeArchived(): Flow<List<Note>> = cache.observeArchived()

    fun observeTrashed(): Flow<List<Note>> = cache.observeTrashed()

    /** Notes with unsent changes, including the ones that failed for good. */
    fun observePendingCount(): Flow<Int> = cache.observePendingCount()

    /** Current id to the id a note first had, for list keys that must not change when an upload renames a note. */
    fun observeStableKeys(): Flow<Map<Long, Long>> = cache.observeStableKeys()

    /**
     * Every tag that exists, for suggestions and pickers: first those on notes that exist (trash excluded), most
     * used first, then the tags that have no note, by name.
     */
    fun observeKnownTags(): Flow<List<String>> =
        combine(
            cache.observeActive(),
            cache.observeArchived(),
            observeStandaloneTags(),
        ) { active, archived, standalone ->
            val used = Tags.usage((active + archived).map { it.tags }).keys.toList()
            val unused = standalone.filter { name -> !Tags.contains(used, name) }
            used + unused.sortedWith(String.CASE_INSENSITIVE_ORDER)
        }.distinctUntilChanged()

    /** The names of the tags kept as records of their own, with or without notes. */
    fun observeStandaloneTags(): Flow<List<String>> =
        (tagRecords?.observeTags() ?: flowOf(emptyList()))
            .map { records ->
                records.map { it.name }
            }.distinctUntilChanged()

    suspend fun get(id: Long): Note? = cache.get(id)

    /**
     * The note a `[[Title]]` link means: one titled [title] (ignoring case and the spaces around it), in Notes or the
     * Archive, not the Trash. When several are, the most recently edited.
     */
    suspend fun findByTitle(title: String): Note? {
        val wanted = title.trim()
        if (wanted.isEmpty()) return null
        return (cache.observeActive().first() + cache.observeArchived().first())
            .filter { it.title.trim().equals(wanted, ignoreCase = true) }
            .maxByOrNull { it.updatedAt.orEmpty() }
    }

    /** The id a note has now, for screens that still hold the temporary one it had before it was uploaded. */
    suspend fun resolveId(id: Long): Long = cache.resolveId(id)

    // ---------------------------- refreshing ----------------------------

    /**
     * Downloads every note and merges it into the cache. Unsent changes are uploaded first, and uploads wait
     * while the merge runs, so a note that was just uploaded is never overwritten by an older server copy.
     * The outcome is [refreshState]; a refresh that is already running is not started twice. Without an account
     * there is nothing to download, so it does nothing.
     */
    suspend fun refresh() {
        if (!isSyncing.first()) return
        if (!refreshLock.tryLock()) return
        try {
            _refreshState.value = RefreshState.Loading
            syncEngine.sync()
            syncEngine.withPassesPaused {
                // Notebooks and tags first, so every note's notebook is there when the note arrives.
                records?.refresh()
                cache.mergeServerNotes(remote.fetchAll().map { it.toNote() })
            }
            cache.takeAddedToAccount()?.let { _addedToAccount.value = it }
            _refreshState.value = RefreshState.Idle
        } catch (e: CancellationException) {
            _refreshState.value = RefreshState.Idle
            throw e
        } catch (e: Exception) {
            _refreshState.value = RefreshState.Failed(RefreshFailure.of(e))
        } finally {
            refreshLock.unlock()
        }
    }

    // ---------------------------- editing ----------------------------

    suspend fun create(
        title: String,
        content: String?,
        tags: List<String>,
        pinned: Boolean,
        notebookId: String? = null,
    ): Note {
        val note = cache.createLocal(title, content, tags, pinned, notebookId)
        syncEngine.trigger()
        return note
    }

    /** Adds [notes] to this device, for example from a backup, and uploads them when there is an account. */
    suspend fun createAll(notes: List<NewNote>): Int {
        val created = cache.createLocalAll(notes)
        if (created > 0) syncEngine.trigger()
        return created
    }

    /**
     * Stores [edited], the whole wanted state of an existing note, and uploads what changed. Null if there is no
     * such note. Nothing is written when nothing changed.
     */
    suspend fun save(edited: Note): Note? {
        val stored = cache.get(edited.id) ?: return null
        val candidate = edited.copy(tags = Tags.normalize(edited.tags))
        val changed = changedParts(stored, candidate)
        if (changed == 0) return stored
        return cache.saveLocal(candidate, changed)?.also { syncEngine.trigger() }
    }

    suspend fun setPinned(
        id: Long,
        pinned: Boolean,
    ): Note? = change(id) { it.copy(pinned = pinned) }

    suspend fun setArchived(
        id: Long,
        archived: Boolean,
    ): Note? = change(id) { it.copy(archived = archived) }

    suspend fun moveToTrash(id: Long): Note? =
        change(id) { it.copy(deletedAt = it.deletedAt ?: clock.instant().toString()) }

    suspend fun restore(id: Long): Note? = change(id) { it.copy(deletedAt = null) }

    // Several notes at once, written in one transaction with one upload. Each returns how many notes changed.

    suspend fun setPinned(
        ids: Collection<Long>,
        pinned: Boolean,
    ): Int = changeAll(ids) { it.copy(pinned = pinned) }

    suspend fun setArchived(
        ids: Collection<Long>,
        archived: Boolean,
    ): Int = changeAll(ids) { it.copy(archived = archived) }

    suspend fun moveToTrash(ids: Collection<Long>): Int {
        val now = clock.instant().toString()
        return changeAll(ids) { it.copy(deletedAt = it.deletedAt ?: now) }
    }

    suspend fun restore(ids: Collection<Long>): Int = changeAll(ids) { it.copy(deletedAt = null) }

    /** Puts [tag] on the notes [ids] that lack it, or takes it off every one of them ([add] false). */
    suspend fun setTag(
        ids: Collection<Long>,
        tag: String,
        add: Boolean,
    ): Int =
        changeAll(ids) { note ->
            val tags = if (add) Tags.add(note.tags, tag) else note.tags.filterNot { Tags.key(it) == Tags.key(tag) }
            note.copy(tags = tags)
        }

    /** Files the notes [ids] in the notebook [notebookId], or in none when null. Returns how many notes moved. */
    suspend fun moveToNotebook(
        ids: Collection<Long>,
        notebookId: String?,
    ): Int = changeAll(ids) { it.copy(notebookId = notebookId) }

    /** Deletes [ids] for good, as [deletePermanently] does each. Returns how many were deleted. */
    suspend fun deletePermanently(ids: Collection<Long>): Int {
        val deleted = ids.distinct().count { cache.deleteLocal(it) }
        if (deleted > 0) syncEngine.trigger()
        return deleted
    }

    /**
     * Renames [from] to [to] on every note that has it, archived and trashed ones included. If another tag already
     * has that name the two merge, and a note with both keeps one. Each changed note uploads like an edit, and
     * keeps its edited date. Returns how many notes changed; nothing happens if [to] cleans down to nothing.
     */
    suspend fun renameTag(
        from: String,
        to: String,
    ): Int {
        val target = Tags.clean(to)
        if (target.isEmpty()) return 0
        val key = Tags.key(from)
        renameTagRecord(key, target)
        return retag { tags ->
            if (tags.none { Tags.key(it) == key }) {
                tags
            } else {
                Tags.normalize(
                    tags.map {
                        if (Tags.key(it) ==
                            key
                        ) {
                            target
                        } else {
                            it
                        }
                    },
                )
            }
        }
    }

    /**
     * After note [renamed] was renamed from [from] to [to]: points the `[[From]]` links in every other note (archived
     * and trashed ones too, for when they come back) at the new title, each a text change that uploads as an edit.
     * Nothing changes while another note still has the old title: the links may mean that one. Returns how many
     * notes changed.
     */
    suspend fun renameLinks(
        renamed: Long,
        from: String,
        to: String,
    ): Int {
        if (from.isBlank() || to.isBlank() || from.trim().equals(to.trim(), ignoreCase = true)) return 0
        val notes = cache.observeActive().first() + cache.observeArchived().first() + cache.observeTrashed().first()
        val others = notes.filter { it.id != renamed }
        if (others.any { it.title.trim().equals(from.trim(), ignoreCase = true) }) return 0
        val linking = others.filter { NoteLinks.renameIn(it.content.orEmpty(), from, to) != null }
        return changeAll(linking.map { it.id }) { note ->
            note.copy(content = note.content?.let { NoteLinks.renameIn(it, from, to) ?: it })
        }
    }

    /** Removes [tag] from every note that has it; the notes themselves stay. Returns how many notes changed. */
    suspend fun deleteTag(tag: String): Int {
        val key = Tags.key(tag)
        tagRecords?.let { cache ->
            cache
                .observeTags()
                .first()
                .filter { Tags.key(it.name) == key }
                .forEach { cache.deleteTag(it.id) }
            syncEngine.trigger()
        }
        return retag { tags -> tags.filterNot { Tags.key(it) == key } }
    }

    /**
     * Makes a tag that no note has yet, so it can be picked later and shows on every device. Nothing happens if a
     * tag with that name (whatever its case) exists. False if [name] cleans down to nothing.
     */
    suspend fun createTag(name: String): Boolean {
        val clean = Tags.clean(name)
        val cache = tagRecords
        if (clean.isEmpty() || cache == null) return false
        if (Tags.contains(observeKnownTags().first(), clean)) return true
        cache.saveTag(TagRecord(UUID.randomUUID().toString(), clean, "", null))
        syncEngine.trigger()
        return true
    }

    /** Follows a rename in the tag's own record: it takes the new name, or goes if another record has that name. */
    private suspend fun renameTagRecord(
        fromKey: String,
        to: String,
    ) {
        val cache = tagRecords ?: return
        val records = cache.observeTags().first()
        val record = records.firstOrNull { Tags.key(it.name) == fromKey } ?: return
        if (records.any { it.id != record.id && Tags.key(it.name) == Tags.key(to) }) {
            cache.deleteTag(record.id)
        } else {
            cache.saveTag(record.copy(name = to))
        }
        syncEngine.trigger()
    }

    private suspend fun retag(transform: (List<String>) -> List<String>): Int =
        cache.retagAll(transform).also { if (it > 0) syncEngine.trigger() }

    /** Deletes a note for good: at once if the server never saw it, otherwise when the delete is uploaded. */
    suspend fun deletePermanently(id: Long): Boolean {
        val deleted = cache.deleteLocal(id)
        if (deleted) syncEngine.trigger()
        return deleted
    }

    /** Deletes every note in the trash for good. False if one of them could not be deleted. */
    suspend fun emptyTrash(): Boolean =
        cache
            .observeTrashed()
            .first()
            .map { deletePermanently(it.id) }
            .all { it }

    /** Lets a note whose upload the server refused be tried again. */
    suspend fun retryFailed(id: Long) {
        cache.retryFailed(id)
        syncEngine.trigger()
    }

    /** Forgets the unsent changes of a failed note; the server's copy comes back with the next refresh. */
    suspend fun discardFailed(id: Long) = cache.syncDropped(id)

    /** Deletes the local copy, including unsent changes. For sign out and Change server. */

    private suspend fun change(
        id: Long,
        transform: (Note) -> Note,
    ): Note? = cache.get(id)?.let { save(transform(it)) }

    private suspend fun changeAll(
        ids: Collection<Long>,
        transform: (Note) -> Note,
    ): Int {
        val edits =
            ids.distinct().mapNotNull { id ->
                val stored = cache.get(id) ?: return@mapNotNull null
                val candidate = transform(stored).let { it.copy(tags = Tags.normalize(it.tags)) }
                val changed = changedParts(stored, candidate)
                if (changed == 0) null else candidate to changed
            }
        if (edits.isEmpty()) return 0
        return cache.saveLocalAll(edits).also { if (it > 0) syncEngine.trigger() }
    }

    private fun changedParts(
        stored: Note,
        edited: Note,
    ): Int {
        var mask = 0
        if (stored.title != edited.title || stored.content != edited.content) mask = mask or DirtyMask.TEXT
        if (stored.tags != edited.tags) mask = mask or DirtyMask.TAGS
        if (stored.pinned != edited.pinned) mask = mask or DirtyMask.PINNED
        if (stored.archived != edited.archived) mask = mask or DirtyMask.ARCHIVED
        if (stored.notebookId != edited.notebookId) mask = mask or DirtyMask.NOTEBOOK
        if (stored.isTrashed != edited.isTrashed) mask = mask or DirtyMask.TRASH
        return mask
    }
}

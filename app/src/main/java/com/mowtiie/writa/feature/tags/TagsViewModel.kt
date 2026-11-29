package com.mowtiie.writa.feature.tags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.Tags
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import java.io.IOException
import java.security.GeneralSecurityException
import javax.inject.Inject

/** A tag on the Tags screen, with how many notes have it in the list, in the archive and in the trash. */
data class TagSummary(
    val name: String,
    val inNotes: Int,
    val archived: Int,
    val trashed: Int,
) {
    val total: Int get() = inNotes + archived + trashed

    companion object {
        /**
         * Every tag on any of the notes, most used first and then by name. A tag spelled differently on different
         * notes is one tag, named as in the list first, then the archive, then the trash.
         */
        fun of(
            active: List<Note>,
            archived: List<Note>,
            trashed: List<Note>,
        ): List<TagSummary> {
            val counts = listOf(active, archived, trashed).map { notes -> Tags.usage(notes.map { it.tags }) }
            val names = LinkedHashMap<String, String>()
            for (usage in counts) for (name in usage.keys) names.putIfAbsent(Tags.key(name), name)

            fun countIn(
                usage: Map<String, Int>,
                key: String,
            ) = usage.entries.firstOrNull { Tags.key(it.key) == key }?.value ?: 0
            return names
                .map { (key, name) ->
                    TagSummary(name, countIn(counts[0], key), countIn(counts[1], key), countIn(counts[2], key))
                }.sortedWith(
                    compareByDescending<TagSummary> { it.total }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name },
                )
        }
    }
}

data class TagsUiState(
    val tags: List<TagSummary> = emptyList(),
    /** False until the notes have been read once, so an empty list is not mistaken for no tags. */
    val isLoaded: Boolean = false,
)

/**
 * The Tags screen: every tag on any note, archived and trashed ones included, since this is where tags get cleaned
 * up. Renaming and deleting change every note that has the tag; they answer false if nothing could be written.
 */
@HiltViewModel
class TagsViewModel
    @Inject
    constructor(
        private val repository: NoteRepository,
    ) : ViewModel() {
        val state: StateFlow<TagsUiState> =
            combine(repository.observeActive(), repository.observeArchived(), repository.observeTrashed()) {
                active,
                archived,
                trashed,
                ->
                TagsUiState(TagSummary.of(active, archived, trashed), isLoaded = true)
            }.distinctUntilChanged()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TagsUiState())

        suspend fun rename(
            from: String,
            to: String,
        ): Boolean = written { repository.renameTag(from, to) }

        suspend fun delete(tag: String): Boolean = written { repository.deleteTag(tag) }

        /** The repository throws when the device's storage or its key fails; nothing is written then. */
        private suspend fun written(block: suspend () -> Unit): Boolean =
            try {
                block()
                true
            } catch (_: IOException) {
                false
            } catch (_: GeneralSecurityException) {
                false
            }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }

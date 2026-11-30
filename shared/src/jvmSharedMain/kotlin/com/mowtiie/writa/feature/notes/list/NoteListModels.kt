package com.mowtiie.writa.feature.notes.list

import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.RefreshFailure
import com.mowtiie.writa.feature.notes.RefreshState
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.FormatStyle
import java.util.Locale

/** A note in the list with the key the list tracks it by, which does not change when an upload renames the note. */
data class NoteListItem(
    val key: Long,
    val note: Note,
)

/** The notice above the list when what is shown may be out of date. */
sealed interface NotesBanner {
    /** Offline, and changes made here are waiting to upload. */
    data class UnsentChanges(
        val count: Int,
    ) : NotesBanner

    data class RefreshFailed(
        val reason: RefreshFailure,
    ) : NotesBanner

    companion object {
        /**
         * Only a failed refresh shows a banner; while loading, the refresh indicator says it. An outdated database
         * has no banner: the update screen replaces the list.
         */
        fun of(
            refresh: RefreshState,
            pendingChanges: Int,
        ): NotesBanner? {
            val reason = (refresh as? RefreshState.Failed)?.reason ?: return null
            if (reason == RefreshFailure.SchemaOutdated) return null
            return if (reason == RefreshFailure.Offline && pendingChanges > 0) {
                UnsentChanges(pendingChanges)
            } else {
                RefreshFailed(reason)
            }
        }
    }
}

/** Why the list has nothing to show. */
sealed interface EmptyReason {
    data object NoNotes : EmptyReason

    data class NoMatchForSearch(
        val search: String,
    ) : EmptyReason

    /** A tag view with nothing in it, for example after its last note was untagged. */
    data class NoMatchForTag(
        val tag: String,
    ) : EmptyReason

    /** The tag filter leaves nothing (with or without a search). */
    data object NoMatchForTags : EmptyReason

    /** Nothing is saved on the device and the notes could not be fetched. */
    data object LoadFailed : EmptyReason

    companion object {
        /**
         * Null while the notes are still loading, and whenever there is something to show. In a tag view, [tag], an
         * empty list is about the tag (or the search within it), never "no notes yet".
         */
        fun of(
            isLoaded: Boolean,
            totalNotes: Int,
            shown: Int,
            search: String,
            loadFailed: Boolean = false,
            tag: String? = null,
            filtering: Boolean = false,
        ): EmptyReason? =
            when {
                !isLoaded || shown > 0 -> null
                totalNotes == 0 && loadFailed -> LoadFailed
                tag != null && search.isNotBlank() -> NoMatchForSearch(search.trim())
                tag != null -> NoMatchForTag(tag)
                totalNotes == 0 -> NoNotes
                search.isNotBlank() -> NoMatchForSearch(search.trim())
                filtering -> NoMatchForTags
                else -> NoNotes
            }
    }
}

/** Dates in the list, in the user's own zone and language. */
class NoteDates(
    private val zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
) {
    private val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)

    /** The calendar date of a server timestamp, or null if it cannot be read. */
    fun format(timestamp: String?): String? =
        try {
            timestamp?.let { formatter.format(OffsetDateTime.parse(it).atZoneSameInstant(zone)) }
        } catch (_: DateTimeParseException) {
            null
        }
}

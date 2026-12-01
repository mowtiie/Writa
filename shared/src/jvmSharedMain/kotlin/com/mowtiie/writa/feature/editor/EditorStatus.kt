package com.mowtiie.writa.feature.editor

import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

/** How long ago a note was last edited, as the desktop's status line says it. */
internal sealed interface EditedAgo {
    /** Under a minute ago. */
    data object JustNow : EditedAgo

    data class Minutes(
        val count: Int,
    ) : EditedAgo

    data class Hours(
        val count: Int,
    ) : EditedAgo

    /** A day or more ago: the date is said instead. */
    data object Earlier : EditedAgo

    companion object {
        /** [timestamp] (a server timestamp) as seen at [now], or null when it cannot be read. */
        fun of(
            timestamp: String?,
            now: Instant,
        ): EditedAgo? {
            val at =
                try {
                    timestamp?.let { OffsetDateTime.parse(it).toInstant() } ?: return null
                } catch (_: DateTimeParseException) {
                    return null
                }
            // A clock a little behind the server's still reads as just now.
            val minutes = Duration.between(at, now).toMinutes().coerceAtLeast(0)
            return when {
                minutes < 1 -> JustNow
                minutes < MINUTES_PER_HOUR -> Minutes(minutes.toInt())
                minutes < MINUTES_PER_DAY -> Hours((minutes / MINUTES_PER_HOUR).toInt())
                else -> Earlier
            }
        }

        private const val MINUTES_PER_HOUR = 60
        private const val MINUTES_PER_DAY = 24 * 60
    }
}

/** A note's words and characters (line breaks not counted), and those of its selection when there is one. */
internal data class TextCounts(
    val words: Int,
    val characters: Int,
    val selectedWords: Int? = null,
    val selectedCharacters: Int? = null,
) {
    companion object {
        private val word = Regex("\\S+")

        fun of(
            text: CharSequence,
            selectionStart: Int,
            selectionEnd: Int,
        ): TextCounts {
            val start = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
            val end = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)
            val selected = if (start < end) text.subSequence(start, end) else null
            return TextCounts(
                words = words(text),
                characters = characters(text),
                selectedWords = selected?.let(::words),
                selectedCharacters = selected?.let(::characters),
            )
        }

        private fun words(text: CharSequence) = word.findAll(text).count()

        private fun characters(text: CharSequence) = text.count { it != '\n' && it != '\r' }
    }
}

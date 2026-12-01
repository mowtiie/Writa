package com.mowtiie.writa.feature.editor

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EditorStatusTest {
    private val now = Instant.parse("2026-12-01T12:00:00Z")

    private fun ago(timestamp: String) = EditedAgo.of(timestamp, now)

    @Test
    fun recentEditsAreSaidInMinutesThenHours() {
        assertEquals(EditedAgo.JustNow, ago("2026-12-01T11:59:30Z"))
        assertEquals(EditedAgo.Minutes(1), ago("2026-12-01T11:59:00Z"))
        assertEquals(EditedAgo.Minutes(59), ago("2026-12-01T11:00:01Z"))
        assertEquals(EditedAgo.Hours(1), ago("2026-12-01T11:00:00Z"))
        assertEquals(EditedAgo.Hours(23), ago("2026-11-30T12:00:01Z"))
        assertEquals(EditedAgo.Earlier, ago("2026-11-30T12:00:00Z"))
    }

    @Test
    fun anOffsetIsTakenIntoAccountAndAClockBehindReadsAsJustNow() {
        assertEquals(EditedAgo.Minutes(5), ago("2026-12-01T13:55:00+02:00"))
        assertEquals(EditedAgo.JustNow, ago("2026-12-01T12:03:00Z"))
    }

    @Test
    fun anUnreadableTimeIsNotSaid() {
        assertNull(EditedAgo.of(null, now))
        assertNull(ago("yesterday"))
    }

    @Test
    fun wordsAndCharactersAreCountedWithoutLineBreaks() {
        assertEquals(TextCounts(words = 3, characters = 13), TextCounts.of("Milk,\neggs  ok", 0, 0))
        assertEquals(TextCounts(words = 0, characters = 0), TextCounts.of("", 0, 0))
    }

    @Test
    fun aSelectionIsCountedTooEitherWayRound() {
        val text = "Milk, eggs, bread"
        assertEquals(TextCounts(3, 17, selectedWords = 2, selectedCharacters = 10), TextCounts.of(text, 0, 10))
        assertEquals(TextCounts(3, 17, selectedWords = 2, selectedCharacters = 10), TextCounts.of(text, 10, 0))
    }
}

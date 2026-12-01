package com.mowtiie.writa.feature.notes.sync

import com.mowtiie.writa.feature.notes.dateTimeText
import kotlinx.coroutines.runBlocking
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals

class DatedConflictTitleTest {
    @Test
    fun aConflictCopyIsNamedWithTheDateAndTimeItWasMade() {
        val clock = Clock.fixed(Instant.parse("2026-12-02T09:41:00Z"), ZoneOffset.UTC)

        val title = runBlocking { DatedConflictTitle(clock).of("Desk note") }

        assertEquals("Desk note (conflict copy, ${dateTimeText(clock)})", title)
    }
}

package com.mowtiie.writa.feature.notes

import kotlin.time.Instant

/**
 * [value], a timestamp from outside the app, as notes keep it; null when it is not one the server would take (years
 * 1 to 9999), so that a bad date in a file costs the date rather than the note.
 */
fun noteDate(value: String?): String? =
    value
        ?.let(Instant::parseOrNull)
        ?.takeIf { it.epochSeconds in FIRST_SECOND..LAST_SECOND }
        ?.toString()

private const val FIRST_SECOND = -62_135_596_800L
private const val LAST_SECOND = 253_402_300_799L

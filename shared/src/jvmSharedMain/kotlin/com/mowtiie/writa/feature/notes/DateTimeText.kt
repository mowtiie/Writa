package com.mowtiie.writa.feature.notes

import java.time.Clock
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * The date and time now, in the device's own style ("Dec 2, 2026, 9:41 AM"; "2 Dec 2026, 09:41" in the UK), as the
 * notes list shows dates: an untitled note's title, and what tells conflict copies apart.
 */
fun dateTimeText(
    clock: Clock,
    locale: Locale = Locale.getDefault(),
): String =
    DateTimeFormatter
        .ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withLocale(locale)
        .format(LocalDateTime.now(clock))

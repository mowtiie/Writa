package com.mowtiie.writa.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class WindowTitleTest {
    @Test
    fun withNothingOpenTheTitleIsTheAppsName() {
        assertEquals("Writa", WindowTitle().text("Writa"))
    }

    @Test
    fun theLastEntryNamesTheWindowUntilItGoes() {
        val title = WindowTitle()
        val list = WindowTitle.Entry().also { it.text.value = "Notes" }
        val note = WindowTitle.Entry().also { it.text.value = "Trip to Lisbon" }

        title.add(list)
        title.add(note)
        assertEquals("Trip to Lisbon — Writa", title.text("Writa"))

        title.remove(note)
        assertEquals("Notes — Writa", title.text("Writa"))
    }

    @Test
    fun aBlankEntryLeavesTheAppsName() {
        val title = WindowTitle()
        title.add(WindowTitle.Entry().also { it.text.value = "  " })

        assertEquals("Writa", title.text("Writa"))
    }
}

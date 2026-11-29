package com.mowtiie.writa.feature.tags

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TagListingTest {
    private val home = TagSummary("home", inNotes = 3, archived = 1, trashed = 0)
    private val work = TagSummary("Work", inNotes = 1, archived = 0, trashed = 0)
    private val old = TagSummary("old", inNotes = 0, archived = 2, trashed = 1)
    private val gone = TagSummary("gone", inNotes = 0, archived = 0, trashed = 1)
    private val all = listOf(home, work, old, gone)

    private fun names(
        search: String = "",
        sort: TagSort = TagSort.MOST_USED,
    ) = all.shown(search, sort).map { it.name }

    @Test
    fun mostUsedFirstThenByName() {
        assertEquals(listOf("home", "old", "gone", "Work"), names())
    }

    @Test
    fun leastUsedFirstThenByName() {
        assertEquals(listOf("gone", "Work", "old", "home"), names(sort = TagSort.LEAST_USED))
    }

    @Test
    fun byNameIgnoresCaseEitherWay() {
        assertEquals(listOf("gone", "home", "old", "Work"), names(sort = TagSort.NAME_AZ))
        assertEquals(listOf("Work", "old", "home", "gone"), names(sort = TagSort.NAME_ZA))
    }

    @Test
    fun searchMatchesAnywhereInTheNameIgnoringCaseAndALeadingHash() {
        assertEquals(listOf("Work"), names(search = "OR"))
        assertEquals(listOf("home"), names(search = " #hom "))
        assertEquals(emptyList<String>(), names(search = "zzz"))
    }

    @Test
    fun anEmptyScreenSaysWhy() {
        assertNull(emptyReason(isLoaded = false, total = 0, shown = 0, search = ""))
        assertNull(emptyReason(isLoaded = true, total = 3, shown = 1, search = "x"))
        assertEquals(TagsEmpty.NoTags, emptyReason(true, total = 0, shown = 0, search = ""))
        assertEquals(TagsEmpty.NoTags, emptyReason(true, total = 0, shown = 0, search = "x"))
        assertEquals(TagsEmpty.NoMatchForSearch("x"), emptyReason(true, total = 3, shown = 0, search = " x "))
    }
}

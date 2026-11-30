package com.mowtiie.writa.feature.notes.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class ClickSelectionTest {
    private val order = listOf(10L, 20L, 30L, 40L, 50L)

    @Test
    fun aRangeAddsEveryNoteFromTheAnchorDownToTheClickedOne() {
        assertEquals(setOf(20L, 30L, 40L), rangeSelection(order, setOf(20L), anchor = 20L, key = 40L))
    }

    @Test
    fun aRangeWorksUpwardsToo() {
        assertEquals(setOf(20L, 30L, 40L), rangeSelection(order, setOf(40L), anchor = 40L, key = 20L))
    }

    @Test
    fun aRangeKeepsWhatWasAlreadySelected() {
        assertEquals(setOf(10L, 30L, 40L, 50L), rangeSelection(order, setOf(10L, 30L), anchor = 30L, key = 50L))
    }

    @Test
    fun withoutAnAnchorOnlyTheClickedNoteIsAdded() {
        assertEquals(setOf(30L), rangeSelection(order, emptySet(), anchor = null, key = 30L))
    }

    @Test
    fun anAnchorNoLongerListedCountsAsNone() {
        assertEquals(setOf(30L), rangeSelection(order, emptySet(), anchor = 99L, key = 30L))
    }

    @Test
    fun aNoteNotListedChangesNothing() {
        assertEquals(setOf(20L), rangeSelection(order, setOf(20L), anchor = 20L, key = 99L))
    }
}

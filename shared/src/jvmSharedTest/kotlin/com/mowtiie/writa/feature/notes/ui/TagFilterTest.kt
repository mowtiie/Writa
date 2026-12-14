package com.mowtiie.writa.feature.notes.ui

import androidx.lifecycle.SavedStateHandle
import com.mowtiie.writa.feature.notes.Note
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class TagFilterTest {
    private val filter = TagFilter(SavedStateHandle())

    private fun note(
        id: Long,
        vararg tags: String,
    ) = Note(id, "t", null, tags.toList(), false, false, "c", null, null)

    private val notes =
        listOf(
            note(1, "work/admin"),
            note(2, "work/projects/writa"),
            note(3, "home"),
            note(4, "home"),
            note(5, "home"),
        )

    private fun chips() = runBlocking { filter.state(notes, filter.choice.first()) }.tags.map { it.name to it.count }

    private fun picked() = runBlocking { filter.choice.first().selected }

    @Test
    fun atFirstOnlyTheTopLevelIsOffered() {
        assertEquals(listOf("home" to 3, "work" to 2), chips())
    }

    @Test
    fun pickingATagOffersTheTagsUnderItRightAfterIt() {
        filter.actions.onToggle("work")

        assertEquals(listOf("work" to 2, "work/admin" to 1, "work/projects" to 1, "home" to 3), chips())

        filter.actions.onToggle("work/projects")

        assertEquals(
            listOf("work" to 2, "work/admin" to 1, "work/projects" to 1, "work/projects/writa" to 1, "home" to 3),
            chips(),
        )
    }

    @Test
    fun unpickingATagUnpicksWhatWasPickedUnderIt() {
        filter.actions.onToggle("home")
        filter.actions.onToggle("work")
        filter.actions.onToggle("work/admin")

        filter.actions.onToggle("work")

        assertEquals(setOf("home"), picked())
    }

    @Test
    fun aPickedTagThatNoNoteHasAnyMoreStays() {
        filter.only("old/thing")

        assertEquals(listOf("old/thing" to 0, "home" to 3, "work" to 2), chips())
    }
}

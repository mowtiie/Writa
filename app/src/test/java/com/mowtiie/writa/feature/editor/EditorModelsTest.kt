package com.mowtiie.writa.feature.editor

import com.mowtiie.writa.feature.notes.Tags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorModelsTest {
    @Test
    fun aCommaEndsEachTagSoSeveralCanBePastedAtOnce() {
        val commit = TagEntry.commit(emptyList(), "home, #work ,  ,Errands")

        assertEquals(listOf("home", "work", "Errands"), commit.tags)
        assertNull(commit.rejected)
    }

    @Test
    fun aTagTheNoteAlreadyHasIsDroppedWhateverItsCase() {
        assertEquals(listOf("Home"), TagEntry.commit(listOf("Home"), "home").tags)
    }

    @Test
    fun theFirstTagThatDoesNotFitIsKeptAndTheOthersAreStillAdded() {
        val full = (1..9).map { "t$it" }

        val commit = TagEntry.commit(full, "ten, eleven, twelve")

        assertEquals(full + "ten", commit.tags)
        assertEquals("eleven", commit.rejected)
    }

    @Test
    fun thePickerOffersTheNotesTagsFirstThenTheOthersEachOnce() {
        val known = listOf("Work", "home", "Ideas")

        assertEquals(listOf("Home", "Work", "Ideas"), TagEntry.choices(known, listOf("Home"), ""))
    }

    @Test
    fun thePickerSearchMatchesAnywhereInTheTagIgnoringCase() {
        val known = listOf("Home", "Work", "Homework")

        assertEquals(listOf("Work", "Homework"), TagEntry.choices(known, emptyList(), "WORK"))
        assertEquals(listOf("Home", "Homework"), TagEntry.choices(known, emptyList(), "#ho"))
    }

    @Test
    fun tickingATagDoesNotMoveItInTheOpenPicker() {
        val known = listOf("work", "ideas")
        val order = TagEntry.choices(known, listOf("home"), "").map(Tags::key)

        // Ticking "ideas" puts it among the note's tags, which come first, but the open picker keeps its place.
        val ticked = TagEntry.choices(known, listOf("home", "ideas"), "")
        assertEquals(listOf("home", "ideas", "work"), ticked)
        assertEquals(listOf("home", "work", "ideas"), TagEntry.inOrder(ticked, order))
    }

    @Test
    fun aTagCreatedInTheOpenPickerComesFirst() {
        val order = listOf("home", "work")

        assertEquals(listOf("garden", "home", "work"), TagEntry.inOrder(listOf("home", "garden", "work"), order))
    }

    @Test
    fun onlyATagThatDoesNotExistYetCanBeCreated() {
        val known = listOf("Home")

        assertEquals("Garden", TagEntry.creatable(known, listOf("Work"), " #Garden "))
        assertNull(TagEntry.creatable(known, listOf("Work"), "home"))
        assertNull(TagEntry.creatable(known, listOf("Work"), "WORK"))
        assertNull(TagEntry.creatable(known, emptyList(), "  "))
    }

    @Test
    fun draftsAreTheSameIgnoringSpacesAndTheCaseAndOrderOfTags() {
        val a = NoteDraft(" Title ", "body ", listOf("a", "B"), true)
        val b = NoteDraft("Title", " body", listOf("b", "A"), true)

        assertTrue(a.sameAs(b))
        assertFalse(a.sameAs(b.copy(pinned = false)))
        assertFalse(a.sameAs(b.copy(content = "other")))
    }

    @Test
    fun aSearchInTheTagPickerIsNotAnUnsavedChange() {
        val draft = NoteDraft("Title", tags = listOf("a"))

        assertFalse(EditorUiState(draft = draft, original = draft, tagInput = "b").hasUnsavedChanges)
    }
}

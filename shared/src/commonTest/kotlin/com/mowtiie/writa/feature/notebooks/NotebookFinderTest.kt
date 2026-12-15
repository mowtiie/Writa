package com.mowtiie.writa.feature.notebooks

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NotebookFinderTest {
    private fun nb(
        id: String,
        parent: String? = null,
        name: String = id,
        deleted: Boolean = false,
    ) = Notebook(id, name, parent, "t", null, if (deleted) "d" else null)

    private val all =
        listOf(
            nb("work", name = "Work"),
            nb("clients", "work", "Clients"),
            nb("acme", "clients", "Acme Corp"),
            nb("home", name = "Home"),
            nb("recipes", "home", "Recipes"),
            nb("workout", name = "Workout"),
        )

    private fun ids(
        query: String,
        recent: List<String> = emptyList(),
    ) = NotebookFinder.find(all, query, recent).map { it.id }

    @Test
    fun anEmptyQueryListsRecentFirstThenTheRestByPath() {
        assertEquals(listOf("recipes", "acme"), ids("", listOf("recipes", "acme")).take(2))
        assertEquals(6, ids("").size)
        assertEquals(listOf("home", "recipes", "work", "clients", "acme", "workout"), ids(""))
    }

    @Test
    fun aNameThatStartsWithTheQueryBeatsOneThatOnlyHoldsIt() {
        // "Work" (exact), then "Workout" (starts with it), then what is inside Work (only on its path).
        assertEquals(listOf("work", "workout", "clients", "acme"), ids("work"))
    }

    @Test
    fun caseIsIgnoredAndEveryWordMustMatch() {
        assertEquals(listOf("acme"), ids("ACME work"))
        assertEquals(emptyList(), ids("acme home"))
    }

    @Test
    fun aWordStartingAnyWordOfTheNameCounts() {
        assertEquals("acme", ids("corp").first())
    }

    @Test
    fun recentBreaksATie() {
        val notebooks = listOf(nb("a", name = "Notes A"), nb("b", name = "Notes B"))
        assertEquals(listOf("b", "a"), NotebookFinder.find(notebooks, "notes", recent = listOf("b")).map { it.id })
    }

    @Test
    fun deletedNotebooksAreNotFound() {
        assertTrue(NotebookFinder.find(all + nb("gone", name = "Work gone", deleted = true), "gone").isEmpty())
    }

    @Test
    fun aMatchKnowsItsPath() {
        val match = NotebookFinder.find(all, "acme").single()
        assertEquals(listOf("Work", "Clients", "Acme Corp"), match.path)
        assertEquals("Work › Clients › Acme Corp", match.pathText())
    }

    @Test
    fun theLimitCutsTheList() {
        assertEquals(2, NotebookFinder.find(all, "", limit = 2).size)
    }

    @Test
    fun existingKeepsTheOrderAndDropsWhatIsGone() {
        val ids = listOf("home", "gone", "nowhere", "work", "home")
        val found = NotebookFinder.existing(all + nb("gone", deleted = true), ids)
        assertEquals(listOf("home", "work"), found.map { it.id })
    }
}

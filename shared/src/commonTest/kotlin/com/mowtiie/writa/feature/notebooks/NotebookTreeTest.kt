package com.mowtiie.writa.feature.notebooks

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NotebookTreeTest {
    private fun nb(
        id: String,
        parent: String? = null,
        name: String = id,
        deleted: Boolean = false,
    ) = Notebook(id, name, parent, "t", null, if (deleted) "d" else null)

    private val all = listOf(nb("work"), nb("projects", "work"), nb("writa", "projects"), nb("home"), nb("Alpha"))

    @Test
    fun topLevelIsByNameIgnoringCase() {
        assertEquals(listOf("Alpha", "home", "work"), NotebookTree.childrenOf(all, null).map { it.name })
    }

    @Test
    fun aClosedBranchHidesWhatIsInside() {
        assertEquals(listOf("Alpha", "home", "work"), NotebookTree.flatten(all, emptySet()).map { it.id })
    }

    @Test
    fun anOpenBranchShowsItsChildrenDeeper() {
        val rows = NotebookTree.flatten(all, setOf("work", "projects"))
        assertEquals(listOf("Alpha", "home", "work", "projects", "writa"), rows.map { it.id })
        assertEquals(listOf(0, 0, 0, 1, 2), rows.map { it.depth })
        assertTrue(rows.first { it.id == "work" }.hasChildren)
        assertFalse(rows.first { it.id == "home" }.hasChildren)
    }

    @Test
    fun anOpenBranchOfAClosedParentStaysHidden() {
        assertEquals(3, NotebookTree.flatten(all, setOf("projects")).size)
    }

    @Test
    fun deletedNotebooksAreLeftOut() {
        val rows = NotebookTree.flatten(all + nb("gone", deleted = true), emptySet())
        assertFalse(rows.any { it.id == "gone" })
    }

    @Test
    fun aNotebookWhoseParentIsGoneIsShownAtTheTop() {
        val rows =
            NotebookTree.flatten(
                listOf(nb("child", "missing"), nb("kid", "dead"), nb("dead", deleted = true)),
                emptySet(),
            )
        assertEquals(listOf("child", "kid"), rows.map { it.id })
        assertEquals(listOf(0, 0), rows.map { it.depth })
    }

    @Test
    fun aLoopDoesNotHangOrRepeat() {
        val rows = NotebookTree.flatten(listOf(nb("a", "b"), nb("b", "a")), setOf("a", "b"))
        assertTrue(rows.size <= 2)
    }

    @Test
    fun theCountsAreOfNotesDirectlyInEachNotebook() {
        val counts = NotebookTree.noteCounts(all, listOf("work", "work", "home", null, "gone"))
        assertEquals(mapOf("work" to 2, "home" to 1), counts)
        assertEquals(2, NotebookTree.flatten(all, emptySet(), counts).first { it.id == "work" }.noteCount)
    }

    @Test
    fun thePathRunsFromTheTopLevelDown() {
        assertEquals(listOf("work", "projects", "writa"), NotebookTree.path(all, "writa").map { it.id })
        assertTrue(NotebookTree.path(all, "nope").isEmpty())
        assertTrue(NotebookTree.path(all, null).isEmpty())
    }

    @Test
    fun namesClashAmongSiblingsOnlyAndIgnoringCase() {
        assertTrue(NotebookTree.nameTaken(all, null, "  HOME "))
        assertFalse(NotebookTree.nameTaken(all, "work", "home"))
        assertFalse(NotebookTree.nameTaken(all, null, "home", except = "home"))
    }

    @Test
    fun namesAreCleaned() {
        assertEquals("a b", NotebookTree.clean("  a \n  b "))
        assertEquals(NotebookTree.MAX_NAME_LENGTH, NotebookTree.clean("x".repeat(100)).length)
        assertEquals("", NotebookTree.clean(null))
    }

    @Test
    fun aPathReadsAsOneLine() {
        assertEquals("work › projects › writa", NotebookTree.pathText(all, "writa"))
        assertEquals("work", NotebookTree.pathText(all, "work", separator = "/"))
        assertEquals(null, NotebookTree.pathText(all, null))
        assertEquals(null, NotebookTree.pathText(all, "gone"))
    }

    @Test
    fun aLongPathIsCutFromTheStartAtAName() {
        val names = listOf("Work", "Projects", "Writa", "Notebooks")
        assertEquals("Work", NotebookTree.shortened(listOf("Work")))
        assertEquals("Work › Projects", NotebookTree.shortened(listOf("Work", "Projects")))
        assertEquals("…/Writa/Notebooks", NotebookTree.shortened(names, separator = "/", maxLength = 18))
        // A last name that alone is too long is still shown whole, never in part.
        assertEquals("…/Notebooks", NotebookTree.shortened(names, separator = "/", maxLength = 3))
    }
}

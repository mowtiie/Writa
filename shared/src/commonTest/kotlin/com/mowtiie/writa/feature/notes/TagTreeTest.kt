package com.mowtiie.writa.feature.notes

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TagTreeTest {
    private fun note(
        id: Long,
        vararg tags: String,
    ) = Note(id, "t", null, tags.toList(), false, false, "c", null, null)

    private fun List<Note>.ids() = map { it.id }

    @Test
    fun parentsExistBecauseAChildDoes() {
        val work = TagTree.of(listOf(note(1, "work/projects/writa"))).single()
        val projects = work.children.single()
        val writa = projects.children.single()

        assertEquals("work", work.path)
        assertEquals("projects", projects.part)
        assertEquals("work/projects/writa", writa.path)
        assertTrue(work.own.isEmpty())
        assertEquals(listOf(1L), work.under.ids())
        assertEquals(listOf(1L), writa.own.ids())
    }

    @Test
    fun aNoteCountsOnceUnderAParentOfSeveralOfItsTags() {
        val work =
            TagTree
                .of(listOf(note(1, "work/a", "work/b"), note(2, "work"), note(3, "work", "work/a")))
                .single()

        assertEquals(listOf(1L, 2L, 3L), work.under.ids())
        assertEquals(listOf(2L, 3L), work.own.ids())
        assertEquals(listOf("a", "b"), work.children.map { it.part })
        assertEquals(
            listOf(1L, 3L),
            work.children
                .first()
                .under
                .ids(),
        )
    }

    @Test
    fun aLevelSpelledDifferentlyIsOneTagNamedAsFirstSeen() {
        val work = TagTree.of(listOf(note(1, "Work/Projects"), note(2, "work/projects"), note(3, "WORK/x"))).single()

        assertEquals("Work", work.path)
        assertEquals(listOf("Work/Projects", "Work/x"), work.children.map { it.path })
        assertEquals(
            listOf(1L, 2L),
            work.children
                .first()
                .own
                .ids(),
        )
    }

    @Test
    fun tagsAreInNameOrderIgnoringCase() {
        val tree = TagTree.of(listOf(note(1, "zeta", "Beta", "alpha")))

        assertEquals(listOf("alpha", "Beta", "zeta"), tree.map { it.path })
    }

    @Test
    fun rowsKeepTheOrderTheyCameInAndShowOpenBranches() {
        val tags = Tags.withAncestors(listOf("z/b", "a", "z/a/deep"))

        assertEquals(listOf("z", "a"), TagTree.rows(tags, "") { false }.map { it.tag })
        assertEquals(listOf("z", "z/b", "z/a", "a"), TagTree.rows(tags, "") { it == "z" }.map { it.tag })
        val found = TagTree.rows(tags, "deep") { false }
        assertEquals(listOf("z", "z/a", "z/a/deep"), found.map { it.tag })
        assertTrue(found.none { it.canToggle })
    }

    @Test
    fun noNotesNoTags() {
        assertTrue(TagTree.of(emptyList()).isEmpty())
    }
}

package com.mowtiie.writa.feature.tags

import com.mowtiie.writa.feature.notes.Note
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TagListingTest {
    private val home = TagSummary("home", inNotes = 3, archived = 1, trashed = 0)
    private val work = TagSummary("Work", inNotes = 1, archived = 0, trashed = 0)
    private val old = TagSummary("old", inNotes = 0, archived = 2, trashed = 1)
    private val gone = TagSummary("gone", inNotes = 0, archived = 0, trashed = 1)
    private val all = listOf(home, work, old, gone)

    private fun names(
        search: String = "",
        sort: TagSort = TagSort.MOST_USED,
    ) = all.rows(search, sort) { true }.map { it.tag.name }

    private val nested =
        TagSummary.of(
            active =
                listOf(
                    note(1, "work/projects/writa", "home"),
                    note(2, "work/admin"),
                    note(3, "work"),
                    note(4, "home"),
                ),
            archived = listOf(note(5, "Work/Projects", archived = true)),
            trashed = emptyList(),
        )

    private fun note(
        id: Long,
        vararg tags: String,
        archived: Boolean = false,
    ) = Note(id, "t", null, tags.toList(), false, archived, "c", null, null)

    private fun rows(
        search: String = "",
        sort: TagSort = TagSort.MOST_USED,
        vararg open: String,
    ) = nested.rows(search, sort) { it in open }

    @Test
    fun everyLevelCountsTheNotesUnderIt() {
        assertEquals(
            listOf(
                TagSummary("work", 3, 1, 0),
                TagSummary("home", 2, 0, 0),
                TagSummary("work/projects", 1, 1, 0),
                TagSummary("work/admin", 1, 0, 0),
                TagSummary("work/projects/writa", 1, 0, 0),
            ),
            nested,
        )
    }

    @Test
    fun onlyOpenBranchesShowTheirChildrenUnderThem() {
        assertEquals(listOf("work", "home"), rows().map { it.tag.name })
        assertEquals(
            listOf("work", "work/projects", "work/admin", "home"),
            rows(open = arrayOf("work")).map { it.tag.name },
        )
        // A child's own branch stays hidden while its parent is closed.
        assertEquals(listOf("work", "home"), rows(open = arrayOf("work/projects")).map { it.tag.name })
    }

    @Test
    fun childrenAreSortedAmongThemselvesByTheirOwnName() {
        assertEquals(
            listOf("home", "work", "work/admin", "work/projects"),
            rows(sort = TagSort.NAME_AZ, open = arrayOf("work")).map { it.tag.name },
        )
    }

    @Test
    fun aRowSaysWhetherItCanOpen() {
        val (work, projects) = rows(open = arrayOf("work"))

        assertEquals(TagEntry(work.tag, hasChildren = true, isOpen = true), work)
        assertEquals(TagEntry(projects.tag, hasChildren = true, isOpen = false), projects)
        assertEquals(false, rows().last().hasChildren)
    }

    @Test
    fun searchOpensTheWayToEveryMatch() {
        val found = rows(search = "writa")

        assertEquals(listOf("work", "work/projects", "work/projects/writa"), found.map { it.tag.name })
        assertEquals(listOf(true, true, false), found.map { it.isOpen })
        assertEquals(listOf(false, false, false), found.map { it.canToggle })
        assertEquals(
            listOf("work", "work/projects", "work/projects/writa", "work/admin"),
            rows(search = "work/").map { it.tag.name },
        )
    }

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

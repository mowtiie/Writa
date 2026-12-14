package com.mowtiie.writa.feature.notes

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TagsTest {
    @Test
    fun cleanTrimsCollapsesAndDropsHash() {
        assertEquals("home office", Tags.clean("  home    office "))
        assertEquals("work", Tags.clean("#work"))
        assertEquals("work", Tags.clean("##  work"))
        assertEquals("work", Tags.clean("# # work"))
        assertEquals("", Tags.clean("   "))
        assertEquals("", Tags.clean("#"))
        assertEquals("", Tags.clean(null))
    }

    @Test
    fun cleanShortensLongTags() {
        assertEquals(Tags.MAX_TAG_LENGTH, Tags.clean("x".repeat(Tags.MAX_TAG_LENGTH + 20)).length)
        assertEquals("a".repeat(29), Tags.clean("a".repeat(29) + " " + "b".repeat(10)))
    }

    @Test
    fun addIgnoresDuplicatesIgnoringCase() {
        val tags = Tags.add(emptyList(), "Work")

        assertEquals(listOf("Work"), tags)
        assertEquals(listOf("Work"), Tags.add(tags, " work "))
        assertEquals(listOf("Work"), Tags.add(tags, ""))
    }

    @Test
    fun addHasNoLimit() {
        val many = (0 until 60).fold(emptyList<String>()) { tags, i -> Tags.add(tags, "t$i") }

        assertEquals(60, many.size)
        assertEquals(many + "one more", Tags.add(many, "one more"))
    }

    @Test
    fun normalizeKeepsTheFirstSpellingAndDropsJunk() {
        val result = Tags.normalize(listOf("Work", " work", "#Home", "", "  ", "HOME"))

        assertEquals(listOf("Work", "Home"), result)
    }

    @Test
    fun normalizeAcceptsNull() {
        assertTrue(Tags.normalize(null).isEmpty())
    }

    @Test
    fun normalizeNeverDropsTagsForBeingMany() {
        val many = (0 until 25).map { "t$it" }

        assertEquals(many, Tags.normalize(many))
    }

    @Test
    fun sameTagsIgnoresOrderAndCase() {
        assertTrue(Tags.sameTags(listOf("a", "B"), listOf("b", "A")))
        assertFalse(Tags.sameTags(listOf("a"), listOf("a", "b")))
        assertFalse(Tags.sameTags(listOf("a", "b"), listOf("a", "c")))
        assertTrue(Tags.sameTags(emptyList(), emptyList()))
    }

    @Test
    fun matchesTheSelectedTagWhateverItsCase() {
        assertTrue(Tags.matches(listOf("Home"), "home"))
        assertTrue(Tags.matches(listOf("x", "WORK"), "work"))
        assertFalse(Tags.matches(listOf("other"), "home"))
        assertFalse(Tags.matches(emptyList(), "home"))
    }

    @Test
    fun aFilterOfSeveralTagsMatchesAllOrAnyWhateverTheirCase() {
        val picked = setOf("home", "work")

        assertTrue(Tags.matchesFilter(listOf("Home", "WORK", "x"), picked, all = true))
        assertFalse(Tags.matchesFilter(listOf("Home"), picked, all = true))
        assertTrue(Tags.matchesFilter(listOf("Home"), picked, all = false))
        assertFalse(Tags.matchesFilter(listOf("other"), picked, all = false))
        // No filter: every note.
        assertTrue(Tags.matchesFilter(emptyList(), emptySet(), all = true))
    }

    @Test
    fun aTagTakesInTheTagsUnderIt() {
        assertTrue(Tags.matches(listOf("Work/Projects"), "work"))
        assertTrue(Tags.matchesFilter(listOf("work/a", "home"), setOf("work", "home"), all = true))
        assertFalse(Tags.matches(listOf("homework"), "home"))
        assertFalse(Tags.matches(listOf("work"), "work/a"))
    }

    @Test
    fun aNameFitsWhenNoLevelIsTooLong() {
        val part = "x".repeat(Tags.MAX_TAG_LENGTH)

        assertTrue(Tags.fits("$part/$part"))
        assertFalse(Tags.fits("${part}x"))
    }

    @Test
    fun whatIsTypedFindsAnyPartAndASlashWhatIsUnder() {
        assertTrue(Tags.matchesTyped("work/Projects", " #proj "))
        assertTrue(Tags.matchesTyped("work/projects", "work/"))
        assertTrue(Tags.matchesTyped("work/projects/writa", "projects/"))
        assertFalse(Tags.matchesTyped("work", "work/"))
        assertFalse(Tags.matchesTyped("homework/a", "work/"))
        assertTrue(Tags.matchesTyped("anything", " "))
    }

    @Test
    fun everyLevelAboveATagIsATagToo() {
        assertEquals(listOf("a", "a/b", "a/b/c", "d"), Tags.withAncestors(listOf("a/b/c", "A", "d")))
    }

    @Test
    fun pickingATagUnderAPickedOneNarrowsIt() {
        val keys = setOf("work", "work/admin", "home")

        assertEquals(setOf("work/admin", "home"), Tags.narrowed(keys))
        assertFalse(Tags.matchesFilter(listOf("work/plans"), setOf("work", "work/admin"), all = false))
        assertTrue(Tags.matchesFilter(listOf("work/admin"), setOf("work", "work/admin"), all = false))
        assertFalse(Tags.matchesFilter(listOf("work/plans"), setOf("work", "work/admin"), all = true))
    }

    @Test
    fun noTagMatchesEverything() {
        assertTrue(Tags.matches(emptyList(), null))
        assertTrue(Tags.matches(listOf("a"), null))
    }

    @Test
    fun usageCountsCaseInsensitivelyMostUsedFirst() {
        val usage =
            Tags.usage(
                listOf(
                    listOf("Work", "home"),
                    listOf("work", "alpha"),
                    listOf("WORK"),
                    listOf("zeta"),
                ),
            )

        assertEquals(listOf("Work", "alpha", "home", "zeta"), usage.keys.toList())
        assertEquals(3, usage["Work"])
        assertEquals(1, usage["home"])
    }
}

package com.mowtiie.writa.feature.notes

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TagPathTest {
    @Test
    fun tidyTrimsEachPartAndDropsEmptyOnes() {
        assertEquals("work/projects", TagPath.tidy(" work / projects "))
        assertEquals("work/x", TagPath.tidy("work//x"))
        assertEquals("work", TagPath.tidy("/work/"))
        assertEquals("work/x", TagPath.tidy("#/ # work/x"))
        assertEquals("work/#1", TagPath.tidy("work/#1"))
        assertEquals("", TagPath.tidy(" / / "))
    }

    @Test
    fun theLengthLimitIsForEachPart() {
        val part = "x".repeat(Tags.MAX_TAG_LENGTH)

        assertEquals("$part/$part", TagPath.tidy("$part/$part"))
        assertEquals("$part/a", TagPath.tidy("${part}yz/a"))
        assertFalse(TagPath.isShortened("#$part / $part"))
        assertTrue(TagPath.isShortened("a/${part}y"))
    }

    @Test
    fun tidyingTwiceChangesNothing() {
        val once = TagPath.tidy("# /" + "a ".repeat(Tags.MAX_TAG_LENGTH) + "/ #b //c")

        assertEquals(once, TagPath.tidy(once))
    }

    @Test
    fun aLongPathIsShortenedFromTheStart() {
        assertEquals("work/projects/writa", TagPath.shortened("work/projects/writa"))
        assertEquals("…/projects/writa", TagPath.shortened("personal-things/projects/writa"))
        assertEquals("…/writa", TagPath.shortened("work/a-rather-long-middle-level/writa"))
        assertEquals("x".repeat(30), TagPath.shortened("x".repeat(30)))
        assertEquals("…/" + "y".repeat(30), TagPath.shortened("a/" + "y".repeat(30)))
    }

    @Test
    fun takingOutALevelMovesWhatIsUnderItUp() {
        assertNull(TagPath.withoutLevel("Work", "work"))
        assertEquals("a/b", TagPath.withoutLevel("work/a/b", "work"))
        assertEquals("a/c", TagPath.withoutLevel("a/b/c", "a/b"))
        assertEquals("homework", TagPath.withoutLevel("homework", "work"))
    }

    @Test
    fun aTagMovesUnderAnotherOrToTheTopButNeverUnderItself() {
        assertEquals("home/admin", TagPath.movedTo("work/admin", "home"))
        assertEquals("admin", TagPath.movedTo("work/admin", null))
        assertTrue(TagPath.canMove("work/admin", "home"))
        assertTrue(TagPath.canMove("work/admin", null))
        assertTrue(TagPath.canMove("work/a/b", "Work"))
        assertFalse(TagPath.canMove("work/admin", "WORK"))
        assertFalse(TagPath.canMove("work", null))
        assertFalse(TagPath.canMove("work", "Work"))
        assertFalse(TagPath.canMove("work", "work/admin"))
    }

    @Test
    fun aPathHasAParentAndAncestors() {
        assertEquals(listOf("a", "b", "c"), TagPath.parts("a/b/c"))
        assertEquals("c", TagPath.name("a/b/c"))
        assertEquals(2, TagPath.depth("a/b/c"))
        assertEquals("a/b", TagPath.parent("a/b/c"))
        assertEquals(listOf("a", "a/b"), TagPath.ancestors("a/b/c"))
        assertNull(TagPath.parent("a"))
        assertEquals(emptyList(), TagPath.ancestors("a"))
        assertEquals(0, TagPath.depth("a"))
    }

    @Test
    fun aTagIsUnderItselfAndItsAncestorsWhateverTheirCase() {
        assertTrue(TagPath.isUnder("Work", "work"))
        assertTrue(TagPath.isUnder("work/projects/writa", "WORK/Projects"))
        assertFalse(TagPath.isUnder("homework", "work"))
        assertFalse(TagPath.isUnder("workshop/a", "work"))
        assertFalse(TagPath.isUnder("work", "work/projects"))
    }

    @Test
    fun renameChangesTheLeadingPartsOfTheWholeBranch() {
        assertEquals("job", TagPath.rename("work", "work", "job"))
        assertEquals("job/projects", TagPath.rename("Work/projects", "work", "job"))
        assertEquals("archive/work/a", TagPath.rename("work/a", "work", "archive/work"))
        assertEquals("a/x", TagPath.rename("a/b/x", "a/b", "a"))
        assertEquals("homework", TagPath.rename("homework", "work", "job"))
    }
}

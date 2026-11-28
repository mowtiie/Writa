package com.mowtiie.writa.core.ui.markdown

import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.flavours.gfm.GFMTokenTypes
import org.intellij.markdown.parser.MarkdownParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Uses the same GFM parser the renderer uses, so the offsets are the ones a tap in preview would send. */
class TaskListsTest {
    private fun checkboxOffsets(content: String): List<Int> {
        val tree = MarkdownParser(GFMFlavourDescriptor()).buildMarkdownTreeFromString(content)
        val found = mutableListOf<Int>()

        fun walk(node: ASTNode) {
            if (node.type == GFMTokenTypes.CHECK_BOX) found += node.startOffset
            node.children.forEach(::walk)
        }
        walk(tree)
        return found
    }

    private fun toggleNth(
        content: String,
        index: Int,
    ): String = TaskLists.toggle(content, checkboxOffsets(content)[index])!!

    @Test
    fun parserOffsetsPointAtTheOpeningBracket() {
        val content = "- [ ] one\n  - [x] two\n* [X] three\n"
        val offsets = checkboxOffsets(content)

        assertEquals(3, offsets.size)
        offsets.forEach { assertEquals('[', content[it]) }
    }

    @Test
    fun togglingChangesOnlyTheMarkCharacter() {
        val content = "- [ ] buy milk   \n"

        assertEquals("- [x] buy milk   \n", toggleNth(content, 0))
        assertEquals(content, toggleNth(toggleNth(content, 0), 0))
    }

    @Test
    fun nestedAndIndentedItemsKeepTheirLayout() {
        val content = "- [ ] parent\n    - [x] child\n        - [ ] grandchild\n"

        assertEquals("- [ ] parent\n    - [ ] child\n        - [ ] grandchild\n", toggleNth(content, 1))
        assertEquals("- [ ] parent\n    - [x] child\n        - [x] grandchild\n", toggleNth(content, 2))
    }

    @Test
    fun starAndPlusMarkersAreKept() {
        val content = "* [ ] star\n\n+ [ ] plus\n"

        assertEquals("* [x] star\n\n+ [ ] plus\n", toggleNth(content, 0))
        assertEquals("* [ ] star\n\n+ [x] plus\n", toggleNth(content, 1))
    }

    @Test
    fun uppercaseXCountsAsCheckedAndUnchecksToASpace() {
        val content = "- [X] done\n"
        val offset = checkboxOffsets(content).single()

        assertTrue(TaskLists.isChecked(content, offset))
        assertEquals("- [ ] done\n", TaskLists.toggle(content, offset))
    }

    @Test
    fun aStaleOffsetIsRejectedInsteadOfCorruptingText() {
        val content = "- [ ] item\n"

        assertNull(TaskLists.toggle(content, 0))
        assertNull(TaskLists.toggle(content, -1))
        assertNull(TaskLists.toggle(content, content.length))
        assertNull(TaskLists.toggle("[y]", 0))
        assertFalse(TaskLists.isChecked(content, 100))
    }

    @Test
    fun bracketsOutsideListsAreNotCheckboxes() {
        assertTrue(checkboxOffsets("[ ] not a list\n\n`- [ ] code`\n\n```\n- [ ] fenced\n```\n").isEmpty())
    }

    @Test
    fun toggledMarkIsTheSingleCharacterThatFlipsTheBox() {
        val content = "- [ ] a\n- [x] b\n- [X] c\n"
        val (open, done, upper) = checkboxOffsets(content)

        assertEquals('x', TaskLists.toggledMark(content, open))
        assertEquals(' ', TaskLists.toggledMark(content, done))
        assertEquals(' ', TaskLists.toggledMark(content, upper))
        assertNull(TaskLists.toggledMark(content, open + 1))
        assertNull(TaskLists.toggledMark("[y]", 0))
    }
}

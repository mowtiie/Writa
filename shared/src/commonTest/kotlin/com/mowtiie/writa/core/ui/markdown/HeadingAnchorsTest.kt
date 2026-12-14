package com.mowtiie.writa.core.ui.markdown

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HeadingAnchorsTest {
    private val note =
        "Intro\n\n# Step 1\n\ntext\n\n## Step 2: Wi-Fi\n\nSetext **bold**\n---\n\n## Notes\n\n" +
            "> ## Quoted\n\n## Notes\n\n```\n# not a heading\n```\n\n## Ünï 😀 code `x_y`\n"

    private fun block(anchor: String): String? {
        val root = parseMarkdown(note)
        val index = HeadingAnchors.blockOf(root, note, anchor) ?: return null
        val node = root.children[index]
        return note.substring(node.startOffset, node.endOffset).lineSequence().first()
    }

    @Test
    fun slugsAreAsGitHubWritesThem() {
        assertEquals("step-2-wi-fi", HeadingAnchors.slug("Step 2: Wi-Fi"))
        assertEquals("a--b_c", HeadingAnchors.slug(" A & B_c "))
        assertEquals("ünï-😀", HeadingAnchors.slug("Ünï 😀"))
    }

    @Test
    fun aHeadingIsFoundByItsSlugOrItsText() {
        assertEquals("# Step 1", block("step-1"))
        assertEquals("## Step 2: Wi-Fi", block("step-2-wi-fi"))
        assertEquals("## Step 2: Wi-Fi", block("Step 2: Wi-Fi"))
        assertEquals("Setext **bold**", block("setext-bold"))
        assertEquals("> ## Quoted", block("Quoted"))
        assertEquals("## Ünï 😀 code `x_y`", block("ünï-😀-code-x_y"))
    }

    @Test
    fun aRepeatedHeadingsSlugHasANumber() {
        val root = parseMarkdown(note)
        val first = HeadingAnchors.blockOf(root, note, "notes")!!
        val second = HeadingAnchors.blockOf(root, note, "notes-1")!!

        assertEquals(true, second > first)
        assertNull(HeadingAnchors.blockOf(root, note, "notes-2"))
    }

    @Test
    fun whatNamesNoHeadingFindsNone() {
        for (anchor in listOf("", "intro", "not-a-heading", "step-3")) assertNull(block(anchor), anchor)
    }

    @Test
    fun anEscapedAddressIsRead() {
        assertEquals("ünï 1", HeadingAnchors.decoded("%C3%BCn%C3%AF%201"))
        assertEquals("100% 😀", HeadingAnchors.decoded("100% 😀"))
    }
}

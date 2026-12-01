package com.mowtiie.writa.core.ui.markdown

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class NoteLinksTest {
    @Test
    fun aLinkBecomesAReferenceOfTheSameLengthWithItsTargetAtTheEnd() {
        val content = "See [[Groceries]] and - [ ] milk"
        val prepared = NoteLinks.prepare(content)

        val body = prepared.substringBefore("\n\n")
        assertEquals(content.length, body.length)
        assertEquals("See ​[Groceries]​ and - [ ] milk", body)
        assertEquals(content.indexOf("[ ]"), body.indexOf("[ ]")) // a checkbox's offset is unchanged
        assertEquals("[Groceries]: writa-note:Groceries\n", prepared.substringAfter("\n\n"))
    }

    @Test
    fun eachTitleGetsOneTargetWhateverItsCase() {
        val prepared = NoteLinks.prepare("[[Trip plan]] then [[trip plan]] and [[Lisbon]]")
        assertEquals(
            "[Trip plan]: writa-note:Trip%20plan\n[Lisbon]: writa-note:Lisbon\n",
            prepared.substringAfter("\n\n"),
        )
        assertEquals(listOf("Trip plan", "Lisbon"), NoteLinks.titles("[[Trip plan]] [[trip plan]] [[Lisbon]]"))
    }

    @Test
    fun linksInCodeStayAsTyped() {
        val content = "`[[not a link]]`\n\n```\n[[nor this]]\n```\n\n    [[nor this one]]\n"
        assertSame(content, NoteLinks.prepare(content))
    }

    @Test
    fun whatIsNoTitleIsLeftAlone() {
        for (content in listOf("[[]]", "[[ ]]", "[[a|b]]", "[[a\nb]]", "[[a]b]]", "plain [text]")) {
            assertSame(content, NoteLinks.prepare(content), content)
        }
    }

    @Test
    fun theTitleIsReadBackFromTheLink() {
        assertEquals("Trip plan", NoteLinks.titleOf("writa-note:Trip%20plan"))
        assertEquals("Trip plan", NoteLinks.titleOf("<writa-note:Trip%20plan>"))
        assertEquals("Café ☕", NoteLinks.titleOf("writa-note:" + "Caf%C3%A9%20%E2%98%95"))
        assertNull(NoteLinks.titleOf("https://example.com"))
        assertNull(NoteLinks.titleOf("writa-note:%E"))
    }

    @Test
    fun plainTextShowsTheTitles() {
        assertEquals("See Groceries and Lisbon", NoteLinks.plain("See [[Groceries]] and [[ Lisbon ]]"))
    }
}

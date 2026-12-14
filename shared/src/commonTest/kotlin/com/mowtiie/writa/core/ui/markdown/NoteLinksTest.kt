package com.mowtiie.writa.core.ui.markdown

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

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
        for (content in listOf("[[]]", "[[ ]]", "[[|b]]", "[[a\nb]]", "[[a]b]]", "![[photo.PNG]]", "plain [text]")) {
            assertSame(content, NoteLinks.prepare(content), content)
        }
    }

    @Test
    fun shownTextAndEmbedsKeepEveryOffsetAfterThem() {
        for (link in listOf(
            "[[a|b]]",
            "[[Trip plan|the trip]]",
            "[[ a | b ]]",
            "![[Trip]]",
            "![[Trip|it]]",
            "[[a\\|b]]",
        )) {
            val content = "$link - [ ] milk"

            val body = NoteLinks.prepare(content).substringBefore("\n\n")

            assertEquals(content.length, body.length, link)
            assertEquals(content.indexOf("[ ]"), body.indexOf("[ ]"), link)
        }
        assertEquals(
            "[the trip][Trip plan]\n\n[Trip plan]: writa-note:Trip%20plan\n",
            NoteLinks.prepare("[[Trip plan|the trip]]").trimStart('\u200B'),
        )
    }

    @Test
    fun aHeadingIsPartOfTheTargetAndShownTextIsNot() {
        assertEquals(listOf("Trip#Day 1", "Trip"), NoteLinks.titles("[[Trip#Day 1|first]] ![[Trip]]"))
        assertEquals(
            "See first and Trip#Day 2 and Trip",
            NoteLinks.plain("See [[Trip#Day 1|first]] and [[Trip#Day 2]] and ![[Trip]]"),
        )
    }

    @Test
    fun aNoteIsLinkedToByItsTitleOrAHeadingInIt() {
        assertTrue(NoteLinks.linksTo("[[trip|x]]", "Trip"))
        assertTrue(NoteLinks.linksTo("![[Trip#Day 1]]", "Trip"))
        assertTrue(NoteLinks.linksTo("[[C# notes]]", "C# notes"))
        assertFalse(NoteLinks.linksTo("[[Trips]] [[x|Trip]] `[[Trip]]`", "Trip"))
    }

    @Test
    fun renamingKeepsTheHeadingAndTheShownText() {
        assertEquals(
            "[[New|x]] ![[New#Day 1]] | [[New#d\\|y]] | [[Old things]]",
            NoteLinks.renameIn("[[Old|x]] ![[old#Day 1]] | [[Old#d\\|y]] | [[Old things]]", "Old", "New"),
        )
        // A title that cannot be written in a link leaves the links with the old one.
        assertNull(NoteLinks.renameIn("[[Old]]", "Old", "a|b"))
    }

    @Test
    fun completingBeforeShownTextOrAHeadingKeepsThem() {
        for (rest in listOf("|shown]]", "#Day 1]]")) {
            val typed = "[[Pa$rest"
            val edit = NoteLinks.complete(typed, NoteLinks.queryAt(typed, 4)!!, 4, "Packing")

            assertEquals("[[Packing$rest", typed.replaceRange(edit.start, edit.end, edit.replacement))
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

    @Test
    fun aLinkBeingTypedIsFoundBeforeTheCursor() {
        val text = "See [[Pack"
        assertEquals(LinkQuery(4, "Pack"), NoteLinks.queryAt(text, text.length))
        assertEquals(LinkQuery(4, ""), NoteLinks.queryAt("See [[", 6))
        assertEquals(LinkQuery(0, "Trip p"), NoteLinks.queryAt("[[Trip plan]]", 8))
    }

    @Test
    fun noLinkIsBeingTypedOutsideOneOrPastItsEnd() {
        assertNull(NoteLinks.queryAt("See [Pack", 9))
        assertNull(NoteLinks.queryAt("[[Done]] and", 12))
        assertNull(NoteLinks.queryAt("[[a|b", 5))
        assertNull(NoteLinks.queryAt("[[line\nnext", 11))
        assertNull(NoteLinks.queryAt("plain", 3))
    }

    @Test
    fun suggestionsStartWithWhatWasTypedThenContainIt() {
        val titles = listOf("Groceries", "Packing list", "Trip packing", "packing list", "Budget")
        assertEquals(listOf("Packing list", "Trip packing"), NoteLinks.suggest(titles, "pack"))
        assertEquals(listOf("Groceries", "Packing list"), NoteLinks.suggest(titles, "", limit = 2))
        assertEquals(emptyList(), NoteLinks.suggest(titles, "zebra"))
    }

    @Test
    fun completingWritesTheWholeLinkAndPutsTheCursorAfterIt() {
        val typed = "See [[Pa now"
        val query = NoteLinks.queryAt(typed, 8)!!
        val edit = NoteLinks.complete(typed, query, 8, "Packing list")
        assertEquals("See [[Packing list]] now", typed.replaceRange(edit.start, edit.end, edit.replacement))
        assertEquals(20, edit.selectionStart)

        // A ]] typed already is taken in, not doubled.
        val closed = "[[Pa]]"
        val edit2 = NoteLinks.complete(closed, NoteLinks.queryAt(closed, 4)!!, 4, "Packing list")
        assertEquals("[[Packing list]]", closed.replaceRange(edit2.start, edit2.end, edit2.replacement))
    }

    @Test
    fun renamingPointsEveryLinkToTheNewTitleWhateverItsCase() {
        assertEquals(
            "See [[Packing]] and [[Packing]], not [[Trip]]",
            NoteLinks.renameIn("See [[Packing list]] and [[ packing LIST ]], not [[Trip]]", "Packing list", "Packing"),
        )
    }

    @Test
    fun renamingLeavesCodeAndOtherTextAlone() {
        assertNull(NoteLinks.renameIn("No links to it: [[Trip]] Packing list", "Packing list", "Packing"))
        assertEquals(
            "`[[Packing list]]` then [[Packing]]",
            NoteLinks.renameIn("`[[Packing list]]` then [[Packing list]]", "Packing list", "Packing"),
        )
    }
}

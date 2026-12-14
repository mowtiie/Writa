package com.mowtiie.writa.core.ui.markdown

import com.mikepenz.markdown.model.MarkdownAlertType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** The rules behind what other apps write: front matter, HTML, footnotes, callouts and code. */
class OtherAppsMarkdownTest {
    @Test
    fun frontMatterIsTheBlockOfPropertiesAtTheTop() {
        val note = "---\ntitle: A\ntags:\n  - b\n---\nText"

        assertEquals(note.length - 4, FrontMatter.length(note))
        assertEquals("title: A\ntags:\n  - b", FrontMatter.properties(note))
        assertEquals(12, FrontMatter.length("---\na: b\n---"))
    }

    @Test
    fun aNoteThatStartsWithARuleHasNoFrontMatter() {
        for (note in listOf(
            "---\nText\n---\n",
            "---\n\n---\n",
            "---\na: b",
            "Text\n---\na: b\n---",
            "--- \n- x\n---",
        )) {
            assertEquals(0, FrontMatter.length(note), note)
        }
    }

    @Test
    fun onlyKnownTagsStyle() {
        assertEquals(HtmlSubset.Style.Superscript, HtmlSubset.styleOf(HtmlSubset.tagOf("<SUP>")!!.name))
        assertTrue(HtmlSubset.tagOf("</mark>")!!.closing)
        assertEquals("br", HtmlSubset.tagOf("<br/>")?.name)
        assertNull(HtmlSubset.styleOf("span"))
        assertNull(HtmlSubset.tagOf("<!-- x -->"))
    }

    @Test
    fun aBlockOfHtmlShowsItsSummaryAndKeepsUnknownTagsAsText() {
        assertEquals(
            HtmlSubset.Block("More", "Hidden\nlines <span>here</span>"),
            HtmlSubset.block("<details>\n<summary>More</summary>\nHidden<br>lines <span>here</span>\n</details>"),
        )
        assertNull(HtmlSubset.block("<!-- a comment\nover lines -->"))
        assertNull(HtmlSubset.block("</details>"))
    }

    @Test
    fun footnotesAreNumberedAsTheyAreFirstReferredTo() {
        val note = "[^b]: first written\n\nOne[^a] two[^b] again[^a]."

        assertEquals(mapOf("a" to 1, "b" to 2), Footnotes.numbers(note))
        assertEquals("a", Footnotes.labelOf("[^a]"))
        assertNull(Footnotes.labelOf("[a]"))
    }

    @Test
    fun aDefinitionsColonIsHiddenSoItStaysText() {
        val note = "x[^1]\n\n[^1]: https://example.com\n\n`[^2]: in code`\n"

        val prepared = Footnotes.prepare(note)

        assertEquals(note.length, prepared.length)
        assertEquals("x[^1]\n\n[^1]​ https://example.com\n\n`[^2]: in code`\n", prepared)
        assertSame("No notes: here", Footnotes.prepare("No notes: here"))
    }

    @Test
    fun definitionsAreTheLinesOfTheirParagraph() {
        val paragraph = "[^1]: One\nstill one\n[^two]: Two"

        val found = Footnotes.definitions(paragraph, 0, paragraph.length)

        assertEquals(listOf("1", "two"), found.map { it.label })
        assertEquals(listOf(" One\nstill one\n", " Two"), found.map { paragraph.substring(it.text) })
        assertTrue(Footnotes.definitions("Text[^1]: no", 0, 12).isEmpty())
    }

    @Test
    fun calloutsAreShownAsTheNearestAlert() {
        assertEquals(Callouts.Head(MarkdownAlertType.NOTE, "With a title"), Callouts.headOf("[!info] With a title"))
        assertEquals(Callouts.Head(MarkdownAlertType.CAUTION, "Bug"), Callouts.headOf("[!bug]-"))
        assertEquals(MarkdownAlertType.NOTE, Callouts.headOf("[!mine]+ x")?.type)
        assertNull(Callouts.headOf("[link] text"))
    }

    @Test
    fun aCardShowsNoneOfTheSyntax() {
        val note = "---\ntitle: A\n---\n> [!info] Heads up\n> Read<br>this\n"

        assertEquals("Heads up\nRead\nthis", MarkdownPlain.snippet(note))
    }

    private fun words(
        language: String,
        code: String,
    ): List<Pair<CodeTokens.Kind, String>> =
        CodeTokens.of(language)!!.tokens(code).map { it.kind to code.substring(it.start, it.end) }

    @Test
    fun codeIsColouredByWhatStartsFirst() {
        val word = CodeTokens.Kind.Word
        val text = CodeTokens.Kind.Text
        val number = CodeTokens.Kind.Number
        val comment = CodeTokens.Kind.Comment

        assertEquals(
            listOf(word to "\"a\"", text to "\"# //\"", word to "\"b\"", number to "-2.5"),
            words("JSON", "{\"a\": \"# //\", \"b\": -2.5}"),
        )
        assertEquals(listOf(word to "key", text to "\"v #1\"", comment to "# c"), words("yml", "key: \"v #1\" # c"))
        assertEquals(
            listOf(word to "SELECT", word to "from", text to "'it''s'", comment to "-- x"),
            words("sql", "SELECT a from 'it''s' -- x"),
        )
        assertEquals(listOf(word to "a", text to "\"b\"", word to "a"), words("html", "<a href=\"b\">don't</a>"))
        assertEquals(
            listOf(comment to "; no", word to "[s]", word to "k", number to "1"),
            words("ini", "; no\n[s]\nk=1"),
        )
        assertEquals(listOf(word to "color", number to "#fff"), words("css", "a{color: #fff}"))
        assertEquals(
            listOf(comment to "rem hi", word to "echo", number to "%PATH%"),
            words("bat", "rem hi\necho %PATH%"),
        )
        assertEquals(listOf(word to "Get-Item", number to "\$x", comment to "# y"), words("ps1", "Get-Item \$x # y"))
        assertNull(CodeTokens.of("kotlin"))
        assertNull(CodeTokens.of("unknown"))
    }
}

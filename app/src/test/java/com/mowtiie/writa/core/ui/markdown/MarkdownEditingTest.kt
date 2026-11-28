package com.mowtiie.writa.core.ui.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Text is written with the selection marked: `|` for a cursor, `«…»` for a range. */
class MarkdownEditingTest {
    private data class Marked(
        val text: String,
        val start: Int,
        val end: Int,
    )

    private fun parse(marked: String): Marked {
        val cursor = marked.indexOf('|')
        if (cursor >= 0) return Marked(marked.removeRange(cursor, cursor + 1), cursor, cursor)
        val start = marked.indexOf('«')
        val end = marked.indexOf('»') - 1
        return Marked(marked.replace("«", "").replace("»", ""), start, end)
    }

    private fun render(
        text: String,
        start: Int,
        end: Int,
    ): String =
        if (start == end) {
            text.substring(0, start) + "|" + text.substring(start)
        } else {
            text.substring(0, start) + "«" + text.substring(start, end) + "»" + text.substring(end)
        }

    private fun TextEdit.applyTo(text: String) = text.substring(0, start) + replacement + text.substring(end)

    private fun format(
        action: FormatAction,
        marked: String,
    ): String {
        val (text, start, end) = parse(marked)
        val edit = MarkdownFormatting.apply(action, text, start, end)
        return render(edit.applyTo(text), edit.selectionStart, edit.selectionEnd)
    }

    private fun enter(marked: String): String {
        val (before, cursor, _) = parse(marked)
        val text = before.substring(0, cursor) + "\n" + before.substring(cursor)
        val edit = ListContinuation.afterNewline(text, cursor) ?: return render(text, cursor + 1, cursor + 1)
        return render(edit.applyTo(text), edit.selectionStart, edit.selectionEnd)
    }

    // ---------------------------- inline ----------------------------

    @Test
    fun boldWithNothingSelectedPutsTheCursorBetweenTheMarkers() {
        assertEquals("Buy **|** milk", format(FormatAction.Bold, "Buy | milk"))
    }

    @Test
    fun boldWrapsTheSelectionAndKeepsItSelected() {
        assertEquals("Buy **«milk»** now", format(FormatAction.Bold, "Buy «milk» now"))
    }

    @Test
    fun boldOnBoldTextUnwrapsIt() {
        assertEquals("Buy «milk» now", format(FormatAction.Bold, "Buy **«milk»** now"))
    }

    @Test
    fun spacesAtTheEdgesOfTheSelectionStayOutsideTheMarkers() {
        assertEquals("Buy **«milk»** now", format(FormatAction.Bold, "Buy« milk »now"))
        assertEquals("Buy  **«milk»** now", format(FormatAction.Bold, "Buy « milk» now"))
    }

    @Test
    fun italicUsesUnderscoresSoItNeverClashesWithBold() {
        assertEquals("**_«x»_**", format(FormatAction.Italic, "**«x»**"))
        assertEquals("**«x»**", format(FormatAction.Italic, "**_«x»_**"))
        assertEquals("_|_", format(FormatAction.Italic, "|"))
    }

    @Test
    fun codeWrapsOneLineInBackticksAndSeveralInAFence() {
        assertEquals("run `«ls -la»`", format(FormatAction.Code, "run «ls -la»"))
        assertEquals("```\n«a = 1\nb = 2»\n```", format(FormatAction.Code, "«a = 1\nb = 2»"))
    }

    @Test
    fun linkPutsTheCursorWhereTheMissingPartIsTyped() {
        assertEquals("see [the docs](|)", format(FormatAction.Link, "see «the docs»"))
        assertEquals("see [|](https://example.com)", format(FormatAction.Link, "see «https://example.com»"))
        assertEquals("see [|]()", format(FormatAction.Link, "see |"))
    }

    // ---------------------------- lines ----------------------------

    @Test
    fun headingTogglesOnTheCursorsLine() {
        assertEquals("one\n# tw|o", format(FormatAction.Heading, "one\ntw|o"))
        assertEquals("one\ntw|o", format(FormatAction.Heading, "one\n# tw|o"))
        assertEquals("tw|o", format(FormatAction.Heading, "### tw|o"))
    }

    @Test
    fun aMarkerOnAnEmptyLeavesTheCursorReadyToType() {
        assertEquals("- |", format(FormatAction.BulletList, "|"))
        assertEquals("a\n- [ ] |", format(FormatAction.Checklist, "a\n|"))
    }

    @Test
    fun listActionsCoverEveryLineOfTheSelectionAndSkipBlankOnes() {
        assertEquals("- «milk\n- eggs\n\n- bread»", format(FormatAction.BulletList, "«milk\neggs\n\nbread»"))
        assertEquals("«milk\neggs»", format(FormatAction.BulletList, "- «milk\n- eggs»"))
    }

    @Test
    fun aListMarkerIsSwappedRatherThanStacked() {
        assertEquals("- [ ] mi|lk", format(FormatAction.Checklist, "- mi|lk"))
        assertEquals("- mi|lk", format(FormatAction.BulletList, "- [x] mi|lk"))
        assertEquals("- mi|lk", format(FormatAction.BulletList, "1. mi|lk"))
        assertEquals("mi|lk", format(FormatAction.Checklist, "- [x] mi|lk"))
    }

    @Test
    fun indentationIsKept() {
        assertEquals("  - [ ] ne|sted", format(FormatAction.Checklist, "  - ne|sted"))
    }

    @Test
    fun aCursorInsideAMarkerMovesPastTheNewOne() {
        assertEquals("- [ ] |milk", format(FormatAction.Checklist, "-| milk"))
    }

    @Test
    fun outOfRangeSelectionsAreClamped() {
        val edit = MarkdownFormatting.apply(FormatAction.Bold, "abc", 10, 20)

        assertEquals(TextEdit(3, 3, "****", 5), edit)
    }

    // ---------------------------- enter ----------------------------

    @Test
    fun enterInAListItemStartsTheNextOne() {
        assertEquals("- milk\n- |", enter("- milk|"))
        assertEquals("  * a\n  * |", enter("  * a|"))
        assertEquals("+ a\n+ |", enter("+ a|"))
    }

    @Test
    fun numberedItemsCountUpAndKeepTheirDelimiter() {
        assertEquals("9. a\n10. |", enter("9. a|"))
        assertEquals("1) a\n2) |", enter("1) a|"))
    }

    @Test
    fun checklistItemsContinueUnchecked() {
        assertEquals("- [x] done\n- [ ] |", enter("- [x] done|"))
    }

    @Test
    fun enterOnAnEmptyItemEndsTheList() {
        assertEquals("- milk\n|", enter("- milk\n- |"))
        assertEquals("- [ ] a\n|", enter("- [ ] a\n- [ ] |"))
    }

    @Test
    fun enterInTheMiddleOfAnItemSplitsIt() {
        assertEquals("- buy\n- | milk", enter("- buy| milk"))
    }

    @Test
    fun enterOutsideAListIsLeftAlone() {
        assertEquals("plain\n|", enter("plain|"))
        assertEquals("-not a list\n|", enter("-not a list|"))
        assertNull(ListContinuation.afterNewline("abc", 1))
    }
}

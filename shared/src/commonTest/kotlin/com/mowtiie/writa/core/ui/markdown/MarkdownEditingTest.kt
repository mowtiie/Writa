package com.mowtiie.writa.core.ui.markdown

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
    fun aCursorInsideBoldTextTakesTheBoldOff() {
        assertEquals("Buy mi|lk now", format(FormatAction.Bold, "Buy **mi|lk** now"))
        assertEquals("Buy «mi»lk now", format(FormatAction.Bold, "Buy **«mi»lk** now"))
        assertEquals("|", format(FormatAction.Bold, "**|**")) // pressed twice: back to nothing
        assertEquals("**a** b **«c»** d", format(FormatAction.Bold, "**a** b «c» d"))
        assertEquals("**a** b**|** c", format(FormatAction.Bold, "**a** b| c")) // between two pairs, not inside one
    }

    @Test
    fun aCursorInsideItalicCodeOrStrikethroughTakesItOff() {
        assertEquals("so| it", format(FormatAction.Italic, "_so|_ it"))
        assertEquals("run ls| now", format(FormatAction.Code, "run `ls|` now"))
        assertEquals("old| one", format(FormatAction.Strikethrough, "~~old|~~ one"))
    }

    @Test
    fun underscoresInsideWordsAreNoItalicMarkers() {
        assertEquals("my_long_|__name", format(FormatAction.Italic, "my_long|_name")) // adds, not takes off
        assertEquals(emptySet(), styles("my_long|_name"))
    }

    // ---------------------------- active styles ----------------------------

    private fun styles(marked: String): Set<FormatAction> {
        val (text, start, end) = parse(marked)
        return MarkdownFormatting.activeStyles(text, start, end)
    }

    @Test
    fun inlineStylesAreOnInsideTheirMarkers() {
        assertEquals(setOf(FormatAction.Bold), styles("Buy **mi|lk** now"))
        assertEquals(setOf(FormatAction.Bold), styles("Buy **«milk»** now"))
        assertEquals(setOf(FormatAction.Bold, FormatAction.Italic), styles("**_x|_**"))
        assertEquals(setOf(FormatAction.Strikethrough), styles("~~«old»~~"))
        assertEquals(setOf(FormatAction.Code), styles("run `l|s`"))
        assertEquals(emptySet(), styles("Buy |**milk**"))
        assertEquals(emptySet(), styles("Buy **milk**|"))
        assertEquals(emptySet(), styles("**a** b| **c**"))
    }

    @Test
    fun aSpanMustHoldTheWholeSelectionOnOneLine() {
        assertEquals(emptySet(), styles("**a«b** c»"))
        assertEquals(emptySet(), styles("**a«b**\n**c»d**"))
    }

    @Test
    fun lineStylesAreOnWhenEveryTouchedLineHasThem() {
        assertEquals(setOf(FormatAction.BulletList), styles("- a|"))
        assertEquals(setOf(FormatAction.NumberedList), styles("1. «a\n\n2. b»"))
        assertEquals(setOf(FormatAction.Checklist), styles("  - [x] do|ne"))
        assertEquals(setOf(FormatAction.Quote), styles("> said|"))
        assertEquals(emptySet(), styles("«- a\nb»"))
        assertEquals(setOf(FormatAction.BulletList, FormatAction.Bold), styles("- **a|**"))
    }

    // ---------------------------- text style ----------------------------

    private fun heading(
        level: Int,
        marked: String,
    ): String {
        val (text, start, end) = parse(marked)
        val edit = MarkdownFormatting.setHeading(text, start, end, level)
        return render(edit.applyTo(text), edit.selectionStart, edit.selectionEnd)
    }

    @Test
    fun aTextStyleSetsTheLevelWhateverItWas() {
        assertEquals("## Shop|ping", heading(2, "Shop|ping"))
        assertEquals("## Shop|ping", heading(2, "# Shop|ping"))
        assertEquals("# Shop|ping", heading(1, "##### Shop|ping"))
        assertEquals("Shop|ping", heading(0, "### Shop|ping"))
        assertEquals("Shop|ping", heading(0, "Shop|ping"))
    }

    @Test
    fun aTextStyleCoversEveryTouchedLineAndSkipsBlankOnes() {
        assertEquals("### «a\n\n### b»", heading(3, "«a\n\n## b»"))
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
    fun strikethroughWrapsInTildesAndUnwrapsAgain() {
        assertEquals("Buy ~~«milk»~~ now", format(FormatAction.Strikethrough, "Buy «milk» now"))
        assertEquals("Buy «milk» now", format(FormatAction.Strikethrough, "Buy ~~«milk»~~ now"))
        assertEquals("~~|~~", format(FormatAction.Strikethrough, "|"))
        assertEquals("**~~«x»~~**", format(FormatAction.Strikethrough, "**«x»**"))
    }

    @Test
    fun codeWrapsOneLineInBackticksAndSeveralInAFence() {
        assertEquals("run `«ls -la»`", format(FormatAction.Code, "run «ls -la»"))
        assertEquals("```\n«a = 1\nb = 2»\n```", format(FormatAction.Code, "«a = 1\nb = 2»"))
    }

    @Test
    fun aTableGoesAfterTheLineSetApartWithItsFirstCellSelected() {
        // Lined up, as every table Writa writes.
        val table = "| «Column 1» | Column 2 |\n| -------- | -------- |\n|          |          |"
        assertEquals(table, format(FormatAction.Table, "|"))
        assertEquals("Costs\n\n$table", format(FormatAction.Table, "Co|sts"))
        // A line straight after a table would become a row of it.
        assertEquals("Costs\n\n$table\n\nNext", format(FormatAction.Table, "Costs|\nNext"))
        assertEquals("Costs\n\n$table\n\nNext", format(FormatAction.Table, "Costs|\n\nNext"))
        assertEquals("Costs\n\n$table", format(FormatAction.Table, "Costs\n\n|"))
    }

    @Test
    fun linkPutsTheCursorWhereTheMissingPartIsTyped() {
        assertEquals("see [the docs](|)", format(FormatAction.Link, "see «the docs»"))
        assertEquals("see [|](https://example.com)", format(FormatAction.Link, "see «https://example.com»"))
        assertEquals("see [|]()", format(FormatAction.Link, "see |"))
    }

    // ---------------------------- lines ----------------------------

    @Test
    fun headingCyclesThroughThreeLevelsOnTheCursorsLine() {
        assertEquals("one\n# tw|o", format(FormatAction.Heading, "one\ntw|o"))
        assertEquals("one\n## tw|o", format(FormatAction.Heading, "one\n# tw|o"))
        assertEquals("one\n### tw|o", format(FormatAction.Heading, "one\n## tw|o"))
        assertEquals("one\ntw|o", format(FormatAction.Heading, "one\n### tw|o"))
    }

    @Test
    fun deeperHeadingsTypedByHandGoBackToPlainText() {
        assertEquals("tw|o", format(FormatAction.Heading, "#### tw|o"))
        assertEquals("tw|o", format(FormatAction.Heading, "###### tw|o"))
    }

    @Test
    fun headingOnAnEmptyLineLeavesTheCursorReadyToType() {
        assertEquals("# |", format(FormatAction.Heading, "|"))
    }

    @Test
    fun headingMovesEveryTouchedLineToTheLevelAfterTheFirstOnes() {
        assertEquals("## «one\n\n## two»", format(FormatAction.Heading, "# «one\n\ntwo»"))
        assertEquals("«one\ntwo»", format(FormatAction.Heading, "### «one\n### two»"))
        assertEquals("### «one\n### two»", format(FormatAction.Heading, "## «one\n# two»"))
    }

    @Test
    fun headingKeepsTheCursorsPlaceInTheText() {
        assertEquals("## Shop|ping", format(FormatAction.Heading, "# Shop|ping"))
        assertEquals("## |Shopping", format(FormatAction.Heading, "#| Shopping"))
    }

    @Test
    fun headingLevelReadsTheCursorsLine() {
        assertEquals(0, MarkdownFormatting.headingLevel("plain", 2))
        assertEquals(2, MarkdownFormatting.headingLevel("a\n## two\nb", 5))
        assertEquals(6, MarkdownFormatting.headingLevel("###### six", 0))
        assertEquals(0, MarkdownFormatting.headingLevel("#nospace", 3))
        assertEquals(0, MarkdownFormatting.headingLevel("####### seven", 3))
        assertEquals(1, MarkdownFormatting.headingLevel("# end", 99))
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

    // ---------------------------- numbered list ----------------------------

    @Test
    fun numberedListCountsUpOverTheSelectedLines() {
        assertEquals("1. «milk\n2. eggs\n3. bread»", format(FormatAction.NumberedList, "«milk\neggs\nbread»"))
        assertEquals("1. |", format(FormatAction.NumberedList, "|"))
    }

    @Test
    fun numberedListSkipsBlankLinesWithoutCountingThem() {
        assertEquals("1. «milk\n\n2. eggs»", format(FormatAction.NumberedList, "«milk\n\neggs»"))
    }

    @Test
    fun numberedListOnNumberedLinesRemovesTheNumbers() {
        assertEquals("«milk\neggs»", format(FormatAction.NumberedList, "1. «milk\n2. eggs»"))
        assertEquals("mi|lk", format(FormatAction.NumberedList, "7) mi|lk"))
    }

    @Test
    fun numberedListSwapsOtherListMarkers() {
        assertEquals("1. mi|lk", format(FormatAction.NumberedList, "- mi|lk"))
        assertEquals("1. mi|lk", format(FormatAction.NumberedList, "- [x] mi|lk"))
        assertEquals("- mi|lk", format(FormatAction.BulletList, "3. mi|lk"))
    }

    @Test
    fun numberedListCarriesOnFromTheItemAbove() {
        assertEquals("1. milk\n2. eggs\n3. br|ead", format(FormatAction.NumberedList, "1. milk\n2. eggs\nbr|ead"))
        assertEquals("1) milk\n2) «eggs\n3) bread»", format(FormatAction.NumberedList, "1) milk\n«eggs\nbread»"))
    }

    @Test
    fun numberedListStartsAgainBelowSomethingElse() {
        assertEquals("milk\n1. eg|gs", format(FormatAction.NumberedList, "milk\neg|gs"))
        // A nested item above doesn't continue a list one level out.
        assertEquals("1. a\n   1. b\n1. c|", format(FormatAction.NumberedList, "1. a\n   1. b\nc|"))
    }

    // ---------------------------- quote ----------------------------

    @Test
    fun quotePrefixesEveryLineAndKeepsBlankLinesInsideTheQuote() {
        assertEquals("> «one\n>\n> two»", format(FormatAction.Quote, "«one\n\ntwo»"))
        assertEquals("> |", format(FormatAction.Quote, "|"))
    }

    @Test
    fun quoteOnQuotedLinesRemovesIt() {
        assertEquals("«one\n\ntwo»", format(FormatAction.Quote, "> «one\n>\n> two»"))
        assertEquals("tw|o", format(FormatAction.Quote, ">tw|o"))
    }

    @Test
    fun quoteKeepsListMarkers() {
        assertEquals("> - «milk\n> - eggs»", format(FormatAction.Quote, "- «milk\n- eggs»"))
    }

    // ---------------------------- indent ----------------------------

    @Test
    fun indentNestsAnItemUnderTheOneAboveAtItsTextColumn() {
        assertEquals("- milk\n  - eg|gs", format(FormatAction.Indent, "- milk\n- eg|gs"))
        assertEquals("1. milk\n   1. eg|gs", format(FormatAction.Indent, "1. milk\n1. eg|gs"))
        assertEquals("10. milk\n    1. eg|gs", format(FormatAction.Indent, "10. milk\n1. eg|gs"))
        assertEquals("- [ ] milk\n  - [ ] eg|gs", format(FormatAction.Indent, "- [ ] milk\n- [ ] eg|gs"))
    }

    @Test
    fun indentLooksPastNestedItemsForTheItemAtTheSameLevel() {
        assertEquals("- a\n  - b\n  - c|", format(FormatAction.Indent, "- a\n  - b\n- c|"))
        assertEquals("- a\n  - b\n    - c|", format(FormatAction.Indent, "- a\n  - b\n  - c|"))
    }

    @Test
    fun indentWithNoItemAboveMovesTwoSpaces() {
        assertEquals("  - mi|lk", format(FormatAction.Indent, "- mi|lk"))
        assertEquals("text\n  - mi|lk", format(FormatAction.Indent, "text\n- mi|lk"))
    }

    @Test
    fun indentMovesEveryTouchedItemByTheSameAmountAndSkipsOtherLines() {
        assertEquals(
            "- a\n  - «b\n    - c\n  text»",
            format(FormatAction.Indent, "- a\n- «b\n  - c\n  text»"),
        )
    }

    @Test
    fun indentAwayFromAListDoesNothing() {
        val edit = MarkdownFormatting.apply(FormatAction.Indent, "plain text", 3, 3)

        assertEquals(TextEdit(3, 3, "", 3, 3), edit)
    }

    @Test
    fun outdentMovesBackToTheParentsColumn() {
        assertEquals("- a\n- b|", format(FormatAction.Outdent, "- a\n  - b|"))
        assertEquals("- a\n  - b\n  - c|", format(FormatAction.Outdent, "- a\n  - b\n    - c|"))
        assertEquals("- mi|lk", format(FormatAction.Outdent, "  - mi|lk"))
    }

    @Test
    fun outdentAtTheMarginDoesNothing() {
        val edit = MarkdownFormatting.apply(FormatAction.Outdent, "- milk", 2, 2)

        assertEquals(TextEdit(2, 2, "", 2, 2), edit)
    }

    @Test
    fun outdentStopsAtTheMarginForDeeperLinesToo() {
        assertEquals("- «a\n- b»", format(FormatAction.Outdent, "  - «a\n- b»"))
    }

    @Test
    fun tabsInIndentationCountAsFourColumnsAndBecomeSpacesOnMovedLines() {
        // `\t  - c` sits at column 6, under `\t- b` at column 4; only the moved line is rewritten.
        assertEquals("- a\n\t- b\n    - c|", format(FormatAction.Outdent, "- a\n\t- b\n\t  - c|"))
    }

    @Test
    fun aCursorBeforeTheMarkerMovesWithTheText() {
        assertEquals("- a\n  |- b", format(FormatAction.Indent, "- a\n|- b"))
    }

    @Test
    fun aCursorInTheIndentationStaysInIt() {
        assertEquals("- a\n  - b\n  |- c", format(FormatAction.Outdent, "- a\n  - b\n  |  - c"))
    }

    @Test
    fun canIndentAndOutdentFollowTheTouchedLines() {
        assertEquals(true, MarkdownFormatting.canIndent("- a", 1, 1))
        assertEquals(false, MarkdownFormatting.canIndent("plain", 1, 1))
        assertEquals(false, MarkdownFormatting.canOutdent("- a", 1, 1))
        assertEquals(true, MarkdownFormatting.canOutdent("- a\n  - b", 0, 9))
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

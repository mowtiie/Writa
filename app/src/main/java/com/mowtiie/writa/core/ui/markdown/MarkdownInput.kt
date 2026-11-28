package com.mowtiie.writa.core.ui.markdown

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange

/** Continues or ends a list when a single line break is typed. Pastes and other edits pass through untouched. */
object ListContinuationInput : InputTransformation {
    // `changes` is still experimental; it is the only way to tell a typed line break from a paste or a replacement.
    @OptIn(ExperimentalFoundationApi::class)
    override fun TextFieldBuffer.transformInput() {
        if (changes.changeCount != 1) return
        val inserted = changes.getRange(0)
        if (changes.getOriginalRange(0).length != 0 || inserted.length != 1) return
        if (!selection.collapsed || selection.start != inserted.end) return
        val text = asCharSequence()
        if (text[inserted.start] != '\n') return
        val edit = ListContinuation.afterNewline(text, inserted.start) ?: return
        apply(edit)
    }
}

/** Applies a formatting toolbar action to the field's text and selection, as one undoable change. */
fun TextFieldState.format(action: FormatAction) {
    val edit = MarkdownFormatting.apply(action, text, selection.start, selection.end)
    edit { apply(edit) }
}

/**
 * Flips the checkbox whose `[` is at [offset], replacing only the character between its brackets as one undoable
 * change. Does nothing when the text there is no longer a checkbox. The cursor stays where it was.
 */
fun TextFieldState.toggleTask(offset: Int) {
    val mark = TaskLists.toggledMark(text, offset) ?: return
    edit { replace(offset + 1, offset + 2, mark.toString()) }
}

private fun TextFieldBuffer.apply(edit: TextEdit) {
    replace(edit.start, edit.end, edit.replacement)
    selection = TextRange(edit.selectionStart, edit.selectionEnd)
}

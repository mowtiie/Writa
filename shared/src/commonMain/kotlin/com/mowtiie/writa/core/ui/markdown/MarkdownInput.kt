package com.mowtiie.writa.core.ui.markdown

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange

/**
 * Continues or ends a list, or adds a table row ([TableEditing.afterNewline]), when a single line break is typed; a
 * spreadsheet's cells pasted become a table ([TableTransfer.pasted]). Other edits pass through untouched.
 */
object ListContinuationInput : InputTransformation {
    // `changes` is still experimental; it is the only way to tell a typed line break from a paste or a replacement.
    @OptIn(ExperimentalFoundationApi::class)
    override fun TextFieldBuffer.transformInput() {
        if (changes.changeCount != 1) return
        val inserted = changes.getRange(0)
        if (inserted.length > 1) {
            TableTransfer.pasted(asCharSequence(), inserted.start until inserted.end)?.let { apply(it) }
            return
        }
        if (changes.getOriginalRange(0).length != 0 || inserted.length != 1) return
        if (!selection.collapsed || selection.start != inserted.end) return
        val text = asCharSequence()
        if (text[inserted.start] != '\n') return
        val edit =
            TableEditing.afterNewline(text, inserted.start)
                ?: ListContinuation.afterNewline(text, inserted.start)
                ?: return
        apply(edit)
    }
}

/**
 * Applies a formatting toolbar action to the field's text and selection, as one undoable change. An action with nothing
 * to act on (Indent away from a list) leaves the field alone, so it adds no empty step to undo.
 */
fun TextFieldState.format(action: FormatAction) {
    val edit = MarkdownFormatting.apply(action, text, selection.start, selection.end)
    if (edit.replacement.isEmpty() && edit.start == edit.end) return
    edit { apply(edit) }
}

/** Makes the selection's lines headings of [level], or plain text (0): the Text style menu. Unchanged lines add no step. */
fun TextFieldState.setHeading(level: Int) {
    val edit = MarkdownFormatting.setHeading(text, selection.start, selection.end, level)
    if (text.subSequence(edit.start, edit.end).toString() == edit.replacement) return
    edit { apply(edit) }
}

/**
 * Tab and Shift+Tab on a hardware keyboard: in a table, the next and previous cell ([TableEditing.tab]); on list items,
 * indent and outdent them. Anywhere else the keys keep their usual meaning, so keyboard users can still leave the field.
 */
fun Modifier.listIndentKeys(state: TextFieldState): Modifier =
    onPreviewKeyEvent { event ->
        if (event.key != Key.Tab || event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) {
            return@onPreviewKeyEvent false
        }
        val start = state.selection.start
        val end = state.selection.end
        if (TableEditing.isIn(state.text, start)) {
            if (event.type == KeyEventType.KeyDown) {
                TableEditing.tab(state.text, start, backwards = event.isShiftPressed)?.let { edit ->
                    state.edit { apply(edit) }
                }
            }
            return@onPreviewKeyEvent true
        }
        val action = if (event.isShiftPressed) FormatAction.Outdent else FormatAction.Indent
        val applies =
            if (action == FormatAction.Indent) {
                MarkdownFormatting.canIndent(state.text, start, end)
            } else {
                MarkdownFormatting.canOutdent(state.text, start, end)
            }
        if (!applies) return@onPreviewKeyEvent false
        // Act on the press; swallow the release too, so nothing else sees half of the key.
        if (event.type == KeyEventType.KeyDown) state.format(action)
        true
    }

/** [action] on the table at the cursor, as one undoable change; nothing outside a table, or when it can't be done. */
fun TextFieldState.tableAction(action: TableAction) {
    val edit = TableEditing.apply(action, text, selection.start) ?: return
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

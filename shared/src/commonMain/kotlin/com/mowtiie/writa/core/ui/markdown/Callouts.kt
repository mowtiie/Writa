package com.mowtiie.writa.core.ui.markdown

import com.mikepenz.markdown.model.MarkdownAlertType

/**
 * Obsidian's callouts (`> [!info] A title`, folding marks and all), which GitHub's five alerts don't cover, shown as
 * the nearest of them. Nothing folds: what a callout holds is always shown.
 */
object Callouts {
    data class Head(
        val type: MarkdownAlertType,
        val title: String,
    )

    private val head = Regex("""^\[!([A-Za-z-]+)][+-]?[ \t]*(.*)$""")

    /** The marker at the start of a quote, for places that show a note unformatted. */
    private val marker = Regex("""(?m)^([ \t]*(?:>[ \t]*)+)\[![A-Za-z-]+][+-]?[ \t]*""")

    private val types =
        mapOf(
            "note" to MarkdownAlertType.NOTE,
            "info" to MarkdownAlertType.NOTE,
            "abstract" to MarkdownAlertType.NOTE,
            "summary" to MarkdownAlertType.NOTE,
            "tldr" to MarkdownAlertType.NOTE,
            "todo" to MarkdownAlertType.NOTE,
            "example" to MarkdownAlertType.NOTE,
            "quote" to MarkdownAlertType.NOTE,
            "cite" to MarkdownAlertType.NOTE,
            "tip" to MarkdownAlertType.TIP,
            "hint" to MarkdownAlertType.TIP,
            "success" to MarkdownAlertType.TIP,
            "check" to MarkdownAlertType.TIP,
            "done" to MarkdownAlertType.TIP,
            "important" to MarkdownAlertType.IMPORTANT,
            "question" to MarkdownAlertType.IMPORTANT,
            "help" to MarkdownAlertType.IMPORTANT,
            "faq" to MarkdownAlertType.IMPORTANT,
            "warning" to MarkdownAlertType.WARNING,
            "attention" to MarkdownAlertType.WARNING,
            "caution" to MarkdownAlertType.CAUTION,
            "failure" to MarkdownAlertType.CAUTION,
            "fail" to MarkdownAlertType.CAUTION,
            "missing" to MarkdownAlertType.CAUTION,
            "danger" to MarkdownAlertType.CAUTION,
            "error" to MarkdownAlertType.CAUTION,
            "bug" to MarkdownAlertType.CAUTION,
        )

    /** What [line], a quote's first, says it is, or null when it is no callout. */
    fun headOf(line: String): Head? {
        val match = head.find(line.trim()) ?: return null
        val name = match.groupValues[1].lowercase()
        val title = match.groupValues[2].trim().ifEmpty { name.replaceFirstChar(Char::uppercase) }
        return Head(types[name] ?: MarkdownAlertType.NOTE, title)
    }

    fun withoutMarkers(content: String): String = if (content.contains("[!")) marker.replace(content, "$1") else content
}

package com.mowtiie.writa.core.ui.markdown

import androidx.compose.ui.platform.UriHandler

/**
 * Decides which links in a rendered note may be opened. Only web and mail links are allowed: `javascript:`, `file:`,
 * `content:`, `intent:` and relative links never leave the app.
 */
object SafeLinks {
    private val schemePattern = Regex("^[A-Za-z][A-Za-z0-9+.-]*$")

    fun isAllowed(uri: String): Boolean {
        // Whitespace or control characters anywhere are a sign of an attempt to hide the real scheme.
        if (uri.isEmpty() || uri.any { it.isWhitespace() || it.isISOControl() }) return false
        val colon = uri.indexOf(':')
        if (colon <= 0) return false
        val scheme = uri.substring(0, colon)
        if (!schemePattern.matches(scheme)) return false
        val rest = uri.substring(colon + 1)
        return when (scheme.lowercase()) {
            "http", "https" -> rest.startsWith("//") && rest.length > 2
            "mailto" -> rest.isNotEmpty()
            else -> false
        }
    }
}

/**
 * Opens a link only when [SafeLinks] allows it, and drops it otherwise. The check runs on the final URI the renderer
 * hands over, after reference links are resolved, so link text can't swap in a different target. A link to another
 * note ([NoteLinks]) never leaves the app: it goes to [onNoteLink] with its title.
 */
class SafeUriHandler(
    private val delegate: UriHandler,
    private val onBlocked: (String) -> Unit = {},
    private val onNoteLink: ((String) -> Unit)? = null,
) : UriHandler {
    override fun openUri(uri: String) {
        val title = NoteLinks.titleOf(uri)
        when {
            title != null -> onNoteLink?.invoke(title)
            SafeLinks.isAllowed(uri) -> delegate.openUri(uri)
            else -> onBlocked(uri)
        }
    }
}

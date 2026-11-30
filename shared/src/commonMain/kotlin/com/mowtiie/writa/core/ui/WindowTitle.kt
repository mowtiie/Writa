package com.mowtiie.writa.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * What the desktop window's title names ("Trip to Lisbon — Writa"): the last thing on show that asked, such as the
 * open note. Provided by the desktop window only; on the phone [InWindowTitle] does nothing.
 */
class WindowTitle {
    private val entries = mutableStateListOf<Entry>()

    /** The window's title: the most recent entry's text before the app's name, or the app's name alone. */
    fun text(appName: String): String =
        entries
            .lastOrNull()
            ?.text
            ?.value
            ?.takeIf { it.isNotBlank() }
            ?.let { "$it — $appName" } ?: appName

    internal class Entry {
        val text = mutableStateOf<String?>(null)
    }

    internal fun add(entry: Entry) {
        entries += entry
    }

    internal fun remove(entry: Entry) {
        entries.remove(entry)
    }
}

val LocalWindowTitle = staticCompositionLocalOf<WindowTitle?> { null }

/** Names [text] in the window's title while this is on show. */
@Composable
fun InWindowTitle(text: String?) {
    val title = LocalWindowTitle.current ?: return
    val entry = remember { WindowTitle.Entry() }
    entry.text.value = text
    DisposableEffect(title, entry) {
        title.add(entry)
        onDispose { title.remove(entry) }
    }
}

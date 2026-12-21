package com.mowtiie.writa.core.datastore

import com.mowtiie.writa.core.ui.DisplayPrefs
import com.mowtiie.writa.core.ui.theme.Contrast
import com.mowtiie.writa.feature.notebooks.NotebookSort
import com.mowtiie.writa.feature.notes.Sort
import com.mowtiie.writa.feature.tags.TagSort

enum class Theme(
    val key: String,
) {
    System("system"),
    Battery("battery"),
    Light("light"),
    Dark("dark"),
    ;

    /** Whether the app is dark, given what the system says and whether battery saver is on. */
    fun isDark(
        systemDark: Boolean,
        batterySaver: Boolean,
    ): Boolean =
        when (this) {
            System -> systemDark
            Battery -> batterySaver
            Light -> false
            Dark -> true
        }
}

data class AppSettings(
    val theme: Theme = Theme.System,
    val contrast: Contrast = Contrast.Low,
    val dynamicColor: Boolean = false,
    val screenPrivacy: Boolean = false,
    val sort: Sort = Sort.NEWEST,
    /** The Tags screen's order, kept apart from the notes'. */
    val tagSort: TagSort = TagSort.MOST_USED,
    /** The Notebooks screen's order, kept apart from the others. */
    val notebookSort: NotebookSort = NotebookSort.NAME,
    /** Format notes as Markdown. Off keeps them plain text everywhere, for people who write literal `*` and `#`. */
    val renderMarkdown: Boolean = true,
    /** The desktop's rail kept to icons in a wide window, where it would otherwise show its labels. */
    val railCollapsed: Boolean = false,
    /** The desktop's list pane width beside a note, in dp; 0 for the standard width. */
    val listPaneWidth: Int = 0,
    /** The desktop's tray icon: while on, closing the window leaves Writa running there, still syncing. */
    val keepInTray: Boolean = false,
    /** The ids of the notebooks opened in the navigation tree on this device. */
    val openNotebooks: Set<String> = emptySet(),
    /** The ids of the notebooks notes were last filed in on this device, the latest first. */
    val recentNotebooks: List<String> = emptyList(),
    /** The ids of the notebooks pinned to the top of the navigation on this device, in the order they were pinned. */
    val pinnedNotebooks: List<String> = emptyList(),
    /** How lists are shown: counts, cards and the rest. */
    val display: DisplayPrefs = DisplayPrefs(),
)

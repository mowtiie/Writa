package com.mowtiie.writa.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.mowtiie.writa.core.ui.CardDensity
import com.mowtiie.writa.core.ui.DisplayPrefs
import com.mowtiie.writa.core.ui.PreviewLines
import com.mowtiie.writa.core.ui.StartScreen
import com.mowtiie.writa.core.ui.theme.Contrast
import com.mowtiie.writa.feature.notebooks.NotebookSort
import com.mowtiie.writa.feature.notes.Sort
import com.mowtiie.writa.feature.tags.TagSort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettingsStore(
    private val dataStore: DataStore<Preferences>,
) {
    val settings: Flow<AppSettings> = dataStore.data.map(::toSettings)

    suspend fun setTheme(theme: Theme) = write { it[THEME] = theme.key }

    suspend fun setContrast(contrast: Contrast) = write { it[CONTRAST] = contrast.key }

    suspend fun setDynamicColor(enabled: Boolean) = write { it[DYNAMIC_COLOR] = enabled }

    suspend fun setScreenPrivacy(enabled: Boolean) = write { it[SCREEN_PRIVACY] = enabled }

    suspend fun setSort(sort: Sort) = write { it[SORT_MODE] = sort.name }

    suspend fun setTagSort(sort: TagSort) = write { it[TAG_SORT_MODE] = sort.name }

    suspend fun setNotebookSort(sort: NotebookSort) = write { it[NOTEBOOK_SORT_MODE] = sort.name }

    suspend fun setNotebookOpen(
        id: String,
        open: Boolean,
    ) = write {
        val opened = it[OPEN_NOTEBOOKS].orEmpty()
        it[OPEN_NOTEBOOKS] = if (open) opened + id else opened - id
    }

    /** Remembers [id] as the notebook just picked: first among the recent ones, which keep to the last few. */
    suspend fun noteRecentNotebook(id: String) =
        write {
            val before = it[RECENT_NOTEBOOKS].orEmpty().split(',').filter { recent -> recent.isNotEmpty() }
            it[RECENT_NOTEBOOKS] =
                (listOf(id) + before.filter { recent -> recent != id }).take(MAX_RECENT).joinToString(",")
        }

    /** Pins [id] to the top of the navigation (last, if it is not pinned yet), or unpins it. */
    suspend fun setNotebookPinned(
        id: String,
        pinned: Boolean,
    ) = write {
        val before = it[PINNED_NOTEBOOKS].orEmpty().split(',').filter { pin -> pin.isNotEmpty() }
        val after = if (pinned) (before.filter { pin -> pin != id } + id).takeLast(MAX_PINNED) else before - id
        it[PINNED_NOTEBOOKS] = after.joinToString(",")
    }

    suspend fun setRenderMarkdown(enabled: Boolean) = write { it[RENDER_MARKDOWN] = enabled }

    suspend fun setRailCollapsed(collapsed: Boolean) = write { it[RAIL_COLLAPSED] = collapsed }

    suspend fun setListPaneWidth(width: Int) = write { it[LIST_PANE_WIDTH] = width }

    suspend fun setKeepInTray(enabled: Boolean) = write { it[KEEP_IN_TRAY] = enabled }

    /** Stores how lists are shown. A choice that is the default is not kept, so a later default reaches it. */
    suspend fun setDisplay(display: DisplayPrefs) =
        write {
            val defaults = DisplayPrefs()

            fun <T> put(
                key: Preferences.Key<T>,
                value: T,
                default: T,
            ) {
                if (value == default) it.remove(key) else it[key] = value
            }
            put(SHOW_COUNTS, display.counts, defaults.counts)
            put(PREVIEW_LINES, display.previewLines.name, defaults.previewLines.name)
            put(CARD_DATE, display.cardDate, defaults.cardDate)
            put(CARD_META, display.cardMeta, defaults.cardMeta)
            put(SECTION_HEADINGS, display.sectionHeadings, defaults.sectionHeadings)
            put(DENSITY, display.density.name, defaults.density.name)
            put(TAG_FILTER, display.tagFilter, defaults.tagFilter)
            put(START_SCREEN, display.startScreen.name, defaults.startScreen.name)
            put(OPEN_MODE, display.openMode.name, defaults.openMode.name)
            put(LAST_MODE_WRITE, display.lastModeWrite, defaults.lastModeWrite)
            put(WORD_COUNT, display.wordCount, defaults.wordCount)
            put(TEXT_SIZE, display.textSize.name, defaults.textSize.name)
            put(NOTE_FONT, display.noteFont.name, defaults.noteFont.name)
            put(LINE_SPACING, display.lineSpacing.name, defaults.lineSpacing.name)
            put(WRITING_COLUMN, display.writingColumn.name, defaults.writingColumn.name)
            put(DEFAULT_NOTEBOOK, display.defaultNotebook.orEmpty(), defaults.defaultNotebook.orEmpty())
            put(HEADINGS_FONT, display.headingsFont.name, defaults.headingsFont.name)
            put(ACCENT, display.accent.name, defaults.accent.name)
            put(PURE_BLACK, display.pureBlack, defaults.pureBlack)
            put(CORNERS, display.corners.name, defaults.corners.name)
            put(CARD_STYLE, display.cardStyle.name, defaults.cardStyle.name)
            put(INTERFACE_SIZE, display.interfaceSize.name, defaults.interfaceSize.name)
        }

    /** Remembers whether the editor was last left in Write. */
    suspend fun setLastModeWrite(write: Boolean) = write { it[LAST_MODE_WRITE] = write }

    private inline fun <reified T : Enum<T>> Preferences.choice(
        key: Preferences.Key<String>,
        default: T,
    ): T = enumValues<T>().firstOrNull { it.name == this[key] } ?: default

    private fun toDisplay(preferences: Preferences): DisplayPrefs {
        val defaults = DisplayPrefs()
        return DisplayPrefs(
            counts = preferences[SHOW_COUNTS] ?: defaults.counts,
            previewLines =
                PreviewLines.entries.firstOrNull { it.name == preferences[PREVIEW_LINES] } ?: defaults.previewLines,
            cardDate = preferences[CARD_DATE] ?: defaults.cardDate,
            cardMeta = preferences[CARD_META] ?: defaults.cardMeta,
            sectionHeadings = preferences[SECTION_HEADINGS] ?: defaults.sectionHeadings,
            density = CardDensity.entries.firstOrNull { it.name == preferences[DENSITY] } ?: defaults.density,
            tagFilter = preferences[TAG_FILTER] ?: defaults.tagFilter,
            startScreen =
                StartScreen.entries.firstOrNull { it.name == preferences[START_SCREEN] } ?: defaults.startScreen,
            openMode = preferences.choice(OPEN_MODE, defaults.openMode),
            lastModeWrite = preferences[LAST_MODE_WRITE] ?: defaults.lastModeWrite,
            wordCount = preferences[WORD_COUNT] ?: defaults.wordCount,
            textSize = preferences.choice(TEXT_SIZE, defaults.textSize),
            noteFont = preferences.choice(NOTE_FONT, defaults.noteFont),
            lineSpacing = preferences.choice(LINE_SPACING, defaults.lineSpacing),
            writingColumn = preferences.choice(WRITING_COLUMN, defaults.writingColumn),
            defaultNotebook = preferences[DEFAULT_NOTEBOOK]?.takeIf { it.isNotEmpty() },
            headingsFont = preferences.choice(HEADINGS_FONT, defaults.headingsFont),
            accent = preferences.choice(ACCENT, defaults.accent),
            pureBlack = preferences[PURE_BLACK] ?: defaults.pureBlack,
            corners = preferences.choice(CORNERS, defaults.corners),
            cardStyle = preferences.choice(CARD_STYLE, defaults.cardStyle),
            interfaceSize = preferences.choice(INTERFACE_SIZE, defaults.interfaceSize),
        )
    }

    private suspend fun write(change: (MutablePreferences) -> Unit) {
        dataStore.edit(change)
    }

    private fun toSettings(preferences: Preferences): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            theme = Theme.entries.firstOrNull { it.key == preferences[THEME] } ?: defaults.theme,
            contrast = Contrast.entries.firstOrNull { it.key == preferences[CONTRAST] } ?: defaults.contrast,
            dynamicColor = preferences[DYNAMIC_COLOR] ?: defaults.dynamicColor,
            screenPrivacy = preferences[SCREEN_PRIVACY] ?: defaults.screenPrivacy,
            sort = Sort.entries.firstOrNull { it.name == preferences[SORT_MODE] } ?: defaults.sort,
            tagSort = TagSort.entries.firstOrNull { it.name == preferences[TAG_SORT_MODE] } ?: defaults.tagSort,
            notebookSort =
                NotebookSort.entries.firstOrNull {
                    it.name == preferences[NOTEBOOK_SORT_MODE]
                } ?: defaults.notebookSort,
            renderMarkdown = preferences[RENDER_MARKDOWN] ?: defaults.renderMarkdown,
            railCollapsed = preferences[RAIL_COLLAPSED] ?: defaults.railCollapsed,
            listPaneWidth = preferences[LIST_PANE_WIDTH] ?: defaults.listPaneWidth,
            keepInTray = preferences[KEEP_IN_TRAY] ?: defaults.keepInTray,
            openNotebooks = preferences[OPEN_NOTEBOOKS] ?: defaults.openNotebooks,
            pinnedNotebooks =
                preferences[PINNED_NOTEBOOKS]?.split(',')?.filter { it.isNotEmpty() } ?: defaults.pinnedNotebooks,
            recentNotebooks =
                preferences[RECENT_NOTEBOOKS]?.split(',')?.filter { it.isNotEmpty() } ?: defaults.recentNotebooks,
            display = toDisplay(preferences),
        )
    }

    private companion object {
        val THEME = stringPreferencesKey("theme")
        val CONTRAST = stringPreferencesKey("contrast")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val SCREEN_PRIVACY = booleanPreferencesKey("screen_privacy")
        val SORT_MODE = stringPreferencesKey("sort_mode")
        val TAG_SORT_MODE = stringPreferencesKey("tag_sort_mode")
        val NOTEBOOK_SORT_MODE = stringPreferencesKey("notebook_sort_mode")
        val RENDER_MARKDOWN = booleanPreferencesKey("render_markdown")
        val RAIL_COLLAPSED = booleanPreferencesKey("rail_collapsed")
        val LIST_PANE_WIDTH = intPreferencesKey("list_pane_width")
        val KEEP_IN_TRAY = booleanPreferencesKey("keep_in_tray")
        val OPEN_NOTEBOOKS = stringSetPreferencesKey("open_notebooks")
        val RECENT_NOTEBOOKS = stringPreferencesKey("recent_notebooks")
        const val MAX_RECENT = 5
        val PINNED_NOTEBOOKS = stringPreferencesKey("pinned_notebooks")
        const val MAX_PINNED = 20
        val SHOW_COUNTS = booleanPreferencesKey("show_counts")
        val PREVIEW_LINES = stringPreferencesKey("preview_lines")
        val CARD_DATE = booleanPreferencesKey("card_date")
        val CARD_META = booleanPreferencesKey("card_meta")
        val SECTION_HEADINGS = booleanPreferencesKey("section_headings")
        val DENSITY = stringPreferencesKey("card_density")
        val TAG_FILTER = booleanPreferencesKey("tag_filter_row")
        val START_SCREEN = stringPreferencesKey("start_screen")
        val OPEN_MODE = stringPreferencesKey("editor_open_mode")
        val LAST_MODE_WRITE = booleanPreferencesKey("editor_last_mode_write")
        val WORD_COUNT = booleanPreferencesKey("word_count")
        val TEXT_SIZE = stringPreferencesKey("note_text_size")
        val NOTE_FONT = stringPreferencesKey("note_font")
        val LINE_SPACING = stringPreferencesKey("line_spacing")
        val WRITING_COLUMN = stringPreferencesKey("writing_column")
        val DEFAULT_NOTEBOOK = stringPreferencesKey("default_notebook")
        val HEADINGS_FONT = stringPreferencesKey("headings_font")
        val ACCENT = stringPreferencesKey("accent")
        val PURE_BLACK = booleanPreferencesKey("pure_black")
        val CORNERS = stringPreferencesKey("corners")
        val CARD_STYLE = stringPreferencesKey("card_style")
        val INTERFACE_SIZE = stringPreferencesKey("interface_size")
    }
}

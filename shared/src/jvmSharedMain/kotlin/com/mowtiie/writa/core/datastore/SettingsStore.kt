package com.mowtiie.writa.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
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
    }
}

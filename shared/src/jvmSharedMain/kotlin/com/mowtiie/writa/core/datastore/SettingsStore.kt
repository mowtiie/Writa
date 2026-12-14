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
import com.mowtiie.writa.feature.notes.Sort
import com.mowtiie.writa.feature.notes.Tags
import com.mowtiie.writa.feature.tags.TagSort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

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

    suspend fun setTagBranchOpen(
        tag: String,
        open: Boolean,
    ) = write {
        val branches = it[OPEN_TAG_BRANCHES].orEmpty()
        it[OPEN_TAG_BRANCHES] = if (open) branches + tagBranch(tag) else branches - tagBranch(tag)
    }

    suspend fun setTagPinned(
        tag: String,
        pinned: Boolean,
    ) = write {
        val tags = it[PINNED_TAGS].orEmpty()
        it[PINNED_TAGS] = if (pinned) tags + tagBranch(tag) else tags - tagBranch(tag)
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
            renderMarkdown = preferences[RENDER_MARKDOWN] ?: defaults.renderMarkdown,
            railCollapsed = preferences[RAIL_COLLAPSED] ?: defaults.railCollapsed,
            listPaneWidth = preferences[LIST_PANE_WIDTH] ?: defaults.listPaneWidth,
            keepInTray = preferences[KEEP_IN_TRAY] ?: defaults.keepInTray,
            openTagBranches = preferences[OPEN_TAG_BRANCHES] ?: defaults.openTagBranches,
            pinnedTags = preferences[PINNED_TAGS] ?: defaults.pinnedTags,
        )
    }

    private companion object {
        val THEME = stringPreferencesKey("theme")
        val CONTRAST = stringPreferencesKey("contrast")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val SCREEN_PRIVACY = booleanPreferencesKey("screen_privacy")
        val SORT_MODE = stringPreferencesKey("sort_mode")
        val TAG_SORT_MODE = stringPreferencesKey("tag_sort_mode")
        val RENDER_MARKDOWN = booleanPreferencesKey("render_markdown")
        val RAIL_COLLAPSED = booleanPreferencesKey("rail_collapsed")
        val LIST_PANE_WIDTH = intPreferencesKey("list_pane_width")
        val KEEP_IN_TRAY = booleanPreferencesKey("keep_in_tray")
        val OPEN_TAG_BRANCHES = stringSetPreferencesKey("open_tag_branches")
        val PINNED_TAGS = stringSetPreferencesKey("pinned_tags")
    }
}

/**
 * What the settings remember a tag by. Tag names are encrypted in the database and the settings file is not, so
 * only a hash of the name goes there.
 */
fun tagBranch(tag: String): String =
    MessageDigest
        .getInstance("SHA-256")
        .digest(Tags.key(tag).toByteArray())
        .joinToString("") { "%02x".format(it) }

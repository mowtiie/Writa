package com.mowtiie.writa.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.core.di.appViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Whether the user keeps the desktop's rail to icons in a wide window; remembered across launches. */
class RailPreferenceViewModel(
    private val settingsStore: SettingsStore,
) : ViewModel() {
    /** Null until the settings are read, so the rail does not start expanded and then jump. */
    val collapsed: StateFlow<Boolean?> =
        settingsStore.settings
            .map { it.railCollapsed }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setCollapsed(collapsed: Boolean) {
        viewModelScope.launch { settingsStore.setRailCollapsed(collapsed) }
    }
}

/** The rail's collapsed choice and how to change it. */
class RailPreference(
    val collapsed: Boolean,
    val onCollapsedChange: (Boolean) -> Unit,
)

@Composable
fun collectRailPreference(
    viewModel: RailPreferenceViewModel = appViewModel { app -> RailPreferenceViewModel(app.settingsStore) },
): RailPreference {
    val collapsed by viewModel.collapsed.collectAsStateWithLifecycle()
    return RailPreference(collapsed ?: false, viewModel::setCollapsed)
}

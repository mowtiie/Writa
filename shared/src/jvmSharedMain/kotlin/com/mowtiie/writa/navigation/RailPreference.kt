package com.mowtiie.writa.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.core.ui.ListPaneWidth
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * The desktop's layout choices, remembered across launches: whether the rail is kept to icons in a wide window, and
 * the list pane's width beside a note.
 */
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

    /** The list's width in dp, or 0 for the standard one. */
    val listPaneWidth: StateFlow<Int> =
        settingsStore.settings
            .map { it.listPaneWidth }
            .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    /** The sidebar's width in dp, or 0 for the standard one. */
    val sidebarWidth: StateFlow<Int> =
        settingsStore.settings
            .map { it.sidebarWidth }
            .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun setSidebarWidth(width: Dp?) {
        viewModelScope.launch { settingsStore.setSidebarWidth(width?.value?.roundToInt() ?: 0) }
    }

    fun setListPaneWidth(width: Dp?) {
        viewModelScope.launch { settingsStore.setListPaneWidth(width?.value?.roundToInt() ?: 0) }
    }
}

/** The rail's collapsed choice, the list's width, and how to change them. */
class RailPreference(
    val collapsed: Boolean,
    val onCollapsedChange: (Boolean) -> Unit,
    val listPaneWidth: ListPaneWidth,
    /** The sidebar's width as the user set it, or null for the standard one. */
    val sidebarWidth: Dp? = null,
    val onSidebarWidthChange: (Dp?) -> Unit = {},
)

@Composable
fun collectRailPreference(
    viewModel: RailPreferenceViewModel = appViewModel { app -> RailPreferenceViewModel(app.settingsStore) },
): RailPreference {
    val collapsed by viewModel.collapsed.collectAsStateWithLifecycle()
    val width by viewModel.listPaneWidth.collectAsStateWithLifecycle()
    val listPaneWidth =
        remember(width, viewModel) {
            ListPaneWidth(width = width.takeIf { it > 0 }?.dp, onChange = viewModel::setListPaneWidth)
        }
    val sidebar by viewModel.sidebarWidth.collectAsStateWithLifecycle()
    return RailPreference(
        collapsed ?: false,
        viewModel::setCollapsed,
        listPaneWidth,
        sidebar.takeIf { it > 0 }?.dp,
        viewModel::setSidebarWidth,
    )
}

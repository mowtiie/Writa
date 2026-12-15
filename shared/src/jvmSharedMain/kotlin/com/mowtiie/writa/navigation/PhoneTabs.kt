package com.mowtiie.writa.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.drawer_notes
import com.mowtiie.writa.shared.generated.resources.drawer_tags
import com.mowtiie.writa.shared.generated.resources.ic_folder
import com.mowtiie.writa.shared.generated.resources.ic_folder_filled
import com.mowtiie.writa.shared.generated.resources.ic_label
import com.mowtiie.writa.shared.generated.resources.ic_label_filled
import com.mowtiie.writa.shared.generated.resources.ic_notes
import com.mowtiie.writa.shared.generated.resources.ic_notes_filled
import com.mowtiie.writa.shared.generated.resources.notebooks_title
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The phone's bottom tabs. Archive, Trash and Settings are not tabs: Notes has them in its ⋮ menu, and the Notebooks
 * tab ends with them.
 */
internal enum class PhoneTab(
    val label: StringResource,
    val icon: DrawableResource,
    /** The filled icon of the tab showing. */
    val selectedIcon: DrawableResource,
) {
    Notes(Res.string.drawer_notes, Res.drawable.ic_notes, Res.drawable.ic_notes_filled),
    Notebooks(Res.string.notebooks_title, Res.drawable.ic_folder, Res.drawable.ic_folder_filled),
    Tags(Res.string.drawer_tags, Res.drawable.ic_label, Res.drawable.ic_label_filled),
}

/**
 * The screens with the bottom tabs under them while [selected] is a tab (null on any other screen, which fills the
 * window). The screens stay in one place whether the tabs show or not, so they keep their state.
 */
@Composable
internal fun PhoneShell(
    selected: PhoneTab?,
    onSelect: (PhoneTab) -> Unit,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        // The bar takes the system bar's room, so the screens above it do not keep it too.
        val screens =
            if (selected !=
                null
            ) {
                Modifier.consumeWindowInsets(NavigationBarDefaults.windowInsets)
            } else {
                Modifier
            }
        Box(Modifier.weight(1f).then(screens)) { content() }
        if (selected != null) {
            NavigationBar {
                for (tab in PhoneTab.entries) {
                    NavigationBarItem(
                        selected = tab == selected,
                        onClick = { onSelect(tab) },
                        icon = {
                            Icon(
                                painterResource(if (tab == selected) tab.selectedIcon else tab.icon),
                                contentDescription = null,
                            )
                        },
                        label = { Text(stringResource(tab.label)) },
                    )
                }
            }
        }
    }
}

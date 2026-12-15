package com.mowtiie.writa.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.mowtiie.writa.core.ui.DrawerButton
import com.mowtiie.writa.core.ui.ListPaneWidth
import com.mowtiie.writa.feature.notebooks.Notebook
import com.mowtiie.writa.feature.notebooks.NotebookTree
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.drawer_archive
import com.mowtiie.writa.shared.generated.resources.drawer_open
import com.mowtiie.writa.shared.generated.resources.drawer_settings
import com.mowtiie.writa.shared.generated.resources.editor_title_new
import com.mowtiie.writa.shared.generated.resources.notebooks_title
import com.mowtiie.writa.shared.generated.resources.rail_collapse
import com.mowtiie.writa.text
import org.junit.Rule
import org.junit.Test

/** The sidebar on an Android window of 840dp or more: the desktop's, minus the mouse's drag. */
class SidebarShellTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val all = listOf(Notebook("work", "Work", null, "t", null), Notebook("home", "Home", null, "t", null))

    private fun show() {
        val counts = mapOf("work" to 2)
        val state =
            NotebookNavState(
                rows = NotebookTree.flatten(all, emptySet(), counts),
                all = all,
                counts = counts,
                pinned = listOf("home"),
            )
        rule.setContent {
            // The emulator's 720px at 0.8 is 900dp: wide enough for the sidebar to stay beside the screens.
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(0.8f, density.fontScale)) {
                WritaNavHost(
                    authState = AuthState.SignedIn,
                    shell = NavigationShell.Sidebar,
                    notebooks = { state },
                    syncCard = { SyncCardState(null, onSync = {}) },
                    layout = {
                        var hidden by remember { mutableStateOf(false) }
                        RailPreference(hidden, { hidden = it }, ListPaneWidth(null) {})
                    },
                    notes = { navigation ->
                        Column {
                            DrawerButton(navigation.onOpenDrawer)
                            Text("the notes", Modifier.testTag("notes"))
                        }
                    },
                    editor = { Text("the editor", Modifier.testTag("editor")) },
                )
            }
        }
    }

    @Test
    fun theSidebarStaysBesideTheScreensWithPlacesPinnedAndNotebooks() {
        show()

        rule.onNodeWithText(text(Res.string.drawer_archive)).assertIsDisplayed()
        rule.onNodeWithText(text(Res.string.drawer_settings)).assertIsDisplayed()
        rule.onNodeWithText(text(Res.string.notebooks_title)).assertIsDisplayed()
        rule.onNodeWithText("Work").assertIsDisplayed()
        // Pinned above the tree, and in it.
        rule.onAllNodesWithText("Home").assertCountEquals(2)
        // Beside the screens: no menu button to open it, and the screen shows.
        rule.onAllNodesWithContentDescription(text(Res.string.drawer_open)).assertCountEquals(0)
        rule.onNodeWithTag("notes").assertIsDisplayed()
    }

    @Test
    fun newNoteInTheSidebarOpensTheEditor() {
        show()

        rule.onNodeWithText(text(Res.string.editor_title_new)).performClick()

        rule.onNodeWithTag("editor").assertIsDisplayed()
    }

    @Test
    fun hidingTheSidebarLeavesAMenuButtonThatOpensItOverTheScreen() {
        show()

        rule.onNodeWithContentDescription(text(Res.string.rail_collapse)).performClick()
        rule.onAllNodesWithText(text(Res.string.drawer_archive)).assertCountEquals(0)

        rule.onNodeWithContentDescription(text(Res.string.drawer_open)).performClick()
        rule.onNodeWithText(text(Res.string.drawer_archive)).assertIsDisplayed()
    }
}

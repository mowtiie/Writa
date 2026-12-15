package com.mowtiie.writa.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.mowtiie.writa.core.ui.DrawerButton
import com.mowtiie.writa.feature.notebooks.Notebook
import com.mowtiie.writa.feature.notebooks.NotebookTree
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.drawer_archive
import com.mowtiie.writa.shared.generated.resources.drawer_notes
import com.mowtiie.writa.shared.generated.resources.drawer_open
import com.mowtiie.writa.shared.generated.resources.drawer_tags
import com.mowtiie.writa.shared.generated.resources.navigate_up
import com.mowtiie.writa.shared.generated.resources.notebook_search
import com.mowtiie.writa.shared.generated.resources.notebooks_all_notes
import com.mowtiie.writa.shared.generated.resources.notebooks_title
import com.mowtiie.writa.text
import org.junit.Rule
import org.junit.Test

/** The phone's bottom tabs: Notes, Notebooks and Tags, the Notebooks tab's list, and the screens that are not tabs. */
class PhoneTabsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val work = Notebook("work", "Work", null, "t", null)
    private val clients = Notebook("clients", "Clients", "work", "t", null)
    private val home = Notebook("home", "Home", null, "t", null)
    private val all = listOf(work, clients, home)

    private fun show(pinned: List<String> = emptyList()) {
        val counts = mapOf("work" to 1, "clients" to 2)
        val state =
            NotebookNavState(
                rows = NotebookTree.flatten(all, emptySet(), counts),
                all = all,
                counts = counts,
                pinned = pinned,
            )
        rule.setContent {
            WritaNavHost(
                authState = AuthState.SignedIn,
                shell = NavigationShell.Tabs,
                notebooks = { state },
                syncCard = { SyncCardState(null, onSync = {}) },
                notes = { Text("the notes", Modifier.testTag("notes")) },
                tags = { Text("the tags", Modifier.testTag("tags")) },
                archive = { navigation ->
                    // As the real screen: its top bar's ☰, which is ← under the tabs.
                    Column {
                        DrawerButton(navigation.onOpenDrawer)
                        Text("the archive", Modifier.testTag("archive"))
                    }
                },
            )
        }
    }

    private fun tab(label: String) =
        rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and hasText(label))

    private fun pressBack() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun theTabsAreNotesNotebooksAndTagsWithNotesFirst() {
        show()

        tab(text(Res.string.drawer_notes)).assertIsSelected().assertIsDisplayed()
        tab(text(Res.string.notebooks_title)).assertIsDisplayed()
        tab(text(Res.string.drawer_tags)).assertIsDisplayed()
        rule.onNodeWithTag("notes").assertIsDisplayed()
    }

    @Test
    fun theNotebooksTabListsAllNotesThenTheTopLevelNotebooksWithWhatIsInsideThem() {
        show()

        tab(text(Res.string.notebooks_title)).performClick()

        tab(text(Res.string.notebooks_title)).assertIsSelected()
        rule.onNodeWithText(text(Res.string.notebooks_all_notes)).assertIsDisplayed()
        rule.onNodeWithText("Work").assertIsDisplayed()
        rule.onNodeWithText("Home").assertIsDisplayed()
        // Inside Work, so not a row of its own; Work counts its note and the two inside Clients.
        rule.onAllNodesWithText("Clients").assertCountEquals(0)
        rule.onNodeWithText("3 notes").assertIsDisplayed()
    }

    @Test
    fun aNotebookOpensItsViewAndBackLeadsToTheList() {
        show()
        tab(text(Res.string.notebooks_title)).performClick()

        rule.onNodeWithText("Work").performClick()
        rule.onNodeWithTag("notes").assertIsDisplayed()
        tab(text(Res.string.notebooks_title)).assertIsSelected()

        pressBack()
        rule.onNodeWithText(text(Res.string.notebooks_all_notes)).assertIsDisplayed()
    }

    @Test
    fun typingInTheSearchListsTheNotebooksFoundWithWhereTheySit() {
        show()
        tab(text(Res.string.notebooks_title)).performClick()

        rule.onNodeWithText(text(Res.string.notebook_search)).performTextInput("cli")

        rule.onNodeWithText("Clients").assertIsDisplayed()
        rule.onNodeWithText("Work").assertIsDisplayed() // the notebook it sits in, under its name
        rule.onAllNodesWithText("Home").assertCountEquals(0)
    }

    @Test
    fun aPinnedNotebookIsListedAbovetheNotebooks() {
        show(pinned = listOf("home"))
        tab(text(Res.string.notebooks_title)).performClick()

        // Once pinned, once in the notebooks.
        rule.onAllNodesWithText("Home").assertCountEquals(2)
    }

    @Test
    fun archiveOpensFromTheNotebooksTabWithoutTabsAndBackReturnsToIt() {
        show()
        tab(text(Res.string.notebooks_title)).performClick()

        rule.onNodeWithText(text(Res.string.drawer_archive)).performClick()

        rule.onNodeWithTag("archive").assertIsDisplayed()
        // Not a tab: they are gone, and the screen leads back with ←.
        rule.onAllNodesWithText(text(Res.string.drawer_tags)).assertCountEquals(0)
        rule.onNodeWithContentDescription(text(Res.string.navigate_up)).performClick()
        rule.onNodeWithText(text(Res.string.notebooks_all_notes)).assertIsDisplayed()
    }

    @Test
    fun thereIsNoMenuButtonToOpenADrawer() {
        show()

        rule.onAllNodesWithContentDescription(text(Res.string.drawer_open)).assertCountEquals(0)
    }
}

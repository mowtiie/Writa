package com.mowtiie.writa.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.platform.app.InstrumentationRegistry
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.drawer_tags
import com.mowtiie.writa.shared.generated.resources.drawer_trash
import com.mowtiie.writa.text
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * What survives the system recreating the activity or killing the process: the back stack (with the drawer item that
 * follows it), and the note id that the editor's ViewModel reads from its saved state.
 */
class NavigationRestorationTest {
    @get:Rule
    val rule = createComposeRule()

    /** Stands in for a ViewModel that, like the editor's, reads its arguments from the saved state. */
    class Probe(
        val handle: SavedStateHandle,
    ) : ViewModel()

    private fun noteIdSeenByTheEditor(route: EditorRoute): Long? {
        var seen: Long? = null
        rule.setContent {
            NavHost(rememberNavController(), startDestination = route) {
                composable<EditorRoute> { seen = viewModel<Probe>().handle.get<Long>(EditorRoute.NOTE_ID_KEY) }
            }
        }
        rule.waitForIdle()
        return seen
    }

    @Test
    fun theEditorFindsTheNoteIdItWasOpenedWith() {
        assertEquals(5L, noteIdSeenByTheEditor(EditorRoute(5)))
    }

    @Test
    fun aLongNoteIdIsKeptWhole() {
        val big = 9_007_199_254_740_993L

        assertEquals(big, noteIdSeenByTheEditor(EditorRoute(big)))
    }

    @Test
    fun aNewNoteIsOpenedWithNoNoteId() {
        val seen = noteIdSeenByTheEditor(EditorRoute())

        assertEquals(EditorRoute.NEW_NOTE, seen ?: EditorRoute.NEW_NOTE)
    }

    @Test
    fun theOpenEditorIsStillThereAfterTheActivityIsRecreatedAndGoesBackToTheNotes() {
        val tester = StateRestorationTester(rule)
        tester.setContent {
            WritaNavHost(
                syncCard = { SyncCardState(null, onSync = {}) },
                notebooks = { NotebookNavState() },
                shell = NavigationShell.Drawer,
                authState = AuthState.SignedIn,
                notes = { navigation ->
                    Column {
                        Text("notes", Modifier.testTag("notes"))
                        Button(onClick = navigation.onCreateNote, modifier = Modifier.testTag("new")) { Text("new") }
                    }
                },
                editor = { onClose ->
                    Column {
                        Text("editor", Modifier.testTag("editor"))
                        Button(onClick = onClose, modifier = Modifier.testTag("close")) { Text("close") }
                    }
                },
            )
        }
        rule.onNodeWithTag("new").performClick()
        rule.onNodeWithTag("editor").assertIsDisplayed()

        tester.emulateSavedInstanceStateRestore()

        rule.onNodeWithTag("editor").assertIsDisplayed()
        rule.onNodeWithTag("close").performClick()
        rule.onNodeWithTag("notes").assertIsDisplayed()
    }

    @Test
    fun aTagViewKeepsItsTagAfterARestore() {
        val tester = StateRestorationTester(rule)
        tester.setContent {
            WritaNavHost(
                syncCard = { SyncCardState(null, onSync = {}) },
                notebooks = { NotebookNavState() },
                shell = NavigationShell.Drawer,
                authState = AuthState.SignedIn,
                tags = { navigation ->
                    Column {
                        Button(onClick = { navigation.onOpenTag("home") }, modifier = Modifier.testTag("home")) {
                            Text("home")
                        }
                    }
                },
                notes = { navigation ->
                    val tag = viewModel<Probe>().handle.get<String>(TagRoute.TAG_KEY)
                    Column {
                        Text("showing:${tag ?: "all"}", Modifier.testTag("showing"))
                        Button(onClick = navigation.onOpenDrawer, modifier = Modifier.testTag("drawer")) {
                            Text("drawer")
                        }
                    }
                },
            )
        }
        val tags = text(Res.string.drawer_tags)
        rule.onNodeWithTag("drawer").performClick()
        rule.onNodeWithText(tags).performClick()
        rule.onNodeWithTag("home").performClick()
        rule.onNodeWithTag("showing").assertTextEquals("showing:home")

        tester.emulateSavedInstanceStateRestore()

        rule.onNodeWithTag("showing").assertTextEquals("showing:home")
        rule.onNodeWithTag("drawer").performClick()
        rule.onNodeWithText(tags).assertIsSelected()
    }

    @Test
    fun theTopLevelPlaceAndItsDrawerItemSurviveARestore() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val tester = StateRestorationTester(rule)
        tester.setContent {
            WritaNavHost(
                syncCard = { SyncCardState(null, onSync = {}) },
                notebooks = { NotebookNavState() },
                shell = NavigationShell.Drawer,
                authState = AuthState.SignedIn,
                notes = { navigation ->
                    Button(onClick = navigation.onOpenDrawer, modifier = Modifier.testTag("drawer")) { Text("drawer") }
                },
                trash = { onOpenDrawer ->
                    Column {
                        Text("trash", Modifier.testTag("trash"))
                        Button(onClick = onOpenDrawer, modifier = Modifier.testTag("drawer")) { Text("drawer") }
                    }
                },
            )
        }
        rule.onNodeWithTag("drawer").performClick()
        rule.onNodeWithText(text(Res.string.drawer_trash)).performClick()
        rule.onNodeWithTag("trash").assertIsDisplayed()

        tester.emulateSavedInstanceStateRestore()

        rule.onNodeWithTag("trash").assertIsDisplayed()
        rule.onNodeWithTag("drawer").performClick()
        rule.onNodeWithText(text(Res.string.drawer_trash)).assertIsSelected()
    }
}

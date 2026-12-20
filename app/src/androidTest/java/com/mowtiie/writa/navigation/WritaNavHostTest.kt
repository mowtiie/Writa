package com.mowtiie.writa.navigation

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.Density
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.platform.app.InstrumentationRegistry
import com.mowtiie.writa.core.ui.DrawerButton
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.drawer_archive
import com.mowtiie.writa.shared.generated.resources.drawer_notebooks
import com.mowtiie.writa.shared.generated.resources.drawer_notes
import com.mowtiie.writa.shared.generated.resources.drawer_open
import com.mowtiie.writa.shared.generated.resources.drawer_settings
import com.mowtiie.writa.shared.generated.resources.drawer_tags
import com.mowtiie.writa.shared.generated.resources.drawer_trash
import com.mowtiie.writa.shared.generated.resources.sync_card_local_phone
import com.mowtiie.writa.shared.generated.resources.sync_card_synced
import com.mowtiie.writa.text
import org.jetbrains.compose.resources.StringResource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalLayoutApi::class, ExperimentalTestApi::class)
class WritaNavHostTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private var authState by mutableStateOf<AuthState?>(null)
    private var wide by mutableStateOf(false)

    /** Stands in for the list's ViewModel, which reads the tag view's tag from its saved state. */
    class TagProbe(
        val handle: SavedStateHandle,
    ) : ViewModel()

    private var syncStatus by mutableStateOf<SyncStatus?>(SyncStatus.Synced(null))
    private var syncs = 0

    private fun show(initial: AuthState?) {
        authState = initial
        rule.setContent { AtTabletWidth { Host() } }
    }

    /** The app's navigation with stand-in screens and the drawer data these tests control. */
    @Composable
    private fun Host() {
        WritaNavHost(
            authState = authState,
            syncCard = { SyncCardState(syncStatus, onSync = { syncs++ }) },
            notebooks = { NotebookNavState() },
            login = { onBack ->
                Column {
                    Text("login", Modifier.testTag(LOGIN))
                    Button(onClick = onBack, modifier = Modifier.testTag(BACK)) { Text("back") }
                }
            },
            wide = wide,
            tags = { navigation ->
                Column {
                    Text("tags", Modifier.testTag(TAGS))
                    Button(onClick = navigation.onOpenDrawer, modifier = Modifier.testTag(OPEN_DRAWER)) {
                        Text("drawer")
                    }
                    for (tag in listOf("home", "work")) {
                        Button(onClick = { navigation.onOpenTag(tag) }, modifier = Modifier.testTag(openTag(tag))) {
                            Text("open $tag")
                        }
                    }
                }
            },
            notebooksScreen = { navigation, _ ->
                Column {
                    Text("notebooks", Modifier.testTag(NOTEBOOKS))
                    Button(onClick = navigation.onOpenDrawer, modifier = Modifier.testTag(OPEN_DRAWER)) {
                        Text("drawer")
                    }
                    for (notebook in listOf("work", "home")) {
                        Button(
                            onClick = { navigation.onOpenNotebook(notebook) },
                            modifier = Modifier.testTag(openNotebook(notebook)),
                        ) { Text("open $notebook") }
                    }
                }
            },
            notes = { navigation ->
                val handle = viewModel<TagProbe>().handle
                val tag = handle.get<String>(TagRoute.TAG_KEY)
                val notebook = handle.get<String>(NotebookRoute.NOTEBOOK_KEY)
                FlowRow {
                    Text("notes", Modifier.testTag(NOTES))
                    Text("showing:${tag ?: notebook?.let { "nb:$it" } ?: "all"}", Modifier.testTag(SHOWING))
                    Button(
                        onClick = navigation.onOpenDrawer,
                        modifier = Modifier.testTag(OPEN_DRAWER),
                    ) { Text("drawer") }
                    Button(onClick = navigation.onBack, modifier = Modifier.testTag(UP)) { Text("up") }
                    Button(onClick = navigation.onCreateNote, modifier = Modifier.testTag(NEW_NOTE)) {
                        Text("new")
                    }
                    Button(
                        onClick = { navigation.onOpenNote(OPENED_ID) },
                        modifier = Modifier.testTag(OPEN_NOTE),
                    ) { Text("open") }
                }
            },
            archive = { navigation ->
                Column {
                    Text("archive", Modifier.testTag(ARCHIVE))
                    Button(onClick = { navigation.onOpenNote(OPENED_ID) }, modifier = Modifier.testTag(OPEN_NOTE)) {
                        Text("open")
                    }
                    Button(
                        onClick = navigation.onOpenDrawer,
                        modifier = Modifier.testTag(OPEN_DRAWER),
                    ) { Text("drawer") }
                }
            },
            settings = { navigation ->
                Column {
                    Text("settings", Modifier.testTag(SETTINGS))
                    Button(onClick = navigation.onOpenDrawer, modifier = Modifier.testTag(OPEN_DRAWER)) {
                        Text("drawer")
                    }
                    Button(onClick = navigation.onSignIn, modifier = Modifier.testTag(SIGN_IN)) { Text("sign in") }
                    if (navigation.setupRequested) {
                        Button(
                            onClick = navigation.onSetupRequestHandled,
                            modifier = Modifier.testTag(SETUP_REQUESTED),
                        ) { Text("setup requested") }
                    }
                }
            },
            trash = { onOpenDrawer ->
                Column {
                    Text("trash", Modifier.testTag(TRASH))
                    Button(onClick = onOpenDrawer, modifier = Modifier.testTag(OPEN_DRAWER)) { Text("drawer") }
                }
            },
            editor = { onClose ->
                val startTag = viewModel<TagProbe>().handle.get<String>(EditorRoute.TAG_KEY)
                Column {
                    Text("editor", Modifier.testTag(EDITOR))
                    Text("starts:${startTag ?: "untagged"}", Modifier.testTag(STARTS_WITH))
                    Button(onClick = onClose, modifier = Modifier.testTag(CLOSE_EDITOR)) { Text("close") }
                }
            },
        )
    }

    /**
     * Draws at a density that makes this phone's window 720dp wide, so with [wide] on the screen beside the drawer has
     * the room a tablet would give it. Squeezed into a phone's 411dp, the closed modal drawer is measured in the narrow
     * strip that is left and lands in the wrong place once the permanent drawer goes.
     */
    @Composable
    private fun AtTabletWidth(content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(1f, density.fontScale), content = content)
    }

    private fun change(state: AuthState) {
        rule.runOnUiThread { authState = state }
        rule.waitForIdle()
    }

    private fun assertOnly(tag: String) {
        for (other in listOf(
            LOGIN,
            NOTES,
            NOTEBOOKS,
            EDITOR,
            ARCHIVE,
            TRASH,
            SETTINGS,
        ) - tag) {
            rule.onAllNodesWithTag(other).assertCountEquals(0)
        }
        rule.onNodeWithTag(tag).assertIsDisplayed()
    }

    @Test
    fun withoutAServerTheAppStartsOnTheNotes() {
        show(AuthState.NotConfigured)

        assertOnly(NOTES)
    }

    @Test
    fun signedOutTheAppStartsOnTheNotes() {
        show(AuthState.SignedOut)

        assertOnly(NOTES)
    }

    @Test
    fun signedInTheAppStartsOnTheNotes() {
        show(AuthState.SignedIn)

        assertOnly(NOTES)
    }

    @Test
    fun nothingIsDrawnUntilTheStateIsKnown() {
        show(null)

        for (tag in listOf(
            LOGIN,
            NOTES,
            EDITOR,
            ARCHIVE,
            TRASH,
        )) {
            rule.onAllNodesWithTag(tag).assertCountEquals(0)
        }
    }

    @Test
    fun theNotesAppearOnceTheStateIsKnown() {
        show(null)

        change(AuthState.NotConfigured)

        assertOnly(NOTES)
    }

    private fun openSettings() {
        goTo(Res.string.drawer_settings)
        assertOnly(SETTINGS)
    }

    /** Opens the drawer from the screen showing and picks [label] in it. */
    private fun goTo(label: StringResource) {
        rule.onNodeWithTag(OPEN_DRAWER).performClick()
        rule.onNodeWithText(text(label)).performClick()
        rule.waitForIdle()
    }

    private fun pressBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun assertDrawerOpen(open: Boolean) {
        val item = rule.onNodeWithText(text(Res.string.drawer_settings))
        if (open) item.assertIsDisplayed() else item.assertIsNotDisplayed()
    }

    @Test
    fun backFromSigningInReturnsToTheSettings() {
        show(AuthState.SignedOut)
        openSettings()
        rule.onNodeWithTag(SIGN_IN).performClick()

        rule.onNodeWithTag(BACK).performClick()

        assertOnly(SETTINGS)
        rule.onAllNodesWithTag(SETUP_REQUESTED).assertCountEquals(0)
    }

    @Test
    fun signingInFromTheSettingsReturnsToThem() {
        show(AuthState.SignedOut)
        openSettings()

        rule.onNodeWithTag(SIGN_IN).performClick()
        assertOnly(LOGIN)

        change(AuthState.SignedIn)
        assertOnly(SETTINGS)
    }

    @Test
    fun changingTheServerWhileSigningInReturnsToTheSettingsAndAsksForTheSetupOnce() {
        show(AuthState.SignedOut)
        openSettings()
        rule.onNodeWithTag(SIGN_IN).performClick()

        change(AuthState.NotConfigured)

        assertOnly(SETTINGS)
        rule.onNodeWithTag(SETUP_REQUESTED).performClick()
        rule.onAllNodesWithTag(SETUP_REQUESTED).assertCountEquals(0)
    }

    @Test
    fun signingInOrOutWhileOnTheNotesStaysOnThem() {
        show(AuthState.SignedIn)

        for (state in listOf(AuthState.SignedOut, AuthState.NotConfigured, AuthState.SignedIn)) {
            change(state)
            assertOnly(NOTES)
        }
    }

    @Test
    fun creatingANoteOpensTheEditorAndClosingItReturnsToTheNotes() {
        show(AuthState.SignedIn)

        rule.onNodeWithTag(NEW_NOTE).performClick()
        assertOnly(EDITOR)

        rule.onNodeWithTag(CLOSE_EDITOR).performClick()
        assertOnly(NOTES)
    }

    @Test
    fun openingANoteShowsTheEditor() {
        show(AuthState.SignedIn)

        rule.onNodeWithTag(OPEN_NOTE).performClick()

        assertOnly(EDITOR)
    }

    @Test
    fun aSessionThatEndsWhileTheEditorIsOpenLeavesItOpen() {
        show(AuthState.SignedIn)
        rule.onNodeWithTag(NEW_NOTE).performClick()

        change(AuthState.SignedOut)

        assertOnly(EDITOR)
    }

    @Test
    fun theArchiveOpensFromTheDrawerAndBackReturnsToTheNotes() {
        show(AuthState.SignedIn)

        goTo(Res.string.drawer_archive)
        assertOnly(ARCHIVE)
        assertDrawerOpen(false)

        pressBack()
        assertOnly(NOTES)
    }

    @Test
    fun aNoteOpenedFromTheArchiveShowsTheEditorAndClosingReturnsToTheArchive() {
        show(AuthState.SignedIn)
        goTo(Res.string.drawer_archive)

        rule.onNodeWithTag(OPEN_NOTE).performClick()
        assertOnly(EDITOR)

        rule.onNodeWithTag(CLOSE_EDITOR).performClick()
        assertOnly(ARCHIVE)
    }

    @Test
    fun theTrashOpensFromTheDrawerAndBackReturnsToTheNotes() {
        show(AuthState.SignedIn)

        goTo(Res.string.drawer_trash)
        assertOnly(TRASH)

        pressBack()
        assertOnly(NOTES)
    }

    @Test
    fun switchingBetweenArchiveAndTrashKeepsOnlyOneAboveTheNotes() {
        show(AuthState.SignedIn)

        goTo(Res.string.drawer_archive)
        goTo(Res.string.drawer_trash)
        goTo(Res.string.drawer_archive)
        assertOnly(ARCHIVE)

        pressBack()
        assertOnly(NOTES)
    }

    @Test
    fun notesInTheDrawerGoesBackToTheNotes() {
        show(AuthState.SignedIn)
        goTo(Res.string.drawer_trash)

        goTo(Res.string.drawer_notes)

        assertOnly(NOTES)
        pressBack()
        assertTrue(rule.activity.isFinishing)
    }

    @Test
    fun backFromTheNotesLeavesTheApp() {
        show(AuthState.SignedIn)

        pressBack()

        assertTrue(rule.activity.isFinishing)
    }

    @Test
    fun backClosesTheDrawerFirst() {
        show(AuthState.SignedIn)
        goTo(Res.string.drawer_trash)
        rule.onNodeWithTag(OPEN_DRAWER).performClick()
        assertDrawerOpen(true)

        pressBack()

        assertDrawerOpen(false)
        assertOnly(TRASH)
    }

    @Test
    fun theDrawerShowsWhereTheUserIs() {
        show(AuthState.SignedIn)
        goTo(Res.string.drawer_trash)

        rule.onNodeWithTag(OPEN_DRAWER).performClick()

        rule.onNodeWithText(text(Res.string.drawer_trash)).assertIsSelected()
        rule.onNodeWithText(text(Res.string.drawer_notes)).assertIsNotSelected()
    }

    @Test
    fun pickingThePlaceAlreadyShowingOnlyClosesTheDrawer() {
        show(AuthState.SignedIn)
        rule.onNodeWithTag(OPEN_DRAWER).performClick()

        rule.onNodeWithText(text(Res.string.drawer_notes)).performClick()
        rule.waitForIdle()

        assertDrawerOpen(false)
        assertOnly(NOTES)
    }

    @Test
    fun aSwipeDoesNotOpenTheDrawer() {
        show(AuthState.SignedIn)

        rule.onRoot().performTouchInput { swipeRight(startX = left + 2f, endX = right - 2f) }
        rule.waitForIdle()

        assertDrawerOpen(false)
    }

    @Test
    fun theDrawerCannotBeOpenedFromTheEditor() {
        show(AuthState.SignedIn)
        rule.onNodeWithTag(NEW_NOTE).performClick()

        rule.onRoot().performTouchInput { swipeRight(startX = left + 2f, endX = right - 2f) }
        rule.waitForIdle()

        assertOnly(EDITOR)
        rule.onAllNodesWithTag(OPEN_DRAWER).assertCountEquals(0)
        assertDrawerOpen(false)
    }

    @Test
    fun aSessionThatEndsInTheTrashStaysThere() {
        show(AuthState.SignedIn)
        goTo(Res.string.drawer_trash)

        change(AuthState.SignedOut)

        assertOnly(TRASH)
    }

    @Test
    fun theSettingsAreATopLevelPlaceThatBackLeavesForTheNotes() {
        show(AuthState.SignedIn)
        goTo(Res.string.drawer_archive)

        goTo(Res.string.drawer_settings)
        assertOnly(SETTINGS)
        assertDrawerOpen(false)
        rule.onNodeWithTag(OPEN_DRAWER).performClick()
        rule.onNodeWithText(text(Res.string.drawer_settings)).assertIsSelected()
        pressBack()
        assertDrawerOpen(false)

        pressBack()
        assertOnly(NOTES)
    }

    @Test
    fun aPlaceFromTheSettingsReplacesThem() {
        show(AuthState.SignedIn)
        goTo(Res.string.drawer_settings)

        goTo(Res.string.drawer_trash)
        assertOnly(TRASH)

        pressBack()
        assertOnly(NOTES)
    }

    @Test
    fun forgettingTheServerFromTheSettingsStaysInTheSettings() {
        show(AuthState.SignedIn)
        openSettings()

        change(AuthState.NotConfigured)

        assertOnly(SETTINGS)
    }

    @Test
    fun theSyncCardSitsUnderSettingsAndATapSyncs() {
        show(AuthState.SignedIn)
        rule.onNodeWithTag(OPEN_DRAWER).performClick()

        val settings = rule.onNodeWithText(text(Res.string.drawer_settings)).fetchSemanticsNode().boundsInRoot
        val card = rule.onNodeWithText(text(Res.string.sync_card_synced)).fetchSemanticsNode().boundsInRoot
        assertTrue("the card is under Settings", card.top >= settings.bottom)

        rule.onNodeWithText(text(Res.string.sync_card_synced)).performClick()
        assertEquals(1, syncs)
    }

    @Test
    fun withoutAServerTheCardSaysThePhoneAndATapOpensTheSettings() {
        syncStatus = SyncStatus.LocalOnly
        show(AuthState.NotConfigured)
        rule.onNodeWithTag(OPEN_DRAWER).performClick()

        rule.onNodeWithText(text(Res.string.sync_card_local_phone)).performClick()

        rule.waitUntil(5_000) { rule.onAllNodesWithTag(SETTINGS).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(0, syncs)
    }

    @Test
    fun settingsFollowsTheOtherPlacesAtTheTopAsInTheDesktopsRail() {
        show(AuthState.SignedIn)

        rule.onNodeWithTag(OPEN_DRAWER).performClick()

        val places =
            listOf(
                Res.string.drawer_notes,
                Res.string.drawer_notebooks,
                Res.string.drawer_tags,
                Res.string.drawer_archive,
                Res.string.drawer_trash,
            ).map { rule.onNodeWithText(text(it)).fetchSemanticsNode().boundsInRoot }
        val settings = rule.onNodeWithText(text(Res.string.drawer_settings)).fetchSemanticsNode().boundsInRoot
        val trash = places.last()
        val archive = places[3]
        assertTrue("the places are in order", places.zipWithNext().all { (a, b) -> b.top > a.top })
        // Settings is one more item in the same list: as far below Trash as Trash is below Archive.
        assertEquals(trash.top - archive.top, settings.top - trash.top, 2f)
        val card = rule.onNodeWithText(text(Res.string.sync_card_synced)).fetchSemanticsNode().boundsInRoot
        assertTrue("the sync card is at the foot, apart from Settings", card.top - settings.bottom > settings.height)
        // About is a group in the settings now, not a place of its own.
        rule.onAllNodesWithText("About").assertCountEquals(0)
    }

    @Test
    fun withAKeyboardFocusReturnsToTheMenuButtonWhenTheDrawerCloses() {
        lateinit var inputMode: InputModeManager
        rule.setContent {
            inputMode = LocalInputModeManager.current
            WritaNavHost(
                syncCard = { SyncCardState(syncStatus, onSync = { syncs++ }) },
                notebooks = { NotebookNavState() },
                authState = AuthState.SignedIn,
                notes = { DrawerButton(it.onOpenDrawer) },
            )
        }
        // Buttons only take focus from a keyboard; touch users have nothing to return to.
        rule.runOnIdle { inputMode.requestInputMode(InputMode.Keyboard) }
        val button = rule.onNodeWithContentDescription(text(Res.string.drawer_open))
        button.performClick()
        assertDrawerOpen(true)

        pressBack()

        assertDrawerOpen(false)
        button.assertIsFocused()
    }

    // ---------------------------- tags ----------------------------

    /** Opens the Tags screen from the drawer and picks [tag] on it. */
    private fun goToTag(tag: String) {
        goTo(Res.string.drawer_tags)
        rule.onNodeWithTag(openTag(tag)).performClick()
        rule.waitForIdle()
    }

    private fun assertShowing(tag: String?) {
        assertOnly(NOTES)
        rule.onNodeWithTag(SHOWING).assertTextEquals("showing:${tag ?: "all"}")
    }

    @Test
    fun theDrawerHasOneTagsItemThatOpensTheTagsScreen() {
        show(AuthState.SignedIn)

        goTo(Res.string.drawer_tags)

        assertOnly(TAGS)
        rule.onNodeWithTag(OPEN_DRAWER).performClick()
        rule.onNodeWithText(text(Res.string.drawer_tags)).assertIsSelected()
        rule.onAllNodesWithText("home").assertCountEquals(0)
    }

    @Test
    fun backFromTheTagsScreenReturnsToTheNotes() {
        show(AuthState.SignedIn)
        goTo(Res.string.drawer_archive)
        goTo(Res.string.drawer_tags)

        pressBack()

        assertShowing(null)
    }

    @Test
    fun aTagPickedOnTheTagsScreenOpensItsNotesAndBackReturnsToTheScreen() {
        show(AuthState.SignedIn)

        goToTag("home")
        assertShowing("home")

        pressBack()
        assertOnly(TAGS)
        pressBack()
        assertShowing(null)
    }

    @Test
    fun theTagViewsUpButtonReturnsToTheTagsScreen() {
        show(AuthState.SignedIn)
        goToTag("work")

        rule.onNodeWithTag(UP).performClick()
        rule.waitForIdle()

        assertOnly(TAGS)
    }

    @Test
    fun inATagViewTheDrawerShowsTagsAndPickingItReturnsToTheScreen() {
        wide = true
        show(AuthState.SignedIn)
        rule.onNodeWithText(text(Res.string.drawer_tags)).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(openTag("home")).performClick()
        rule.waitForIdle()

        rule.onNodeWithText(text(Res.string.drawer_tags)).assertIsSelected()
        rule.onNodeWithText(text(Res.string.drawer_tags)).performClick()
        rule.waitForIdle()

        assertOnly(TAGS)
        pressBack()
        assertShowing(null)
    }

    @Test
    fun anotherPlaceFromATagViewLeavesTheTagsBehind() {
        show(AuthState.SignedIn)
        goToTag("home")

        // The tag view has no ☰; the drawer is reached from a wide window or the Tags screen.
        rule.onNodeWithTag(UP).performClick()
        goTo(Res.string.drawer_trash)
        assertOnly(TRASH)

        pressBack()
        assertShowing(null)
    }

    @Test
    fun aNoteOpenedFromATagViewReturnsToIt() {
        show(AuthState.SignedIn)
        goToTag("home")

        rule.onNodeWithTag(OPEN_NOTE).performClick()
        assertOnly(EDITOR)
        rule.onNodeWithTag(CLOSE_EDITOR).performClick()

        assertShowing("home")
    }

    @Test
    fun aNewNoteFromATagViewStartsWithTheTagAndClosingReturnsToTheView() {
        show(AuthState.SignedIn)
        goToTag("home")

        rule.onNodeWithTag(NEW_NOTE).performClick()
        assertOnly(EDITOR)
        rule.onNodeWithTag(STARTS_WITH).assertTextEquals("starts:home")

        rule.onNodeWithTag(CLOSE_EDITOR).performClick()
        assertShowing("home")
    }

    @Test
    fun aNewNoteFromAllNotesStartsUntagged() {
        show(AuthState.SignedIn)

        rule.onNodeWithTag(NEW_NOTE).performClick()

        rule.onNodeWithTag(STARTS_WITH).assertTextEquals("starts:untagged")
    }

    @Test
    fun anExistingNoteOpenedFromATagViewIsNotGivenTheTag() {
        show(AuthState.SignedIn)
        goToTag("home")

        rule.onNodeWithTag(OPEN_NOTE).performClick()

        rule.onNodeWithTag(STARTS_WITH).assertTextEquals("starts:untagged")
    }

    // ---------------------------- notebooks ----------------------------

    private fun goToNotebook(notebook: String) {
        goTo(Res.string.drawer_notebooks)
        rule.onNodeWithTag(openNotebook(notebook)).performClick()
        rule.waitForIdle()
    }

    private fun assertShowingNotebook(notebook: String) {
        assertOnly(NOTES)
        rule.onNodeWithTag(SHOWING).assertTextEquals("showing:nb:$notebook")
    }

    @Test
    fun theDrawerHasOneNotebooksItemThatOpensTheNotebooksScreen() {
        show(AuthState.SignedIn)

        goTo(Res.string.drawer_notebooks)

        assertOnly(NOTEBOOKS)
        rule.onNodeWithTag(OPEN_DRAWER).performClick()
        rule.onNodeWithText(text(Res.string.drawer_notebooks)).assertIsSelected()
        // The drawer lists places only: no notebook is in it.
        rule.onAllNodesWithText("work").assertCountEquals(0)
    }

    @Test
    fun backFromTheNotebooksScreenReturnsToTheNotes() {
        show(AuthState.SignedIn)
        goTo(Res.string.drawer_archive)
        goTo(Res.string.drawer_notebooks)

        pressBack()

        assertShowing(null)
    }

    @Test
    fun aNotebookPickedOnTheNotebooksScreenOpensItsNotesAndBackReturnsToTheScreen() {
        show(AuthState.SignedIn)

        goToNotebook("work")
        assertShowingNotebook("work")

        pressBack()
        assertOnly(NOTEBOOKS)
        pressBack()
        assertShowing(null)
    }

    @Test
    fun aNotebookViewsUpButtonReturnsToTheNotebooksScreen() {
        show(AuthState.SignedIn)
        goToNotebook("home")

        rule.onNodeWithTag(UP).performClick()
        rule.waitForIdle()

        assertOnly(NOTEBOOKS)
    }

    @Test
    fun inANotebookViewTheDrawerShowsNotebooksAndPickingItReturnsToTheScreen() {
        wide = true
        show(AuthState.SignedIn)
        rule.onNodeWithText(text(Res.string.drawer_notebooks)).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(openNotebook("work")).performClick()
        rule.waitForIdle()

        rule.onNodeWithText(text(Res.string.drawer_notebooks)).assertIsSelected()
        rule.onNodeWithText(text(Res.string.drawer_notebooks)).performClick()
        rule.waitForIdle()

        assertOnly(NOTEBOOKS)
        pressBack()
        assertShowing(null)
    }

    @Test
    fun anotherPlaceFromANotebookViewLeavesTheNotebooksBehind() {
        show(AuthState.SignedIn)
        goToNotebook("work")

        rule.onNodeWithTag(UP).performClick()
        goTo(Res.string.drawer_trash)
        assertOnly(TRASH)

        pressBack()
        assertShowing(null)
    }

    // ---------------------------- no counts ----------------------------

    @Test
    fun theDrawerShowsNoCounts() {
        show(AuthState.SignedIn)

        rule.onNodeWithTag(OPEN_DRAWER).performClick()

        // Each place reads as its name alone ("Notes", not "Notes, 3 notes").
        for (label in listOf(Res.string.drawer_notes, Res.string.drawer_archive, Res.string.drawer_tags)) {
            rule.onNode(hasText(text(label)) and hasContentDescriptionPrefix()).assertDoesNotExist()
        }
    }

    // ---------------------------- wide windows ----------------------------

    private fun pick(label: StringResource) {
        rule.onNodeWithText(text(label)).performClick()
        rule.waitForIdle()
    }

    @Test
    fun inAWideWindowTheDrawerIsShownBesideTheNotesWithoutOpeningIt() {
        wide = true
        show(AuthState.SignedIn)

        assertDrawerOpen(true)
        assertOnly(NOTES)
        rule.onNodeWithText(text(Res.string.drawer_notes)).assertIsSelected()
        rule.onNodeWithText(text(Res.string.drawer_tags)).assertIsDisplayed()
    }

    @Test
    fun inAWideWindowTheDrawerSwitchesPlacesAndBackStillReturnsToTheNotes() {
        wide = true
        show(AuthState.SignedIn)

        pick(Res.string.drawer_archive)
        assertOnly(ARCHIVE)
        rule.onNodeWithText(text(Res.string.drawer_archive)).assertIsSelected()
        assertDrawerOpen(true)

        pressBack()
        assertOnly(NOTES)
    }

    @Test
    fun inAWideWindowTheEditorAndSignInFillTheWindowButSettingsKeepTheDrawer() {
        wide = true
        show(AuthState.SignedOut)

        rule.onNodeWithTag(NEW_NOTE).performClick()
        assertOnly(EDITOR)
        assertDrawerOpen(false)
        rule.onNodeWithTag(CLOSE_EDITOR).performClick()

        pick(Res.string.drawer_settings)
        assertOnly(SETTINGS)
        rule.onNodeWithText(text(Res.string.drawer_settings)).assertIsDisplayed().assertIsSelected()

        rule.onNodeWithTag(SIGN_IN).performClick()
        assertOnly(LOGIN)
        rule.onNodeWithText(text(Res.string.drawer_notes)).assertIsNotDisplayed()
    }

    @Test
    fun theWindowChangingWidthKeepsTheScreenAndTheBackStack() {
        show(AuthState.SignedIn)
        goTo(Res.string.drawer_trash)

        rule.runOnUiThread { wide = true }
        rule.waitForIdle()
        assertOnly(TRASH)
        assertDrawerOpen(true)

        rule.runOnUiThread { wide = false }
        rule.waitForIdle()
        assertOnly(TRASH)
        assertDrawerOpen(false)
        pressBack()
        assertOnly(NOTES)
    }

    @Test
    fun aModalDrawerLeftOpenClosesWhenTheWindowWidens() {
        show(AuthState.SignedIn)
        rule.onNodeWithTag(OPEN_DRAWER).performClick()

        rule.runOnUiThread { wide = true }
        rule.waitForIdle()

        // Only the permanent drawer: the modal one closed rather than covering the screen.
        rule.onAllNodesWithText(text(Res.string.drawer_settings)).assertCountEquals(1)
    }

    @Test
    fun inAWideWindowTheMenuButtonIsHidden() {
        rule.setContent {
            WritaNavHost(
                syncCard = { SyncCardState(syncStatus, onSync = { syncs++ }) },
                notebooks = { NotebookNavState() },
                authState = AuthState.SignedIn,
                wide = true,
                notes = { DrawerButton(it.onOpenDrawer) },
            )
        }

        rule.onAllNodesWithContentDescription(text(Res.string.drawer_open)).assertCountEquals(0)
    }

    /** Any content description: drawer items only have one when they carry a count. */
    private fun hasContentDescriptionPrefix() = SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)

    private companion object {
        const val TAGS = "tags"
        const val NOTEBOOKS = "notebooks"
        const val UP = "up"

        fun openNotebook(notebook: String) = "open-notebook-$notebook"

        fun openTag(tag: String) = "open-tag-$tag"

        const val STARTS_WITH = "starts-with"
        const val SHOWING = "showing"
        const val SETUP_REQUESTED = "setup-requested"
        const val LOGIN = "login"
        const val NOTES = "notes"
        const val EDITOR = "editor"
        const val ARCHIVE = "archive"
        const val TRASH = "trash"
        const val SETTINGS = "settings"
        const val SIGN_IN = "sign_in"
        const val OPEN_DRAWER = "open-drawer"
        const val BACK = "back"
        const val NEW_NOTE = "new"
        const val OPEN_NOTE = "open"
        const val CLOSE_EDITOR = "close"
        const val OPENED_ID = 5L
    }
}

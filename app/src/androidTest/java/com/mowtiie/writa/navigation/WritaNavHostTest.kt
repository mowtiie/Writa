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
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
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
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.Density
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.platform.app.InstrumentationRegistry
import com.mowtiie.writa.R
import com.mowtiie.writa.core.ui.DrawerButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalLayoutApi::class, ExperimentalTestApi::class)
class WritaNavHostTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun text(
        id: Int,
        vararg args: Any,
    ) = context.getString(id, *args)

    private var authState by mutableStateOf<AuthState?>(null)
    private var wide by mutableStateOf(false)
    private var drawer by mutableStateOf(
        DrawerData(noteCount = 3, tags = listOf(DrawerTag("home", 2), DrawerTag("work", 1))),
    )

    /** What the drawer asked to rename or delete, and whether those changes succeed. */
    private val tagCalls = mutableListOf<String>()
    private var tagChangesSucceed = true
    private val fakeTagChanges =
        TagChanges(
            rename = { from, to ->
                tagCalls += "rename:$from:$to"
                tagChangesSucceed
            },
            delete = { tag ->
                tagCalls += "delete:$tag"
                tagChangesSucceed
            },
        )

    /** Stands in for the list's ViewModel, which reads the tag view's tag from its saved state. */
    class TagProbe(
        val handle: SavedStateHandle,
    ) : ViewModel()

    private fun show(initial: AuthState?) {
        authState = initial
        rule.setContent { AtTabletWidth { Host() } }
    }

    /** The app's navigation with stand-in screens, the drawer data and tag changes these tests control. */
    @Composable
    private fun Host() {
        WritaNavHost(
            authState = authState,
            login = { onBack ->
                Column {
                    Text("login", Modifier.testTag(LOGIN))
                    Button(onClick = onBack, modifier = Modifier.testTag(BACK)) { Text("back") }
                }
            },
            drawerData = { drawer },
            tagChanges = { fakeTagChanges },
            wide = wide,
            notes = { navigation ->
                val tag = viewModel<TagProbe>().handle.get<String>(TagRoute.TAG_KEY)
                FlowRow {
                    Text("notes", Modifier.testTag(NOTES))
                    Text("showing:${tag ?: "all"}", Modifier.testTag(SHOWING))
                    Button(
                        onClick = navigation.onOpenDrawer,
                        modifier = Modifier.testTag(OPEN_DRAWER),
                    ) { Text("drawer") }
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
            about = { onBack ->
                Column {
                    Text("about", Modifier.testTag(ABOUT))
                    Button(onClick = onBack, modifier = Modifier.testTag(BACK)) { Text("back") }
                }
            },
            settings = { navigation ->
                Column {
                    Text("settings", Modifier.testTag(SETTINGS))
                    Button(onClick = navigation.onBack, modifier = Modifier.testTag(BACK)) { Text("back") }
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
        goTo(R.string.drawer_settings)
        assertOnly(SETTINGS)
    }

    /** Opens the drawer from the screen showing and picks [label] in it. */
    private fun goTo(label: Int) {
        rule.onNodeWithTag(OPEN_DRAWER).performClick()
        rule.onNodeWithText(text(label)).performClick()
        rule.waitForIdle()
    }

    private fun pressBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun assertDrawerOpen(open: Boolean) {
        val item = rule.onNodeWithText(text(R.string.drawer_settings))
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

        goTo(R.string.drawer_archive)
        assertOnly(ARCHIVE)
        assertDrawerOpen(false)

        pressBack()
        assertOnly(NOTES)
    }

    @Test
    fun aNoteOpenedFromTheArchiveShowsTheEditorAndClosingReturnsToTheArchive() {
        show(AuthState.SignedIn)
        goTo(R.string.drawer_archive)

        rule.onNodeWithTag(OPEN_NOTE).performClick()
        assertOnly(EDITOR)

        rule.onNodeWithTag(CLOSE_EDITOR).performClick()
        assertOnly(ARCHIVE)
    }

    @Test
    fun theTrashOpensFromTheDrawerAndBackReturnsToTheNotes() {
        show(AuthState.SignedIn)

        goTo(R.string.drawer_trash)
        assertOnly(TRASH)

        pressBack()
        assertOnly(NOTES)
    }

    @Test
    fun switchingBetweenArchiveAndTrashKeepsOnlyOneAboveTheNotes() {
        show(AuthState.SignedIn)

        goTo(R.string.drawer_archive)
        goTo(R.string.drawer_trash)
        goTo(R.string.drawer_archive)
        assertOnly(ARCHIVE)

        pressBack()
        assertOnly(NOTES)
    }

    @Test
    fun notesInTheDrawerGoesBackToTheNotes() {
        show(AuthState.SignedIn)
        goTo(R.string.drawer_trash)

        goTo(R.string.drawer_notes)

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
        goTo(R.string.drawer_trash)
        rule.onNodeWithTag(OPEN_DRAWER).performClick()
        assertDrawerOpen(true)

        pressBack()

        assertDrawerOpen(false)
        assertOnly(TRASH)
    }

    @Test
    fun theDrawerShowsWhereTheUserIs() {
        show(AuthState.SignedIn)
        goTo(R.string.drawer_trash)

        rule.onNodeWithTag(OPEN_DRAWER).performClick()

        rule.onNodeWithText(text(R.string.drawer_trash)).assertIsSelected()
        rule.onNodeWithText(text(R.string.drawer_notes)).assertIsNotSelected()
    }

    @Test
    fun pickingThePlaceAlreadyShowingOnlyClosesTheDrawer() {
        show(AuthState.SignedIn)
        rule.onNodeWithTag(OPEN_DRAWER).performClick()

        rule.onNodeWithText(text(R.string.drawer_notes)).performClick()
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
        goTo(R.string.drawer_trash)

        change(AuthState.SignedOut)

        assertOnly(TRASH)
    }

    @Test
    fun theSettingsOpenFromTheDrawerAndBackReturns() {
        show(AuthState.SignedIn)
        goTo(R.string.drawer_archive)

        goTo(R.string.drawer_settings)
        assertOnly(SETTINGS)
        assertDrawerOpen(false)

        rule.onNodeWithTag(BACK).performClick()
        assertOnly(ARCHIVE)
    }

    @Test
    fun forgettingTheServerFromTheSettingsStaysInTheSettings() {
        show(AuthState.SignedIn)
        openSettings()

        change(AuthState.NotConfigured)

        assertOnly(SETTINGS)
    }

    @Test
    fun theAboutScreenOpensFromTheDrawerAndBackReturns() {
        show(AuthState.SignedIn)

        goTo(R.string.drawer_about)
        assertOnly(ABOUT)

        rule.onNodeWithTag(BACK).performClick()
        assertOnly(NOTES)
    }

    @Test
    fun withAKeyboardFocusReturnsToTheMenuButtonWhenTheDrawerCloses() {
        lateinit var inputMode: InputModeManager
        rule.setContent {
            inputMode = LocalInputModeManager.current
            WritaNavHost(
                authState = AuthState.SignedIn,
                drawerData = { DrawerData() },
                tagChanges = { TagChanges() },
                notes = { DrawerButton(it.onOpenDrawer) },
            )
        }
        // Buttons only take focus from a keyboard; touch users have nothing to return to.
        rule.runOnIdle { inputMode.requestInputMode(InputMode.Keyboard) }
        val button = rule.onNodeWithContentDescription(text(R.string.drawer_open))
        button.performClick()
        assertDrawerOpen(true)

        pressBack()

        assertDrawerOpen(false)
        button.assertIsFocused()
    }

    // ---------------------------- tags ----------------------------

    private fun goToTag(tag: String) {
        rule.onNodeWithTag(OPEN_DRAWER).performClick()
        rule.onNodeWithText(tag).performClick()
        rule.waitForIdle()
    }

    private fun assertShowing(tag: String?) {
        assertOnly(NOTES)
        rule.onNodeWithTag(SHOWING).assertTextEquals("showing:${tag ?: "all"}")
    }

    @Test
    fun theDrawerListsTheTagsUnderTheirHeading() {
        show(AuthState.SignedIn)

        rule.onNodeWithTag(OPEN_DRAWER).performClick()

        rule.onNodeWithText(text(R.string.drawer_tags)).assertIsDisplayed()
        rule.onNodeWithText("home").assertIsDisplayed()
        rule.onNodeWithText("work").assertIsDisplayed()
    }

    @Test
    fun withoutTagsTheDrawerHasNoTagsSection() {
        drawer = DrawerData()
        show(AuthState.SignedIn)

        rule.onNodeWithTag(OPEN_DRAWER).performClick()

        rule.onAllNodesWithText(text(R.string.drawer_tags)).assertCountEquals(0)
    }

    @Test
    fun aTagOpensItsViewAndIsSelected() {
        show(AuthState.SignedIn)

        goToTag("home")
        assertShowing("home")
        assertDrawerOpen(false)

        rule.onNodeWithTag(OPEN_DRAWER).performClick()
        rule.onNodeWithText("home").assertIsSelected()
        rule.onNodeWithText(text(R.string.drawer_notes)).assertIsNotSelected()
    }

    @Test
    fun anotherTagReplacesTheTagViewAndBackReturnsToTheNotes() {
        show(AuthState.SignedIn)
        goToTag("home")

        goToTag("work")
        assertShowing("work")

        pressBack()
        assertShowing(null)
        pressBack()
        assertTrue(rule.activity.isFinishing)
    }

    @Test
    fun aTagViewReplacesTheArchiveAndTheOtherWayRound() {
        show(AuthState.SignedIn)
        goTo(R.string.drawer_archive)

        goToTag("home")
        assertShowing("home")
        goTo(R.string.drawer_trash)
        assertOnly(TRASH)

        pressBack()
        assertShowing(null)
    }

    @Test
    fun aTagViewStaysWhenItsTagLeavesTheDrawerAndBackStillReturns() {
        show(AuthState.SignedIn)
        goToTag("home")

        rule.runOnUiThread { drawer = DrawerData(noteCount = 1, tags = listOf(DrawerTag("work", 1))) }
        rule.waitForIdle()

        assertShowing("home")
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

    // ---------------------------- counts ----------------------------

    private fun countText(
        label: String,
        count: Int,
    ) = context.resources.getQuantityString(R.plurals.drawer_item_with_count, count, label, count)

    @Test
    fun notesAndEachTagShowTheirCountAndAreReadWithIt() {
        show(AuthState.SignedIn)

        rule.onNodeWithTag(OPEN_DRAWER).performClick()

        rule.onNodeWithContentDescription(countText(text(R.string.drawer_notes), 3)).assertIsDisplayed()
        rule.onNodeWithContentDescription(countText("home", 2)).assertIsDisplayed()
        rule.onNodeWithContentDescription(countText("work", 1)).assertIsDisplayed()
        assertEquals("work, 1 note", countText("work", 1))
        rule.onNodeWithText("3").assertIsDisplayed()
    }

    @Test
    fun theArchiveAndTheTrashHaveNoCount() {
        show(AuthState.SignedIn)

        rule.onNodeWithTag(OPEN_DRAWER).performClick()

        rule.onNode(hasText(text(R.string.drawer_archive)) and hasContentDescriptionPrefix()).assertDoesNotExist()
        rule.onNode(hasText(text(R.string.drawer_trash)) and hasContentDescriptionPrefix()).assertDoesNotExist()
    }

    @Test
    fun noNotesShowsNoCount() {
        drawer = DrawerData()
        show(AuthState.SignedIn)

        rule.onNodeWithTag(OPEN_DRAWER).performClick()

        rule.onNode(hasText(text(R.string.drawer_notes)) and hasContentDescriptionPrefix()).assertDoesNotExist()
        rule.onAllNodesWithText("0").assertCountEquals(0)
    }

    @Test
    fun countsFollowTheNotes() {
        show(AuthState.SignedIn)
        rule.onNodeWithTag(OPEN_DRAWER).performClick()

        rule.runOnUiThread { drawer = DrawerData(noteCount = 4, tags = listOf(DrawerTag("home", 3))) }
        rule.waitForIdle()

        rule.onNodeWithContentDescription(countText(text(R.string.drawer_notes), 4)).assertIsDisplayed()
        rule.onNodeWithContentDescription(countText("home", 3)).assertIsDisplayed()
        rule.onAllNodesWithText("work").assertCountEquals(0)
    }

    // ---------------------------- managing tags ----------------------------

    private fun tagItem(name: String) = rule.onNode(hasText(name) and hasClickAction())

    private fun openDrawer() {
        rule.onNodeWithTag(OPEN_DRAWER).performClick()
        rule.waitForIdle()
    }

    private fun swipeOpen(name: String) {
        tagItem(name).performTouchInput { swipeLeft(startX = right - 8f, endX = left + 8f) }
        rule.waitForIdle()
    }

    private fun renameTo(name: String) {
        rule.onNode(hasSetTextAction()).performTextReplacement(name)
        rule.onNode(hasText(text(R.string.tag_rename)) and hasClickAction() and !hasSetTextAction()).performClick()
        rule.waitForIdle()
    }

    @Test
    fun swipingATagRevealsRenameAndDeleteAndTheDrawerStaysOpen() {
        show(AuthState.SignedIn)
        openDrawer()

        swipeOpen("home")

        rule.onNodeWithContentDescription(text(R.string.tag_rename)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(R.string.tag_delete)).assertIsDisplayed()
        assertDrawerOpen(true)
    }

    @Test
    fun onlyOneTagIsSwipedOpenAtATime() {
        show(AuthState.SignedIn)
        openDrawer()

        swipeOpen("home")
        swipeOpen("work")

        rule.onAllNodesWithContentDescription(text(R.string.tag_rename)).assertCountEquals(1)
    }

    @Test
    fun tappingASwipedTagClosesItWithoutOpeningIt() {
        show(AuthState.SignedIn)
        openDrawer()
        swipeOpen("home")

        tagItem("home").performClick()
        rule.waitForIdle()

        rule.onAllNodesWithContentDescription(text(R.string.tag_rename)).assertCountEquals(0)
        assertShowing(null)
        assertDrawerOpen(true)
    }

    @Test
    fun screenReadersGetRenameAndDeleteAsActionsOfTheTag() {
        show(AuthState.SignedIn)
        openDrawer()

        tagItem("home").performCustomAccessibilityActionWithLabel(text(R.string.tag_delete))

        rule.onNodeWithText(text(R.string.tag_delete_title, "home")).assertIsDisplayed()
    }

    @Test
    fun renamingATagAsksForTheNameAndPassesItOn() {
        show(AuthState.SignedIn)
        openDrawer()
        swipeOpen("home")

        rule.onNodeWithContentDescription(text(R.string.tag_rename)).performClick()
        rule.onNodeWithText(text(R.string.tag_rename_title)).assertIsDisplayed()
        renameTo("house")

        assertEquals(listOf("rename:home:house"), tagCalls)
        rule.onAllNodesWithText(text(R.string.tag_rename_title)).assertCountEquals(0)
    }

    @Test
    fun renamingTheTagBeingViewedMovesTheViewToTheNewName() {
        show(AuthState.SignedIn)
        goToTag("home")
        openDrawer()

        tagItem("home").performCustomAccessibilityActionWithLabel(text(R.string.tag_rename))
        renameTo("house")

        assertShowing("house")
        pressBack()
        assertDrawerOpen(false)
        pressBack()
        assertShowing(null)
    }

    @Test
    fun renamingToAnExistingTagAsksBeforeMergingIntoIt() {
        show(AuthState.SignedIn)
        openDrawer()
        tagItem("home").performCustomAccessibilityActionWithLabel(text(R.string.tag_rename))

        renameTo("WORK")

        assertTrue(tagCalls.isEmpty())
        rule.onNodeWithText(text(R.string.tag_merge_title, "work")).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.tag_merge_confirm)).performClick()
        rule.waitForIdle()
        assertEquals(listOf("rename:home:work"), tagCalls)
    }

    @Test
    fun aNameThatIsEmptyOrUnchangedCannotBeSaved() {
        show(AuthState.SignedIn)
        openDrawer()
        tagItem("home").performCustomAccessibilityActionWithLabel(text(R.string.tag_rename))
        val save = rule.onNode(hasText(text(R.string.tag_rename)) and hasClickAction() and !hasSetTextAction())

        save.assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextReplacement(" # ")
        save.assertIsNotEnabled()
    }

    @Test
    fun aRenameThatFailsKeepsTheDialogOpenAndSaysSo() {
        tagChangesSucceed = false
        show(AuthState.SignedIn)
        openDrawer()
        tagItem("home").performCustomAccessibilityActionWithLabel(text(R.string.tag_rename))

        renameTo("house")

        rule.onNodeWithText(text(R.string.tag_change_failed)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.tag_rename_title)).assertIsDisplayed()
    }

    @Test
    fun deletingATagAsksFirstAndCancelKeepsIt() {
        show(AuthState.SignedIn)
        openDrawer()
        swipeOpen("home")

        rule.onNodeWithContentDescription(text(R.string.tag_delete)).performClick()
        rule.onNodeWithText(text(R.string.notes_confirm_cancel)).performClick()
        rule.waitForIdle()

        assertTrue(tagCalls.isEmpty())
    }

    @Test
    fun deletingTheTagBeingViewedGoesBackToAllNotes() {
        show(AuthState.SignedIn)
        goToTag("home")
        openDrawer()
        swipeOpen("home")

        rule.onNodeWithContentDescription(text(R.string.tag_delete)).performClick()
        rule
            .onNode(
                hasText(text(R.string.tag_delete)) and hasClickAction() and !hasContentDescriptionPrefix(),
            ).performClick()
        rule.waitForIdle()

        assertEquals(listOf("delete:home"), tagCalls)
        assertShowing(null)
    }

    // ---------------------------- wide windows ----------------------------

    private fun pick(label: Int) {
        rule.onNodeWithText(text(label)).performClick()
        rule.waitForIdle()
    }

    @Test
    fun inAWideWindowTheDrawerIsShownBesideTheNotesWithoutOpeningIt() {
        wide = true
        show(AuthState.SignedIn)

        assertDrawerOpen(true)
        assertOnly(NOTES)
        rule.onNodeWithText(text(R.string.drawer_notes)).assertIsSelected()
        rule.onNodeWithText("home").assertIsDisplayed()
    }

    @Test
    fun inAWideWindowTheDrawerSwitchesPlacesAndBackStillReturnsToTheNotes() {
        wide = true
        show(AuthState.SignedIn)

        pick(R.string.drawer_archive)
        assertOnly(ARCHIVE)
        rule.onNodeWithText(text(R.string.drawer_archive)).assertIsSelected()
        assertDrawerOpen(true)

        pressBack()
        assertOnly(NOTES)
    }

    @Test
    fun inAWideWindowTheEditorAndSettingsFillTheWindow() {
        wide = true
        show(AuthState.SignedIn)

        rule.onNodeWithTag(NEW_NOTE).performClick()
        assertOnly(EDITOR)
        assertDrawerOpen(false)
        rule.onNodeWithTag(CLOSE_EDITOR).performClick()

        pick(R.string.drawer_settings)
        assertOnly(SETTINGS)
        rule.onNodeWithText(text(R.string.drawer_notes)).assertIsNotDisplayed()
    }

    @Test
    fun theWindowChangingWidthKeepsTheScreenAndTheBackStack() {
        show(AuthState.SignedIn)
        goTo(R.string.drawer_trash)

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
        rule.onAllNodesWithText(text(R.string.drawer_settings)).assertCountEquals(1)
    }

    @Test
    fun inAWideWindowTheMenuButtonIsHidden() {
        rule.setContent {
            WritaNavHost(
                authState = AuthState.SignedIn,
                drawerData = { DrawerData() },
                tagChanges = { TagChanges() },
                wide = true,
                notes = { DrawerButton(it.onOpenDrawer) },
            )
        }

        rule.onAllNodesWithContentDescription(text(R.string.drawer_open)).assertCountEquals(0)
    }

    /** Any content description: drawer items only have one when they carry a count. */
    private fun hasContentDescriptionPrefix() = SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)

    private companion object {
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
        const val ABOUT = "about"
        const val OPEN_DRAWER = "open-drawer"
        const val BACK = "back"
        const val NEW_NOTE = "new"
        const val OPEN_NOTE = "open"
        const val CLOSE_EDITOR = "close"
        const val OPENED_ID = 5L
    }
}

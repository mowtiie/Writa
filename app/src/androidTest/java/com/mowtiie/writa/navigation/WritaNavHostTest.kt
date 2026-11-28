package com.mowtiie.writa.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalLayoutApi::class)
class WritaNavHostTest {
    @get:Rule
    val rule = createComposeRule()

    private var authState by mutableStateOf<AuthState?>(null)

    private fun show(initial: AuthState?) {
        authState = initial
        rule.setContent {
            WritaNavHost(
                authState = authState,
                setup = { onBack ->
                    Column {
                        Text("setup", Modifier.testTag(SETUP))
                        Button(onClick = onBack, modifier = Modifier.testTag(BACK)) { Text("back") }
                    }
                },
                login = { onBack ->
                    Column {
                        Text("login", Modifier.testTag(LOGIN))
                        Button(onClick = onBack, modifier = Modifier.testTag(BACK)) { Text("back") }
                    }
                },
                notes = { navigation ->
                    FlowRow {
                        Text("notes", Modifier.testTag(NOTES))
                        Button(
                            onClick = navigation.onOpenArchive,
                            modifier = Modifier.testTag(OPEN_ARCHIVE),
                        ) { Text("archive") }
                        Button(
                            onClick = navigation.onOpenTrash,
                            modifier = Modifier.testTag(OPEN_TRASH),
                        ) { Text("trash") }
                        Button(
                            onClick = navigation.onOpenAbout,
                            modifier = Modifier.testTag(OPEN_ABOUT),
                        ) { Text("about") }
                        Button(
                            onClick = navigation.onOpenSettings,
                            modifier = Modifier.testTag(OPEN_SETTINGS),
                        ) { Text("settings") }
                        Button(onClick = navigation.onCreateNote, modifier = Modifier.testTag(NEW_NOTE)) { Text("new") }
                        Button(onClick = { navigation.onOpenNote(OPENED_ID) }, modifier = Modifier.testTag(OPEN_NOTE)) {
                            Text("open")
                        }
                    }
                },
                archive = { navigation ->
                    Column {
                        Text("archive", Modifier.testTag(ARCHIVE))
                        Button(onClick = { navigation.onOpenNote(OPENED_ID) }, modifier = Modifier.testTag(OPEN_NOTE)) {
                            Text("open")
                        }
                        Button(onClick = navigation.onBack, modifier = Modifier.testTag(BACK)) { Text("back") }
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
                        Button(
                            onClick = navigation.onConnectServer,
                            modifier = Modifier.testTag(CONNECT),
                        ) { Text("connect") }
                        Button(onClick = navigation.onSignIn, modifier = Modifier.testTag(SIGN_IN)) { Text("sign in") }
                    }
                },
                trash = { onBack ->
                    Column {
                        Text("trash", Modifier.testTag(TRASH))
                        Button(onClick = onBack, modifier = Modifier.testTag(BACK)) { Text("back") }
                    }
                },
                editor = { onClose ->
                    Column {
                        Text("editor", Modifier.testTag(EDITOR))
                        Button(onClick = onClose, modifier = Modifier.testTag(CLOSE_EDITOR)) { Text("close") }
                    }
                },
            )
        }
    }

    private fun change(state: AuthState) {
        rule.runOnUiThread { authState = state }
        rule.waitForIdle()
    }

    private fun assertOnly(tag: String) {
        for (other in listOf(
            SETUP,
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
            SETUP,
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
        rule.onNodeWithTag(OPEN_SETTINGS).performClick()
        assertOnly(SETTINGS)
    }

    @Test
    fun connectingAServerFromTheSettingsMovesOnToSigningInAndThenBack() {
        show(AuthState.NotConfigured)
        openSettings()

        rule.onNodeWithTag(CONNECT).performClick()
        assertOnly(SETUP)

        change(AuthState.SignedOut)
        assertOnly(LOGIN)

        change(AuthState.SignedIn)
        assertOnly(SETTINGS)
    }

    @Test
    fun backFromTheSetupReturnsToTheSettings() {
        show(AuthState.NotConfigured)
        openSettings()
        rule.onNodeWithTag(CONNECT).performClick()

        rule.onNodeWithTag(BACK).performClick()

        assertOnly(SETTINGS)
    }

    @Test
    fun backFromSigningInSkipsTheFinishedSetup() {
        show(AuthState.NotConfigured)
        openSettings()
        rule.onNodeWithTag(CONNECT).performClick()
        change(AuthState.SignedOut)

        rule.onNodeWithTag(BACK).performClick()

        assertOnly(SETTINGS)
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
    fun changingTheServerWhileSigningInGoesBackToTheSetup() {
        show(AuthState.SignedOut)
        openSettings()
        rule.onNodeWithTag(SIGN_IN).performClick()

        change(AuthState.NotConfigured)

        assertOnly(SETUP)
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
    fun theArchiveOpensFromTheNotesAndBackReturns() {
        show(AuthState.SignedIn)

        rule.onNodeWithTag(OPEN_ARCHIVE).performClick()
        assertOnly(ARCHIVE)

        rule.onNodeWithTag(BACK).performClick()
        assertOnly(NOTES)
    }

    @Test
    fun aNoteOpenedFromTheArchiveShowsTheEditorAndClosingReturnsToTheArchive() {
        show(AuthState.SignedIn)
        rule.onNodeWithTag(OPEN_ARCHIVE).performClick()

        rule.onNodeWithTag(OPEN_NOTE).performClick()
        assertOnly(EDITOR)

        rule.onNodeWithTag(CLOSE_EDITOR).performClick()
        assertOnly(ARCHIVE)
    }

    @Test
    fun theTrashOpensFromTheNotesAndBackReturns() {
        show(AuthState.SignedIn)

        rule.onNodeWithTag(OPEN_TRASH).performClick()
        assertOnly(TRASH)

        rule.onNodeWithTag(BACK).performClick()
        assertOnly(NOTES)
    }

    @Test
    fun aSessionThatEndsInTheTrashStaysThere() {
        show(AuthState.SignedIn)
        rule.onNodeWithTag(OPEN_TRASH).performClick()

        change(AuthState.SignedOut)

        assertOnly(TRASH)
    }

    @Test
    fun theSettingsOpenFromTheNotesAndBackReturns() {
        show(AuthState.SignedIn)

        rule.onNodeWithTag(OPEN_SETTINGS).performClick()
        assertOnly(SETTINGS)

        rule.onNodeWithTag(BACK).performClick()
        assertOnly(NOTES)
    }

    @Test
    fun forgettingTheServerFromTheSettingsStaysInTheSettings() {
        show(AuthState.SignedIn)
        rule.onNodeWithTag(OPEN_SETTINGS).performClick()

        change(AuthState.NotConfigured)

        assertOnly(SETTINGS)
    }

    @Test
    fun theAboutScreenOpensFromTheNotesAndBackReturns() {
        show(AuthState.SignedIn)

        rule.onNodeWithTag(OPEN_ABOUT).performClick()
        assertOnly(ABOUT)

        rule.onNodeWithTag(BACK).performClick()
        assertOnly(NOTES)
    }

    private companion object {
        const val SETUP = "setup"
        const val LOGIN = "login"
        const val NOTES = "notes"
        const val EDITOR = "editor"
        const val ARCHIVE = "archive"
        const val TRASH = "trash"
        const val SETTINGS = "settings"
        const val CONNECT = "connect"
        const val SIGN_IN = "sign_in"
        const val ABOUT = "about"
        const val OPEN_ABOUT = "open-about"
        const val OPEN_SETTINGS = "open-settings"
        const val OPEN_ARCHIVE = "open-archive"
        const val OPEN_TRASH = "open-trash"
        const val BACK = "back"
        const val NEW_NOTE = "new"
        const val OPEN_NOTE = "open"
        const val CLOSE_EDITOR = "close"
        const val OPENED_ID = 5L
    }
}

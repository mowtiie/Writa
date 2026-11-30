package com.mowtiie.writa

import android.content.Context
import android.view.WindowManager
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.platform.app.InstrumentationRegistry
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.notes_add_note
import com.mowtiie.writa.shared.generated.resources.setup_title
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

/** The real activity with the real app container: the app as a user finds it right after installing. */
class MainActivityTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    /** Offline first: no server and no account needed, so the notes are the first thing shown. */
    @Test
    fun aFreshInstallStartsOnTheNotes() {
        waitForTheNotes()

        rule.onNodeWithContentDescription(text(Res.string.notes_add_note)).assertIsDisplayed()
        rule.onAllNodes(hasText(text(Res.string.setup_title))).assertCountEquals(0)
    }

    @Test
    fun screenCaptureIsAllowedUntilTheUserTurnsPrivacyOn() {
        waitForTheNotes()

        val secure = rule.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0

        assertFalse(secure)
    }

    private fun waitForTheNotes() {
        val addNote = text(Res.string.notes_add_note)
        rule.waitUntil(WAIT_MS) { rule.onAllNodes(hasContentDescription(addNote)).fetchSemanticsNodes().isNotEmpty() }
    }

    private companion object {
        const val WAIT_MS = 10_000L
    }
}

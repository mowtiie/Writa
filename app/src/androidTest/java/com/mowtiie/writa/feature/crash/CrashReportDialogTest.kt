package com.mowtiie.writa.feature.crash

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.mowtiie.writa.core.ui.theme.WritaTheme
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.crash_dismiss
import com.mowtiie.writa.shared.generated.resources.crash_email
import com.mowtiie.writa.shared.generated.resources.crash_message
import com.mowtiie.writa.shared.generated.resources.crash_save
import com.mowtiie.writa.shared.generated.resources.crash_title
import com.mowtiie.writa.shared.generated.resources.developer_email
import com.mowtiie.writa.text
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CrashReportDialogTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val calls = mutableListOf<String>()

    private fun show() {
        rule.setContent {
            WritaTheme {
                CrashReportDialog(onEmail = { calls += "email" }, onSave = { calls += "save" }, onDismiss = {
                    calls +=
                        "dismiss"
                })
            }
        }
    }

    @Test
    fun theDialogExplainsAndOffersThreeChoices() {
        show()

        for (
        id in
        listOf(
            Res.string.crash_title,
            Res.string.crash_message,
            Res.string.crash_email,
            Res.string.crash_save,
            Res.string.crash_dismiss,
        )
        ) {
            rule.onNodeWithText(text(id)).assertIsDisplayed()
        }
    }

    @Test
    fun theMessageWarnsThatTheReportCanNameTheServer() {
        assertTrue(text(Res.string.crash_message).contains("hostname"))
    }

    @Test
    fun eachButtonDoesWhatItSays() {
        show()

        rule.onNodeWithText(text(Res.string.crash_email)).performClick()
        rule.onNodeWithText(text(Res.string.crash_save)).performClick()
        rule.onNodeWithText(text(Res.string.crash_dismiss)).performClick()

        assertEquals(listOf("email", "save", "dismiss"), calls)
    }

    @Test
    fun theEmailGoesToTheDeveloper() {
        assertTrue(text(Res.string.developer_email).contains("@"))
    }
}

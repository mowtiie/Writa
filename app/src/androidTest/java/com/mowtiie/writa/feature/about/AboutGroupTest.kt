package com.mowtiie.writa.feature.about

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.mowtiie.writa.core.ui.theme.WritaTheme
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.about_author
import com.mowtiie.writa.shared.generated.resources.about_author_name
import com.mowtiie.writa.shared.generated.resources.about_close
import com.mowtiie.writa.shared.generated.resources.about_easter_egg
import com.mowtiie.writa.shared.generated.resources.about_license
import com.mowtiie.writa.shared.generated.resources.about_license_name
import com.mowtiie.writa.shared.generated.resources.about_license_unreadable
import com.mowtiie.writa.shared.generated.resources.about_privacy
import com.mowtiie.writa.shared.generated.resources.about_privacy_summary
import com.mowtiie.writa.shared.generated.resources.about_source_code
import com.mowtiie.writa.shared.generated.resources.about_source_code_summary
import com.mowtiie.writa.shared.generated.resources.about_support
import com.mowtiie.writa.shared.generated.resources.about_support_summary
import com.mowtiie.writa.shared.generated.resources.about_title
import com.mowtiie.writa.shared.generated.resources.about_version
import com.mowtiie.writa.shared.generated.resources.url_author
import com.mowtiie.writa.shared.generated.resources.url_privacy
import com.mowtiie.writa.shared.generated.resources.url_source_code
import com.mowtiie.writa.shared.generated.resources.url_support
import com.mowtiie.writa.text
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The About group, now the last group of the settings. */
class AboutGroupTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private var state by mutableStateOf(AboutUiState())
    private val calls = mutableListOf<String>()

    private val actions =
        AboutActions(
            onLicenseOpen = { calls += "licenseOpen" },
            onLicenseClose = { calls += "licenseClose" },
            onVersionTap = { calls += "versionTap" },
            onEasterEggShown = {
                calls += "eggShown"
                state = state.copy(easterEgg = false)
            },
            onOpenLink = { calls += "link:$it" },
        )

    private fun show(initial: AboutUiState = AboutUiState()) {
        state = initial
        rule.setContent {
            WritaTheme {
                val snackbarHost = remember { SnackbarHostState() }
                Column {
                    AboutGroup(state, actions, versionName = "1.2.3", snackbarHost = snackbarHost)
                    SnackbarHost(snackbarHost)
                }
            }
        }
    }

    @Test
    fun everyRowIsShownWithItsSummary() {
        show()

        rule.onNodeWithText(text(Res.string.about_title)).assertIsDisplayed()
        for (
        id in
        listOf(
            Res.string.about_license,
            Res.string.about_license_name,
            Res.string.about_privacy,
            Res.string.about_privacy_summary,
            Res.string.about_source_code,
            Res.string.about_source_code_summary,
            Res.string.about_support,
            Res.string.about_support_summary,
            Res.string.about_author,
            Res.string.about_author_name,
            Res.string.about_version,
        )
        ) {
            rule.onNodeWithText(text(id)).assertIsDisplayed()
        }
    }

    @Test
    fun theVersionOfTheAppIsShown() {
        show()

        rule.onNodeWithText("1.2.3").assertIsDisplayed()
    }

    @Test
    fun theTitleIsMarkedAsAHeading() {
        show()

        rule
            .onNodeWithText(text(Res.string.about_title))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun theLinksOpenTheirAddresses() {
        show()

        rule.onNodeWithText(text(Res.string.about_privacy)).performClick()
        rule.onNodeWithText(text(Res.string.about_source_code)).performClick()
        rule.onNodeWithText(text(Res.string.about_support)).performClick()
        rule.onNodeWithText(text(Res.string.about_author)).performClick()

        assertEquals(
            listOf(
                "link:${text(Res.string.url_privacy)}",
                "link:${text(Res.string.url_source_code)}",
                "link:${text(Res.string.url_support)}",
                "link:${text(Res.string.url_author)}",
            ),
            calls,
        )
    }

    @Test
    fun theLinksPointToHttpsAddresses() {
        for (id in listOf(
            Res.string.url_privacy,
            Res.string.url_source_code,
            Res.string.url_support,
            Res.string.url_author,
        )) {
            assertTrue("${text(id)} is not https", text(id).startsWith("https://"))
        }
    }

    @Test
    fun tappingTheLicenseAsksToOpenIt() {
        show()

        rule.onNodeWithText(text(Res.string.about_license)).performClick()

        assertEquals(listOf("licenseOpen"), calls)
    }

    @Test
    fun tappingTheVersionIsReported() {
        show()

        rule.onNodeWithText(text(Res.string.about_version)).performClick()

        assertEquals(listOf("versionTap"), calls)
    }

    @Test
    fun theLicenseTextIsShownInADialogThatCanBeClosed() {
        show(AboutUiState(license = LicenseState.Shown("GNU GENERAL PUBLIC LICENSE")))

        rule.onNodeWithText("GNU GENERAL PUBLIC LICENSE").assertIsDisplayed()
        rule.onNodeWithText(text(Res.string.about_close)).performClick()

        assertEquals(listOf("licenseClose"), calls)
    }

    @Test
    fun anUnreadableLicenseSaysSo() {
        show(AboutUiState(license = LicenseState.Unreadable))

        rule.onNodeWithText(text(Res.string.about_license_unreadable)).assertIsDisplayed()
    }

    @Test
    fun noDialogIsShownWhileTheLicenseIsHidden() {
        show()

        rule.onAllNodesWithText(text(Res.string.about_close)).assertCountEquals(0)
    }

    @Test
    fun theEasterEggIsAnnouncedOnceAndThenCleared() {
        show(AboutUiState(easterEgg = true))

        rule.onNodeWithText(text(Res.string.about_easter_egg)).assertIsDisplayed()
        rule.waitUntil(timeoutMillis = SNACKBAR_WAIT_MS) { calls == listOf("eggShown") }
    }

    private companion object {
        const val SNACKBAR_WAIT_MS = 10_000L
    }
}

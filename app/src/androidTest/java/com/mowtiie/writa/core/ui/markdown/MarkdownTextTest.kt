package com.mowtiie.writa.core.ui.markdown

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.platform.app.InstrumentationRegistry
import com.mowtiie.writa.R
import com.mowtiie.writa.core.ui.theme.WritaTheme
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.markdown_shown_as_plain_text
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** The Markdown renderer on a device: the link and image rules, checkboxes, headings and the preview limits. */
class MarkdownTextTest {
    @get:Rule
    val rule = createComposeRule()

    private val opened = mutableListOf<String>()
    private val blocked = mutableListOf<String>()

    private fun show(content: String) {
        rule.setContent {
            val recorder =
                object : UriHandler {
                    override fun openUri(uri: String) {
                        opened += uri
                    }
                }
            CompositionLocalProvider(LocalUriHandler provides recorder) {
                WritaTheme(darkTheme = false) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        MarkdownText(content, onLinkBlocked = { blocked += it })
                    }
                }
            }
        }
        rule.waitUntil(5_000) {
            rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun tap(text: String) =
        rule
            .onAllNodes(hasText(text, substring = true))
            .onFirst()
            .performClick()

    @Test
    fun linkTapsGoThroughTheSafeHandler() {
        show(
            """
            [good](https://example.com)

            [evil](javascript:alert(1))

            [local](file:///sdcard/secret.txt)

            <https://auto.example.com>

            [swap][ref]

            [ref]: intent://evil#Intent;end
            """.trimIndent(),
        )

        tap("good")
        tap("evil")
        tap("local")
        tap("auto.example.com")
        tap("swap")
        rule.waitForIdle()

        assertEquals(listOf("https://example.com", "https://auto.example.com"), opened)
        assertEquals(listOf("javascript:alert(1)", "file:///sdcard/secret.txt", "intent://evil#Intent;end"), blocked)
    }

    @Test
    fun imagesShowAltTextAndDoNotCrash() {
        show("Before\n\n![a cat](https://example.com/cat.png)\n\nInline ![dog](file:///sdcard/dog.png) here\n\nAfter")

        rule.onNodeWithText("Before").assertExists()
        rule.onNodeWithText("a cat").assertExists()
        rule.onNodeWithText("dog", substring = true).assertExists()
        rule.onNodeWithText("After").assertExists()
    }

    @Test
    fun checkboxesAreOursAndToggleBySourceOffset() {
        var content by mutableStateOf("- [ ] first\n  - [X] second\n")
        rule.setContent {
            WritaTheme(darkTheme = false) {
                MarkdownText(content, onTaskToggle = { offset ->
                    TaskLists.toggle(content, offset)?.let { content = it }
                })
            }
        }
        val checkboxes = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)
        rule.waitUntil(5_000) { rule.onAllNodes(checkboxes).fetchSemanticsNodes().size == 2 }

        rule.onAllNodes(checkboxes)[0].assertIsOff()
        rule.onAllNodes(checkboxes)[1].assertIsOn()
        rule.onAllNodes(checkboxes)[0].performClick()
        rule.waitForIdle()

        assertEquals("- [x] first\n  - [X] second\n", content)
    }

    @Test
    fun headingsAreExposedToScreenReaders() {
        show("# Title\n\nBody text\n\n## Section")

        rule.waitUntil(5_000) { rule.onAllNodes(isHeading()).fetchSemanticsNodes().size == 2 }
    }

    @Test
    fun rawHtmlIsNotRendered() {
        show("Hello <b>bold</b>\n\n<script>alert(1)</script>\n\n<img src=\"https://example.com/x.png\">")

        rule.onNodeWithText("Hello", substring = true).assertExists()
        assertEquals(emptyList<String>(), opened)
    }

    private val checkboxes = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)

    @Test
    fun readOnlyCheckboxesStillStateTheirRoleAndState() {
        rule.setContent { WritaTheme(darkTheme = false) { MarkdownText("- [ ] open\n- [X] done\n") } }
        rule.waitUntil(5_000) { rule.onAllNodes(checkboxes).fetchSemanticsNodes().size == 2 }

        rule.onAllNodes(checkboxes)[0].assertIsOff()
        rule.onAllNodes(checkboxes)[1].assertIsOn()
    }

    private fun preview(content: String) {
        rule.setContent {
            WritaTheme(darkTheme = false) {
                MarkdownPreview(content, Modifier.fillMaxSize().testTag("preview")) {
                    item { Text("Header row") }
                }
            }
        }
    }

    private val plainNotice =
        runBlocking { getString(Res.string.markdown_shown_as_plain_text) }

    @Test
    fun previewShowsTheHeaderAndReachesTheEndOfALongNote() {
        preview((1..2_000).joinToString("\n\n") { "Paragraph **$it**" })
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("Paragraph 1")).fetchSemanticsNodes().isNotEmpty() }

        rule.onNodeWithText("Header row").assertExists()
        rule.onNodeWithTag("preview").performScrollToNode(hasText("Paragraph 2000"))
        rule.onNodeWithText("Paragraph 2000").assertExists()
    }

    private fun assertShown(text: String) = rule.onNodeWithText(text, substring = true).assertExists()

    @Test
    fun simpleHtmlIsDrawnAndOtherTagsStayAsText() {
        show("One<br>two H<sub>2</sub>O <u>under</u> <span>kept</span><!-- gone -->")

        assertShown("One\ntwo H2O under <span>kept</span>")
        rule.onNodeWithText("gone", substring = true).assertDoesNotExist()
    }

    @Test
    fun aDetailsBlockShowsItsSummaryAndContent() {
        show("<details>\n<summary>More here</summary>\n\nThe **hidden** part\n\n</details>")

        assertShown("More here")
        assertShown("The hidden part")
        rule.onNodeWithText("<", substring = true).assertDoesNotExist()
    }

    @Test
    fun calloutsShowTheirTitleAndText() {
        show("> [!info] With a title\n> Said **here**.\n\n> [!bug]-\n> Folded text\n\n> [!NOTE]\n> From GitHub")

        assertShown("With a title")
        assertShown("Said here.")
        assertShown("Bug")
        assertShown("Folded text")
        assertShown("From GitHub")
        rule.onNodeWithText("[!", substring = true).assertDoesNotExist()
    }

    @Test
    fun footnotesAreNumberedAndTheirDefinitionsListed() {
        show("Word[^long] and[^2].\n\n[^long]: The **first** note\n[^2]: Second")

        assertShown("Word1 and2.")
        assertShown("1. The first note")
        assertShown("2. Second")
        rule.onNodeWithText("[^", substring = true).assertDoesNotExist()
    }

    @Test
    fun aOneWordFootnoteIsStillShown() {
        show("Word[^1].\n\n[^1]: Oneword")

        assertShown("Word1.")
        assertShown("1. Oneword")
    }

    @Test
    fun mathsKeepsItsDollarsAndSoDoesMoney() {
        show("Energy \$e = mc^2\$, bills $100 and $50.\n\n==marked==")

        assertShown("Energy \$e = mc^2\$, bills $100 and $50.")
        assertShown("marked")
    }

    @Test
    fun codeInAnAddedLanguageStaysAsWritten() {
        show("```json\n{\"a\": 1}\n```")

        assertShown("{\"a\": 1}")
    }

    @Test
    fun everyKindOfTaskBoxToggles() {
        val content = "* [ ] star\n\n+ [ ] plus\n\n1. [ ] ordered\n"
        val toggled = mutableListOf<Int>()
        rule.setContent { WritaTheme(darkTheme = false) { MarkdownText(content, onTaskToggle = { toggled += it }) } }
        val boxes = SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState)
        rule.waitUntil(5_000) { rule.onAllNodes(boxes).fetchSemanticsNodes().size == 3 }

        repeat(3) { rule.onAllNodes(boxes)[it].performClick() }

        assertEquals(
            listOf(content.indexOf("[ ] star"), content.indexOf("[ ] plus"), content.indexOf("[ ] ordered")),
            toggled,
        )
    }

    @Test
    fun frontMatterShowsAsABoxOfPropertiesNotAsAHeading() {
        preview("---\ntitle: A\nstate: draft\n---\n\nThe text")
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("The text")).fetchSemanticsNodes().isNotEmpty() }

        rule.onNodeWithText("title: A\nstate: draft").assertExists()
        rule.onAllNodes(isHeading()).fetchSemanticsNodes().let { assertEquals(0, it.size) }
    }

    @Test
    fun aLinkToAHeadingScrollsThePreviewToIt() {
        val filler = (1..60).joinToString("\n\n") { "Paragraph $it" }
        preview("[Down](#the-end-2) and [[#The end: 2]]\n\n$filler\n\n## The end: 2\n\nLast words")
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("Down", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Last words").assertDoesNotExist()

        rule.onNodeWithText("Down", substring = true).performFirstLinkClick()

        rule.waitUntil(5_000) { rule.onAllNodes(hasText("Last words")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("The end: 2").assertExists()
    }

    @Test
    fun aNoteOverTheLengthLimitIsShownAsPlainText() {
        preview("**start** " + "x".repeat(MarkdownLimits.MAX_FORMATTED_CHARS))

        rule.onNodeWithText(plainNotice).assertExists()
        rule.onNodeWithText("**start**", substring = true).assertExists()
    }

    @Test
    fun aNoteWithOneHugeBlockIsShownAsPlainText() {
        preview((1..3_000).joinToString("\n") { "- item $it" })
        rule.waitUntil(5_000) { rule.onAllNodes(hasText(plainNotice)).fetchSemanticsNodes().isNotEmpty() }

        rule.onNodeWithText("Header row").assertExists()
    }
}

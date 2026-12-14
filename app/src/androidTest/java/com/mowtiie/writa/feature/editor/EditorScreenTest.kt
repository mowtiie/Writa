package com.mowtiie.writa.feature.editor

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.test.withKeysDown
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.mowtiie.writa.core.ui.markdown.LocalRenderMarkdown
import com.mowtiie.writa.core.ui.theme.WritaTheme
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.editor_discard
import com.mowtiie.writa.shared.generated.resources.editor_discard_title
import com.mowtiie.writa.shared.generated.resources.editor_error_empty_title
import com.mowtiie.writa.shared.generated.resources.editor_format_bold
import com.mowtiie.writa.shared.generated.resources.editor_format_checklist
import com.mowtiie.writa.shared.generated.resources.editor_format_code
import com.mowtiie.writa.shared.generated.resources.editor_format_heading
import com.mowtiie.writa.shared.generated.resources.editor_format_indent
import com.mowtiie.writa.shared.generated.resources.editor_format_italic
import com.mowtiie.writa.shared.generated.resources.editor_format_link
import com.mowtiie.writa.shared.generated.resources.editor_format_list
import com.mowtiie.writa.shared.generated.resources.editor_format_numbered_list
import com.mowtiie.writa.shared.generated.resources.editor_format_outdent
import com.mowtiie.writa.shared.generated.resources.editor_format_quote
import com.mowtiie.writa.shared.generated.resources.editor_format_strikethrough
import com.mowtiie.writa.shared.generated.resources.editor_format_table
import com.mowtiie.writa.shared.generated.resources.editor_heading_level
import com.mowtiie.writa.shared.generated.resources.editor_heading_none
import com.mowtiie.writa.shared.generated.resources.editor_hint_content
import com.mowtiie.writa.shared.generated.resources.editor_hint_title
import com.mowtiie.writa.shared.generated.resources.editor_keep_editing
import com.mowtiie.writa.shared.generated.resources.editor_loading
import com.mowtiie.writa.shared.generated.resources.editor_menu_archive
import com.mowtiie.writa.shared.generated.resources.editor_menu_delete
import com.mowtiie.writa.shared.generated.resources.editor_menu_pin
import com.mowtiie.writa.shared.generated.resources.editor_menu_save
import com.mowtiie.writa.shared.generated.resources.editor_menu_tags
import com.mowtiie.writa.shared.generated.resources.editor_menu_unarchive
import com.mowtiie.writa.shared.generated.resources.editor_menu_unpin
import com.mowtiie.writa.shared.generated.resources.editor_mode_edit
import com.mowtiie.writa.shared.generated.resources.editor_mode_preview
import com.mowtiie.writa.shared.generated.resources.editor_mode_write
import com.mowtiie.writa.shared.generated.resources.editor_preview_empty
import com.mowtiie.writa.shared.generated.resources.editor_redo
import com.mowtiie.writa.shared.generated.resources.editor_save_failed
import com.mowtiie.writa.shared.generated.resources.editor_tags_create
import com.mowtiie.writa.shared.generated.resources.editor_tags_empty
import com.mowtiie.writa.shared.generated.resources.editor_tags_search
import com.mowtiie.writa.shared.generated.resources.editor_tags_title
import com.mowtiie.writa.shared.generated.resources.editor_title_edit
import com.mowtiie.writa.shared.generated.resources.editor_title_new
import com.mowtiie.writa.shared.generated.resources.editor_unavailable
import com.mowtiie.writa.shared.generated.resources.editor_undo
import com.mowtiie.writa.shared.generated.resources.markdown_shown_as_plain_text
import com.mowtiie.writa.shared.generated.resources.navigate_up
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.notes_menu_more
import com.mowtiie.writa.shared.generated.resources.notes_menu_search
import com.mowtiie.writa.shared.generated.resources.notes_search_close
import com.mowtiie.writa.shared.generated.resources.notes_trash_confirm_title
import com.mowtiie.writa.shared.generated.resources.table_insert
import com.mowtiie.writa.shared.generated.resources.tag_expand
import com.mowtiie.writa.text
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EditorScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private var state by mutableStateOf(EditorUiState())
    private val calls = mutableListOf<String>()
    private val modes = mutableListOf<EditorMode>()
    private val events = Channel<EditorEvent>(Channel.BUFFERED)

    private val actions =
        EditorActions(
            onTitleChange = { state = state.copy(draft = state.draft.copy(title = it)) },
            onContentChange = { state = state.copy(draft = state.draft.copy(content = it)) },
            onContentSelectionChange = { state = state.copy(contentSelection = it) },
            onModeChange = {
                modes += it
                state = state.copy(mode = it)
            },
            onPinToggle = { calls += "pin" },
            onTagInputChange = { state = state.copy(tagInput = it) },
            onTagCommit = { calls += "commit" },
            onTagToggle = { calls += "toggle:$it" },
            onTagPickerOpened = { calls += "pickerOpened" },
            onTagPickerClosed = { calls += "pickerClosed" },
            onSave = { calls += "save" },
            onArchiveToggle = { calls += "archive" },
            onTrash = { calls += "trash" },
            onMessageShown = {
                calls += "shown"
                state = state.copy(message = null)
            },
            onClose = { calls += "close" },
        )

    private fun show(initial: EditorUiState = EditorUiState()) {
        state = initial
        rule.setContent { WritaTheme { EditorScreen(state, actions, events.receiveAsFlow()) } }
    }

    private val existing =
        EditorUiState(isNew = false, draft = NoteDraft("Seven", "body"), original = NoteDraft("Seven", "body"))

    private val isTextField = SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText)

    /** A row of the tag picker: ticked or not. The tag chips are not, though they also say they are checkboxes. */
    private val isCheckbox =
        SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox) and
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState)

    private fun titleField() = rule.onAllNodes(isTextField)[0]

    private fun contentField() = rule.onAllNodes(isTextField)[1]

    /**
     * The tags page's search, opened from 🔍 in its top bar if it isn't open yet. The page takes the editor's place, so
     * it's the only field while the page is open.
     */
    private fun tagSearch(): SemanticsNodeInteraction {
        if (rule.onAllNodes(isTextField).fetchSemanticsNodes().isEmpty()) {
            rule.onNodeWithContentDescription(text(Res.string.notes_menu_search)).performClick()
        }
        return rule.onAllNodes(isTextField)[0]
    }

    /** Opens the tags page from the menu. Opening it is set-up, so the calls it made are cleared. */
    private fun openTagPicker() {
        rule.onNodeWithContentDescription(text(Res.string.notes_menu_more)).performClick()
        rule.onNodeWithText(text(Res.string.editor_menu_tags)).performClick()
        rule
            .onNodeWithText(
                text(Res.string.editor_tags_title),
            ).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        assertEquals(listOf("pickerOpened"), calls.takeLast(1))
        calls.clear()
    }

    // ---------------------------- what is shown ----------------------------

    private fun openMenu() = rule.onNodeWithContentDescription(text(Res.string.notes_menu_more)).performClick()

    private fun menuItem(label: StringResource) = rule.onNodeWithText(text(label))

    @Test
    fun onlySaveAndTheMenuSitInTheTopBar() {
        show(existing)

        rule.onNodeWithContentDescription(text(Res.string.editor_menu_save)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(Res.string.notes_menu_more)).assertIsDisplayed()
        for (label in listOf(Res.string.editor_menu_pin, Res.string.editor_menu_delete)) {
            rule.onAllNodesWithContentDescription(text(label)).assertCountEquals(0)
        }

        openMenu()
        for (label in listOf(
            Res.string.editor_menu_pin,
            Res.string.editor_menu_tags,
            Res.string.editor_menu_archive,
            Res.string.editor_menu_delete,
        )) {
            menuItem(label).assertIsDisplayed()
        }
    }

    @Test
    fun theTopBarButtonsShowTheirNameOnALongPress() {
        show(existing)

        rule.onNodeWithContentDescription(text(Res.string.editor_menu_save)).performTouchInput { longClick() }

        rule.onNodeWithText(text(Res.string.editor_menu_save)).assertIsDisplayed()
    }

    @Test
    fun aNewNoteHasNoDeleteOrArchive() {
        show()

        rule.onNodeWithText(text(Res.string.editor_title_new)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(Res.string.editor_menu_save)).assertIsDisplayed()
        // The menu is there for Pin and Tags, without Archive or Move to trash.
        openMenu()
        menuItem(Res.string.editor_menu_pin).assertIsDisplayed()
        menuItem(Res.string.editor_menu_tags).assertIsDisplayed()
        rule.onAllNodesWithText(text(Res.string.editor_menu_archive)).assertCountEquals(0)
        rule.onAllNodesWithText(text(Res.string.editor_menu_delete)).assertCountEquals(0)
    }

    @Test
    fun anExistingNoteCanBeDeletedAndArchivedFromTheMenu() {
        show(existing)

        rule.onNodeWithText(text(Res.string.editor_title_edit)).assertIsDisplayed()
        openMenu()
        menuItem(Res.string.editor_menu_delete).assertIsDisplayed()
        menuItem(Res.string.editor_menu_archive).performClick()

        assertEquals(listOf("archive"), calls)
    }

    @Test
    fun anArchivedNoteOffersUnarchive() {
        show(existing.copy(archived = true))

        rule.onNodeWithContentDescription(text(Res.string.notes_menu_more)).performClick()

        rule.onNodeWithText(text(Res.string.editor_menu_unarchive)).assertIsDisplayed()
    }

    @Test
    fun theFieldsShowTheDraft() {
        show(existing)

        titleField().assert(hasText("Seven", substring = true))
        contentField().assert(hasText("body", substring = true))
    }

    @Test
    fun theTitleIsMarkedAsAHeading() {
        show()

        rule
            .onNodeWithText(text(Res.string.editor_title_new))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    // ---------------------------- preview ----------------------------

    private val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    @Test
    fun previewShowsTheFormattedNoteAndWriteBringsTheFieldsBack() {
        show(existing.copy(draft = NoteDraft("Seven", "# Plan\n\nSome **bold** text", listOf("work"))))

        rule.onNodeWithContentDescription(text(Res.string.editor_mode_preview)).performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Plan").fetchSemanticsNodes().isNotEmpty() }

        rule.onAllNodes(isTextField).assertCountEquals(0)
        rule.onNodeWithText("Seven").assert(heading)
        rule.onNodeWithText("Plan").assert(heading)
        rule.onNodeWithText("Some bold text").assertIsDisplayed()
        rule.onAllNodesWithText("**", substring = true).assertCountEquals(0)
        rule.onNodeWithText("#work").assertIsDisplayed()

        rule.onNodeWithContentDescription(text(Res.string.editor_mode_edit)).performClick()

        contentField().assert(hasText("# Plan", substring = true))
    }

    @Test
    fun anEmptyNoteSaysThereIsNothingToPreview() {
        show()

        rule.onNodeWithContentDescription(text(Res.string.editor_mode_preview)).performClick()

        rule.onNodeWithText(text(Res.string.editor_preview_empty)).assertIsDisplayed()
    }

    @Test
    fun aNoteTooDeepToFormatIsShownAsPlainText() {
        show(existing.copy(draft = NoteDraft("Deep", ">".repeat(100) + " bottom")))

        rule.onNodeWithContentDescription(text(Res.string.editor_mode_preview)).performClick()
        rule.waitUntil(5_000) {
            rule
                .onAllNodesWithText(
                    runBlocking {
                        getString(Res.string.markdown_shown_as_plain_text)
                    },
                ).fetchSemanticsNodes()
                .isNotEmpty()
        }

        rule.onNodeWithText("bottom", substring = true).assertIsDisplayed()
    }

    @Test
    fun theTopBarsToggleSwitchesBetweenWriteAndPreviewAndReportsIt() {
        show(existing.copy(draft = NoteDraft("Seven", "Some **bold** text")))
        rule.onAllNodesWithText(text(Res.string.editor_mode_write)).assertCountEquals(0) // no tabs

        rule.onNodeWithContentDescription(text(Res.string.editor_mode_preview)).performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithText("Some bold text").fetchSemanticsNodes().isNotEmpty() }
        assertEquals(EditorMode.Preview, modes.last())
        rule.onAllNodes(isTextField).assertCountEquals(0)

        rule.onNodeWithContentDescription(text(Res.string.editor_mode_edit)).performClick()
        rule.waitForIdle()
        assertEquals(EditorMode.Write, modes.last())
        contentField().assertIsDisplayed()
    }

    @Test
    fun aRestoredEditorOpensOnThePageItWasOn() {
        show(existing.copy(mode = EditorMode.Preview, draft = NoteDraft("Seven", "Some **bold** text")))

        rule.waitUntil(5_000) { rule.onAllNodesWithText("Some bold text").fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodes(isTextField).assertCountEquals(0)
    }

    // ---------------------------- markdown turned off ----------------------------

    private fun showPlain(initial: EditorUiState) {
        state = initial
        rule.setContent {
            CompositionLocalProvider(LocalRenderMarkdown provides false) {
                WritaTheme { EditorScreen(state, actions, events.receiveAsFlow()) }
            }
        }
    }

    @Test
    fun withMarkdownOffThereIsNoPreviewOrToolbar() {
        showPlain(existing.copy(draft = NoteDraft("Seven", "**not bold**")))

        rule.onAllNodesWithContentDescription(text(Res.string.editor_mode_preview)).assertCountEquals(0)
        rule.onAllNodesWithContentDescription(text(Res.string.editor_format_bold)).assertCountEquals(0)
        contentField().assert(hasText("**not bold**"))
    }

    @Test
    fun withMarkdownOffEnterIsJustALineBreak() {
        showPlain(existing.copy(draft = NoteDraft("Seven", "")))

        contentField().performTextInput("- milk")
        contentField().performTextInput("\n")
        rule.waitForIdle()

        assertEquals("- milk\n", state.draft.content)
    }

    @Test
    fun withMarkdownOffASavedPreviewPageOpensOnTheFields() {
        showPlain(existing.copy(mode = EditorMode.Preview, draft = NoteDraft("Seven", "text")))

        contentField().assertIsDisplayed()
    }

    // ---------------------------- task lists ----------------------------

    private val checkboxes = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)

    private fun previewWithTasks(content: String) {
        show(existing.copy(draft = NoteDraft("Seven", content), original = NoteDraft("Seven", content)))
        rule.onNodeWithContentDescription(text(Res.string.editor_mode_preview)).performClick()
        rule.waitUntil(5_000) { rule.onAllNodes(checkboxes).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun tappingACheckboxInThePreviewFlipsOnlyItsMarkAndCountsAsAnEdit() {
        val content = "- [ ] milk  \n    * [X] eggs\n+ [ ] bread"
        previewWithTasks(content)

        rule.onAllNodes(checkboxes)[0].performClick()
        rule.waitForIdle()

        assertEquals("- [x] milk  \n    * [X] eggs\n+ [ ] bread", state.draft.content)
        assertTrue(state.hasUnsavedChanges)
        rule.onAllNodes(checkboxes)[0].assertIsOn()

        rule.onAllNodes(checkboxes)[1].performClick()
        rule.onAllNodes(checkboxes)[2].performClick()
        rule.waitForIdle()

        assertEquals("- [x] milk  \n    * [ ] eggs\n+ [x] bread", state.draft.content)
    }

    @Test
    fun aCheckboxCanBeHitJustOutsideTheBoxItDraws() {
        previewWithTasks("- [ ] milk")

        // 12 dp left of the drawn box: inside the 48 dp touch area Compose gives small tappable elements.
        rule.onAllNodes(checkboxes)[0].performTouchInput {
            click(Offset(-12.dp.toPx(), centerY))
        }
        rule.waitForIdle()

        assertEquals("- [x] milk", state.draft.content)
    }

    @Test
    fun aToggledCheckboxShowsInTheWritePage() {
        previewWithTasks("- [ ] milk")

        rule.onAllNodes(checkboxes)[0].performClick()
        rule.onNodeWithContentDescription(text(Res.string.editor_mode_edit)).performClick()

        contentField().assert(hasText("- [x] milk"))
    }

    // ---------------------------- formatting ----------------------------

    /** The toolbar shows only while the text is being edited. */
    private fun focusContent() = contentField().requestFocus()

    @Test
    fun theToolbarShowsOnlyWhileTheTextHasFocus() {
        show(existing.copy(draft = NoteDraft("Seven", "Buy milk")))
        rule.onAllNodesWithContentDescription(text(Res.string.editor_format_bold)).assertCountEquals(0)

        focusContent()
        rule.onNodeWithContentDescription(text(Res.string.editor_format_bold)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(Res.string.editor_undo)).assertIsDisplayed()

        rule.onAllNodes(isTextField)[0].requestFocus()
        rule.onAllNodesWithContentDescription(text(Res.string.editor_format_bold)).assertCountEquals(0)
    }

    @Test
    fun aToolbarButtonKeepsTheToolbarAndTheTextFocused() {
        show(existing.copy(draft = NoteDraft("Seven", "Buy milk now"), contentSelection = TextRange(4, 8)))
        focusContent()

        format(Res.string.editor_format_italic)
        rule.waitForIdle()

        rule.onNodeWithContentDescription(text(Res.string.editor_format_bold)).assertIsDisplayed()
        contentField().assertIsFocused()
    }

    @Test
    fun aKeyboardUserCanMoveFromTheTextIntoTheToolbar() {
        state = existing.copy(draft = NoteDraft("Seven", "Buy milk"))
        lateinit var inputMode: InputModeManager
        rule.setContent {
            inputMode = LocalInputModeManager.current
            WritaTheme { EditorScreen(state, actions, events.receiveAsFlow()) }
        }
        // Buttons only take focus from a keyboard.
        rule.runOnIdle { inputMode.requestInputMode(InputMode.Keyboard) }
        focusContent()

        rule.onNodeWithContentDescription(text(Res.string.editor_format_bold)).requestFocus()
        rule.waitForIdle()

        rule.onNodeWithContentDescription(text(Res.string.editor_format_bold)).assertIsDisplayed().assertIsFocused()
    }

    // The toolbar scrolls sideways, so a button may need bringing into view first.
    private fun format(label: StringResource) =
        rule.onNodeWithContentDescription(text(label)).performScrollTo().performClick()

    // The content field reports its text a frame after it changes, so tests wait for idle before reading `state`.

    @Test
    fun theToolbarWrapsTheSelectedText() {
        show(existing.copy(draft = NoteDraft("Seven", "Buy milk now"), contentSelection = TextRange(4, 8)))
        focusContent()

        format(Res.string.editor_format_bold)
        rule.waitForIdle()

        assertEquals("Buy **milk** now", state.draft.content)
        assertEquals(TextRange(6, 10), state.contentSelection)
    }

    @Test
    fun aHardwareKeyboardsFormattingKeysFormatTheText() {
        show(existing.copy(draft = NoteDraft("Seven", "Buy milk now"), contentSelection = TextRange(4, 8)))
        focusContent()

        contentField().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.B) } }
        rule.waitForIdle()
        assertEquals("Buy **milk** now", state.draft.content)

        contentField().performKeyInput { withKeysDown(listOf(Key.CtrlLeft, Key.AltLeft)) { pressKey(Key.One) } }
        rule.waitForIdle()
        assertEquals("# Buy **milk** now", state.draft.content)
    }

    @Test
    fun theToolbarWithNothingSelectedLeavesTheCursorBetweenTheMarkers() {
        show(existing.copy(draft = NoteDraft("Seven", ""), contentSelection = TextRange(0)))
        focusContent()

        format(Res.string.editor_format_bold)
        contentField().performTextInput("milk")
        rule.waitForIdle()

        assertEquals("**milk**", state.draft.content)
    }

    @Test
    fun theHeadingButtonStepsThroughLevelsAndSaysWhichOne() {
        show(existing.copy(draft = NoteDraft("Seven", "Shopping"), contentSelection = TextRange(0)))
        focusContent()
        val heading = rule.onNodeWithContentDescription(text(Res.string.editor_format_heading))

        heading.assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text(Res.string.editor_heading_none)),
        )
        format(Res.string.editor_format_heading)
        format(Res.string.editor_format_heading)
        rule.waitForIdle()

        assertEquals("## Shopping", state.draft.content)
        heading.assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.StateDescription,
                text(Res.string.editor_heading_level, 2),
            ),
        )
    }

    // Undo and redo sit outside the scrolling part of the toolbar, so they're tapped without scrolling.
    private fun history(label: StringResource) = rule.onNodeWithContentDescription(text(label))

    @Test
    fun undoAndRedoStartOffWithNoHistory() {
        show(existing.copy(draft = NoteDraft("Seven", "Buy milk")))
        focusContent()

        history(Res.string.editor_undo).assertIsNotEnabled()
        history(Res.string.editor_redo).assertIsNotEnabled()
    }

    @Test
    fun undoRevertsAToolbarActionInOneStepAndRedoReappliesIt() {
        show(existing.copy(draft = NoteDraft("Seven", "Buy milk now"), contentSelection = TextRange(4, 8)))
        focusContent()

        format(Res.string.editor_format_bold)
        history(Res.string.editor_undo).performClick()
        rule.waitForIdle()

        assertEquals("Buy milk now", state.draft.content)
        assertEquals(TextRange(4, 8), state.contentSelection)
        history(Res.string.editor_undo).assertIsNotEnabled()

        history(Res.string.editor_redo).performClick()
        rule.waitForIdle()

        assertEquals("Buy **milk** now", state.draft.content)
        history(Res.string.editor_redo).assertIsNotEnabled()
    }

    @Test
    fun undoRevertsTyping() {
        show(existing.copy(draft = NoteDraft("Seven", "Buy"), contentSelection = TextRange(3)))
        focusContent()

        contentField().performTextInput(" milk")
        rule.waitForIdle()
        history(Res.string.editor_undo).performClick()
        rule.waitForIdle()

        assertEquals("Buy", state.draft.content)
    }

    @Test
    fun indentAndOutdentAreOffAwayFromAList() {
        show(existing.copy(draft = NoteDraft("Seven", "plain"), contentSelection = TextRange(2)))
        focusContent()

        rule.onNodeWithContentDescription(text(Res.string.editor_format_indent)).assertIsNotEnabled()
        rule.onNodeWithContentDescription(text(Res.string.editor_format_outdent)).assertIsNotEnabled()
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun tabAndShiftTabIndentAndOutdentAListItem() {
        show(existing.copy(draft = NoteDraft("Seven", "- milk\n- eggs"), contentSelection = TextRange(13)))
        focusContent()

        contentField().requestFocus()
        contentField().performKeyInput { pressKey(Key.Tab) }
        rule.waitForIdle()
        assertEquals("- milk\n  - eggs", state.draft.content)

        contentField().performKeyInput {
            withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) }
        }
        rule.waitForIdle()
        assertEquals("- milk\n- eggs", state.draft.content)
    }

    @Test
    fun everyToolbarButtonIsLabelledAndChangesTheContent() {
        val buttons =
            listOf(
                Res.string.editor_format_bold,
                Res.string.editor_format_italic,
                Res.string.editor_format_strikethrough,
                Res.string.editor_format_heading,
                Res.string.editor_format_list,
                Res.string.editor_format_numbered_list,
                Res.string.editor_format_checklist,
                // The content is a checklist item by now, so both have a list line to act on.
                Res.string.editor_format_indent,
                Res.string.editor_format_outdent,
                Res.string.editor_format_quote,
                Res.string.editor_format_code,
                Res.string.editor_format_link,
                Res.string.editor_format_table,
            )
        show(existing.copy(draft = NoteDraft("Seven", "")))
        focusContent()

        for (button in buttons) {
            val before = state.draft.content
            format(button)
            rule.waitForIdle()
            // Table asks how big first.
            if (button == Res.string.editor_format_table) {
                rule.onNodeWithText(text(Res.string.table_insert)).performClick()
                rule.waitForIdle()
            }
            assertTrue(text(button), state.draft.content != before)
        }
    }

    @Test
    fun enterInAListContinuesItAndEnterOnAnEmptyItemEndsIt() {
        show(existing.copy(draft = NoteDraft("Seven", "")))

        contentField().performTextInput("- milk")
        contentField().performTextInput("\n")
        rule.waitForIdle()

        assertEquals("- milk\n- ", state.draft.content)

        contentField().performTextInput("\n")
        rule.waitForIdle()

        assertEquals("- milk\n", state.draft.content)
    }

    // ---------------------------- actions ----------------------------

    @Test
    fun typingReachesTheTitleAndTheContent() {
        show()

        titleField().performTextInput("Groceries")
        contentField().performTextInput("milk")
        rule.waitForIdle()

        assertEquals("Groceries", state.draft.title)
        assertEquals("milk", state.draft.content)
    }

    @Test
    fun saveAndPinDoWhatTheySay() {
        show()

        rule.onNodeWithContentDescription(text(Res.string.editor_menu_save)).performClick()
        openMenu()
        menuItem(Res.string.editor_menu_pin).performClick()

        assertEquals(listOf("save", "pin"), calls)
    }

    @Test
    fun aPinnedNoteOffersToUnpinIt() {
        show(EditorUiState(draft = NoteDraft(pinned = true)))

        openMenu()
        menuItem(Res.string.editor_menu_unpin).assertIsDisplayed()
    }

    @Test
    fun whileSavingTheSaveAndDeleteButtonsAreDisabled() {
        show(existing.copy(isSaving = true))

        rule.onNodeWithContentDescription(text(Res.string.editor_menu_save)).assertIsNotEnabled()
        openMenu()
        menuItem(Res.string.editor_menu_delete).assertIsNotEnabled()
        menuItem(Res.string.editor_menu_archive).assertIsNotEnabled()
    }

    @Test
    fun aMissingTitleShowsOnTheFieldAsTextAndAsASemanticError() {
        show(EditorUiState(titleMissing = true))

        rule.onNodeWithText(text(Res.string.editor_error_empty_title)).assertIsDisplayed()
        titleField().assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error))
    }

    // ---------------------------- tags ----------------------------

    @Test
    fun theNotesTagsShowAsALineThatOpensTheTagsPage() {
        show(EditorUiState(draft = NoteDraft(tags = listOf("home", "work"))))

        rule.onNodeWithText("#home  #work").performClick()

        assertEquals(listOf("pickerOpened"), calls)
        rule.onNodeWithText(text(Res.string.editor_tags_title)).assertIsDisplayed()
    }

    @Test
    fun withoutTagsTheEditorHasJustTheTitleAndTheContent() {
        show()

        rule.onAllNodes(isTextField).assertCountEquals(2)
        rule.onAllNodesWithText("#", substring = true).assertCountEquals(0)
    }

    @Test
    fun theFieldsAreLabelledForScreenReaders() {
        show()

        titleField().assert(hasContentDescription(text(Res.string.editor_hint_title)))
        contentField().assert(hasContentDescription(text(Res.string.editor_hint_content)))
    }

    @Test
    fun theContentKeepsItsUndoHistoryAcrossTheTagsPage() {
        show(existing.copy(draft = NoteDraft("Seven", "Buy"), contentSelection = TextRange(3)))
        contentField().performTextInput(" milk")
        rule.waitForIdle()

        openTagPicker()
        rule.onNodeWithContentDescription(text(Res.string.navigate_up)).performClick()
        // Back in the editor, the toolbar is there again once the text is.
        focusContent()
        rule.onNodeWithContentDescription(text(Res.string.editor_undo)).performClick()
        rule.waitForIdle()

        assertEquals("Buy", state.draft.content)
    }

    @Test
    fun thePickerTicksTagsOnAndOff() {
        show(EditorUiState(draft = NoteDraft(tags = listOf("Home")), knownTags = listOf("Home", "Work")))
        openTagPicker()

        rule.onNode(hasText("Home") and isCheckbox).assertIsOn()
        rule.onNode(hasText("Work") and isCheckbox).performClick()

        assertEquals(listOf("toggle:Work"), calls)
    }

    @Test
    fun thePickerIsATreeAndAClosedBranchOpensFromItsChevron() {
        show(EditorUiState(knownTags = listOf("work/plans")))
        openTagPicker()
        rule.onAllNodesWithText("plans").assertCountEquals(0)

        rule.onNodeWithContentDescription(text(Res.string.tag_expand), useUnmergedTree = true).performClick()
        rule.onNode(hasText("plans") and isCheckbox).performClick()

        assertEquals(listOf("toggle:work/plans"), calls)
    }

    @Test
    fun theBranchHoldingTheNotesTagStartsOpen() {
        show(EditorUiState(draft = NoteDraft(tags = listOf("work/plans")), knownTags = listOf("work/plans")))
        openTagPicker()

        rule.onNode(hasText("plans") and isCheckbox).assertIsOn()
        rule.onNode(hasText("work") and isCheckbox).assertIsOff()
    }

    @Test
    fun typingANewNameOffersToCreateIt() {
        show(EditorUiState(knownTags = listOf("Home")))
        openTagPicker()

        tagSearch().performTextInput("garden")
        rule.onNodeWithText(text(Res.string.editor_tags_create, "garden")).performClick()

        assertEquals(listOf("commit"), calls)
    }

    @Test
    fun theKeyboardDoneKeyAddsTheTypedTag() {
        show()
        openTagPicker()

        tagSearch().performTextInput("home")
        tagSearch().performImeAction()

        assertEquals("home", state.tagInput)
        assertEquals(listOf("commit"), calls)
    }

    @Test
    fun aNoteWithManyTagsCanStillTickMore() {
        val many = (1..25).map { "t$it" }
        show(EditorUiState(draft = NoteDraft(tags = many), knownTags = many + "extra"))
        openTagPicker()

        rule.onNodeWithTag(TAG_CHOICES).performScrollToNode(hasText("extra"))
        rule.onNode(hasText("extra") and isCheckbox).assertIsEnabled().performClick()

        assertEquals(listOf("toggle:extra"), calls)
    }

    @Test
    fun theSearchOpensInTheTopBarAndClosingItClearsIt() {
        show(EditorUiState(knownTags = listOf("Home")))
        openTagPicker()
        rule.onAllNodes(isTextField).assertCountEquals(0)
        rule.onNodeWithText(text(Res.string.editor_tags_title)).assertIsDisplayed()

        tagSearch().performTextInput("gar")
        rule.onNodeWithText(text(Res.string.editor_tags_search)).assertDoesNotExist()
        rule.onNodeWithContentDescription(text(Res.string.notes_search_close)).performClick()

        rule.onAllNodes(isTextField).assertCountEquals(0)
        assertEquals("", state.tagInput)
        rule.onNodeWithText(text(Res.string.editor_tags_title)).assertIsDisplayed()
    }

    @Test
    fun withoutAnyTagsThePickerExplainsHowToMakeOne() {
        show()
        openTagPicker()

        rule.onNodeWithText(text(Res.string.editor_tags_empty)).assertIsDisplayed()
    }

    @Test
    fun theBackArrowClosesTheTagsPageAndDropsItsSearch() {
        show()
        openTagPicker()

        rule.onNodeWithContentDescription(text(Res.string.navigate_up)).performClick()

        assertTrue(calls.contains("pickerClosed"))
        rule.onNodeWithText(text(Res.string.editor_title_new)).assertIsDisplayed()
        // Leaving the tags page doesn't leave the note.
        assertTrue("close" !in calls)
    }

    // ---------------------------- leaving ----------------------------

    @Test
    fun leavingWithoutChangesClosesAtOnce() {
        show(existing)

        rule.onNodeWithContentDescription(text(Res.string.navigate_up)).performClick()

        assertEquals(listOf("close"), calls)
    }

    @Test
    fun leavingWithChangesAsksFirstAndKeepEditingStays() {
        show(existing.copy(draft = NoteDraft("Seven!", "body")))

        rule.onNodeWithContentDescription(text(Res.string.navigate_up)).performClick()
        rule.onNodeWithText(text(Res.string.editor_discard_title)).assertIsDisplayed()
        assertTrue(calls.isEmpty())

        rule.onNodeWithText(text(Res.string.editor_keep_editing)).performClick()

        assertTrue(calls.isEmpty())
        rule.onAllNodesWithText(text(Res.string.editor_discard_title)).assertCountEquals(0)
    }

    @Test
    fun discardingTheChangesCloses() {
        show(existing.copy(draft = NoteDraft("Seven!", "body")))

        rule.onNodeWithContentDescription(text(Res.string.navigate_up)).performClick()
        rule.onNodeWithText(text(Res.string.editor_discard)).performClick()

        assertEquals(listOf("close"), calls)
    }

    @Test
    fun movingToTheTrashAsksFirst() {
        show(existing)

        openMenu()
        menuItem(Res.string.editor_menu_delete).performClick()
        rule.onNodeWithText(text(Res.string.notes_trash_confirm_title)).assertIsDisplayed()
        assertTrue(calls.isEmpty())

        rule.onNodeWithText(text(Res.string.editor_menu_delete)).performClick()

        assertEquals(listOf("trash"), calls)
    }

    @Test
    fun cancellingTheTrashConfirmationDoesNothing() {
        show(existing)

        openMenu()
        menuItem(Res.string.editor_menu_delete).performClick()
        rule.onNodeWithText(text(Res.string.notes_confirm_cancel)).performClick()

        assertTrue(calls.isEmpty())
    }

    @Test
    fun theCloseEventClosesTheScreen() {
        show()

        events.trySend(EditorEvent.Close)
        rule.waitForIdle()

        assertEquals(listOf("close"), calls)
    }

    // ---------------------------- states ----------------------------

    @Test
    fun whileTheNoteLoadsNoFormIsShown() {
        show(EditorUiState(load = EditorLoad.Loading, isNew = false))

        rule.onNodeWithText(text(Res.string.editor_loading)).assertIsDisplayed()
        rule.onAllNodes(isTextField).assertCountEquals(0)
        rule.onAllNodesWithContentDescription(text(Res.string.editor_menu_save)).assertCountEquals(0)
    }

    @Test
    fun aNoteThatCannotBeOpenedSaysSoAndCanBeLeft() {
        show(EditorUiState(load = EditorLoad.Unavailable, isNew = false))

        rule.onNodeWithText(text(Res.string.editor_unavailable)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(Res.string.navigate_up)).performClick()

        assertEquals(listOf("close"), calls)
    }

    @Test
    fun aFailureIsAnnouncedOnceAndThenCleared() {
        show(EditorUiState(message = EditorMessage.SaveFailed))

        rule.onNodeWithText(text(Res.string.editor_save_failed)).assertIsDisplayed()
        rule.waitUntil(timeoutMillis = SNACKBAR_WAIT_MS) { calls == listOf("shown") }

        assertEquals(listOf("shown"), calls)
    }

    @Test
    fun theContentFieldIsReachableByScrolling() {
        show()

        contentField().performScrollTo().assertIsDisplayed()
    }

    private companion object {
        const val SNACKBAR_WAIT_MS = 10_000L
    }
}

package com.mowtiie.writa.feature.tags

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.platform.app.InstrumentationRegistry
import com.mowtiie.writa.core.ui.theme.WritaTheme
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.drawer_open
import com.mowtiie.writa.shared.generated.resources.notes_confirm_cancel
import com.mowtiie.writa.shared.generated.resources.notes_menu_search
import com.mowtiie.writa.shared.generated.resources.notes_menu_sort
import com.mowtiie.writa.shared.generated.resources.notes_search_close
import com.mowtiie.writa.shared.generated.resources.tag_change_failed
import com.mowtiie.writa.shared.generated.resources.tag_collapse
import com.mowtiie.writa.shared.generated.resources.tag_collapsed
import com.mowtiie.writa.shared.generated.resources.tag_delete
import com.mowtiie.writa.shared.generated.resources.tag_delete_branch
import com.mowtiie.writa.shared.generated.resources.tag_delete_level
import com.mowtiie.writa.shared.generated.resources.tag_delete_title
import com.mowtiie.writa.shared.generated.resources.tag_expand
import com.mowtiie.writa.shared.generated.resources.tag_level
import com.mowtiie.writa.shared.generated.resources.tag_merge_confirm
import com.mowtiie.writa.shared.generated.resources.tag_merge_title
import com.mowtiie.writa.shared.generated.resources.tag_move_under_itself
import com.mowtiie.writa.shared.generated.resources.tag_new
import com.mowtiie.writa.shared.generated.resources.tag_new_create
import com.mowtiie.writa.shared.generated.resources.tag_new_exists
import com.mowtiie.writa.shared.generated.resources.tag_note_count
import com.mowtiie.writa.shared.generated.resources.tag_pin
import com.mowtiie.writa.shared.generated.resources.tag_pinned
import com.mowtiie.writa.shared.generated.resources.tag_rename
import com.mowtiie.writa.shared.generated.resources.tag_rename_title
import com.mowtiie.writa.shared.generated.resources.tag_rename_under
import com.mowtiie.writa.shared.generated.resources.tag_unpin
import com.mowtiie.writa.shared.generated.resources.tags_archived
import com.mowtiie.writa.shared.generated.resources.tags_empty
import com.mowtiie.writa.shared.generated.resources.tags_empty_search
import com.mowtiie.writa.shared.generated.resources.tags_search_hint
import com.mowtiie.writa.shared.generated.resources.tags_sort_least_used
import com.mowtiie.writa.shared.generated.resources.tags_sort_name_az
import com.mowtiie.writa.shared.generated.resources.tags_sort_title
import com.mowtiie.writa.shared.generated.resources.tags_title
import com.mowtiie.writa.shared.generated.resources.tags_trashed
import com.mowtiie.writa.text
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class TagsScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val calls = mutableListOf<String>()
    private var succeed = true
    private var state by mutableStateOf(
        TagsUiState(
            tags = listOf(TagEntry(TagSummary("home", 3, 1, 1)), TagEntry(TagSummary("work", 2, 0, 0))),
            isLoaded = true,
            allTags = listOf("home", "work"),
        ),
    )

    private fun show() {
        rule.setContent {
            WritaTheme {
                TagsScreen(
                    state = state,
                    actions =
                        TagsActions(
                            rename = { from, to ->
                                calls += "rename:$from:$to"
                                succeed
                            },
                            delete = { tag, keepUnder ->
                                calls += if (keepUnder) "delete:$tag:keep" else "delete:$tag"
                                succeed
                            },
                            onSearchOpen = { calls += "searchOpen" },
                            onSearchChange = { calls += "search:$it" },
                            onSearchClose = { calls += "searchClose" },
                            onSortSelected = { calls += "sort:$it" },
                            onToggle = { tag, open -> calls += "toggle:$tag:$open" },
                            onPin = { tag, pinned -> calls += "pin:$tag:$pinned" },
                        ),
                    navigation =
                        TagsNavigation(
                            onOpenTag = { calls += "open:$it" },
                            onOpenDrawer = { calls += "drawer" },
                            onNewTagNote = { calls += "newTag:$it" },
                        ),
                )
            }
        }
    }

    private fun tagRow(name: String) = rule.onNode(hasText(name) and hasClickAction())

    private fun swipeOpen(name: String) {
        tagRow(name).performTouchInput { swipeLeft(startX = right - 8f, endX = left + 8f) }
        rule.waitForIdle()
    }

    private val renameButton get() = hasText(text(Res.string.tag_rename)) and hasClickAction() and !hasSetTextAction()

    private fun renameTo(name: String) {
        rule.onNode(hasSetTextAction()).performTextReplacement(name)
        rule.onNode(renameButton).performClick()
        rule.waitForIdle()
    }

    // ---------------------------- the list ----------------------------

    @Test
    fun theTitleAndTheMenuButtonAreThere() {
        show()

        rule.onNodeWithText(text(Res.string.tags_title)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(Res.string.drawer_open)).performClick()

        assertEquals(listOf("drawer"), calls)
    }

    @Test
    fun eachTagShowsHowManyNotesHaveItAndWhereTheyAre() {
        show()

        tagRow("home").assertIsDisplayed()
        rule.onNodeWithText("5").assertIsDisplayed()
        rule
            .onNodeWithText(
                "${text(Res.string.tags_archived, 1)} · ${text(Res.string.tags_trashed, 1)}",
            ).assertIsDisplayed()
        rule.onNodeWithText("2").assertIsDisplayed()
    }

    @Test
    fun aTagIsReadWithItsCountAndWhereItsNotesAre() {
        show()

        val count = text(Res.plurals.tag_note_count, 5, 5)
        val where = "${text(Res.string.tags_archived, 1)} · ${text(Res.string.tags_trashed, 1)}"
        rule.onNode(hasContentDescription("home, ${text(Res.string.tag_level, 1)}, $count, $where")).assertIsDisplayed()
    }

    @Test
    fun tappingATagOpensItsNotes() {
        show()

        tagRow("work").performClick()

        assertEquals(listOf("open:work"), calls)
    }

    @Test
    fun newTagAsksForANameAndStartsANoteWithIt() {
        show()

        rule.onNodeWithContentDescription(text(Res.string.tag_new)).performClick()
        rule.onNode(hasSetTextAction()).performTextInput("reading")
        rule.onNodeWithText(text(Res.string.tag_new_create)).performClick()

        assertEquals(listOf("newTag:reading"), calls)
    }

    @Test
    fun aNewTagNamedLikeAnotherUsesThatTag() {
        show()

        rule.onNodeWithContentDescription(text(Res.string.tag_new)).performClick()
        rule.onNode(hasSetTextAction()).performTextInput("HOME")
        rule.onNodeWithText(text(Res.string.tag_new_exists)).assertIsDisplayed()
        rule.onNodeWithText(text(Res.string.tag_new_create)).performClick()

        assertEquals(listOf("newTag:home"), calls)
    }

    @Test
    fun withoutTagsTheScreenSaysSo() {
        state = TagsUiState(isLoaded = true, empty = TagsEmpty.NoTags)
        show()

        rule.onNodeWithText(text(Res.string.tags_empty)).assertIsDisplayed()
    }

    @Test
    fun nothingIsSaidWhileTheTagsAreStillLoading() {
        state = TagsUiState()
        show()

        rule.onAllNodesWithText(text(Res.string.tags_empty)).assertCountEquals(0)
    }

    // ---------------------------- the tree ----------------------------

    private fun showTree(open: Boolean) {
        val work = TagEntry(TagSummary("work", 2, 0, 0), hasChildren = true, isOpen = open)
        val child = TagEntry(TagSummary("work/plans", 1, 0, 0))
        state =
            state.copy(tags = if (open) listOf(work, child) else listOf(work), allTags = listOf("work", "work/plans"))
        show()
    }

    @Test
    fun aClosedBranchIsReadAsCollapsedAndItsChevronOpensIt() {
        showTree(open = false)
        val count = text(Res.plurals.tag_note_count, 2, 2)

        rule
            .onNode(
                hasContentDescription(
                    "work, ${text(Res.string.tag_level, 1)}, ${text(Res.string.tag_collapsed)}, $count",
                ),
            ).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(Res.string.tag_expand), useUnmergedTree = true).performClick()

        assertEquals(listOf("toggle:work:true"), calls)
    }

    @Test
    fun aChildShowsItsOwnNameAndOpensByItsPath() {
        showTree(open = true)

        tagRow("plans").performClick()

        assertEquals(listOf("open:work/plans"), calls)
    }

    @Test
    fun screenReadersCanCloseRenameAndDeleteABranch() {
        showTree(open = true)

        tagRow("work").performCustomAccessibilityActionWithLabel(text(Res.string.tag_collapse))

        assertEquals(listOf("toggle:work:false"), calls)
        val actions =
            tagRow("work")
                .fetchSemanticsNode()
                .config[SemanticsActions.CustomActions]
                .map { it.label }
        val expected =
            listOf(Res.string.tag_collapse, Res.string.tag_pin, Res.string.tag_rename, Res.string.tag_delete)
        assertEquals(expected.map { text(it) }, actions)
    }

    private fun askToDeleteWork() {
        showTree(open = false)
        tagRow("work").performCustomAccessibilityActionWithLabel(text(Res.string.tag_delete))
    }

    private fun confirmDelete() {
        rule.onNode(hasText(text(Res.string.tag_delete)) and hasClickAction()).performClick()
        rule.waitForIdle()
    }

    @Test
    fun deletingATagWithTagsUnderItKeepsThemUnlessAskedNotTo() {
        askToDeleteWork()
        rule.onNodeWithText(text(Res.string.tag_delete_level, "work")).assertIsSelected()

        confirmDelete()

        assertEquals(listOf("delete:work:keep"), calls)
    }

    @Test
    fun theWholeBranchCanBeDeleted() {
        askToDeleteWork()
        rule.onNodeWithText(text(Res.plurals.tag_delete_branch, 1, "work", 1)).performClick()

        confirmDelete()

        assertEquals(listOf("delete:work"), calls)
    }

    @Test
    fun renamingABranchSaysTheTagsUnderItGoWithItAndRefusesToMoveItUnderItself() {
        showTree(open = false)
        tagRow("work").performCustomAccessibilityActionWithLabel(text(Res.string.tag_rename))
        rule.onNodeWithText(text(Res.plurals.tag_rename_under, 1, 1)).assertIsDisplayed()

        rule.onNode(hasSetTextAction()).performTextReplacement("work/old")

        rule.onNodeWithText(text(Res.string.tag_move_under_itself)).assertIsDisplayed()
        rule.onNode(renameButton).assertIsNotEnabled()
    }

    // ---------------------------- pinning ----------------------------

    @Test
    fun aTagIsPinnedFromItsSwipe() {
        show()
        swipeOpen("home")

        rule.onNodeWithContentDescription(text(Res.string.tag_pin)).performClick()

        assertEquals(listOf("pin:home:true"), calls)
    }

    @Test
    fun aPinnedTagSaysSoAndCanBeUnpinned() {
        state = state.copy(pinned = setOf("home"))
        show()

        rule.onNode(hasContentDescription(text(Res.string.tag_pinned), substring = true)).assertIsDisplayed()
        tagRow("home").performCustomAccessibilityActionWithLabel(text(Res.string.tag_unpin))

        assertEquals(listOf("pin:home:false"), calls)
    }

    // ---------------------------- swiping ----------------------------

    @Test
    fun swipingATagRevealsRenameAndDelete() {
        show()

        swipeOpen("home")

        rule.onNodeWithContentDescription(text(Res.string.tag_rename)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(Res.string.tag_delete)).assertIsDisplayed()
    }

    @Test
    fun onlyOneTagIsSwipedOpenAtATime() {
        show()

        swipeOpen("home")
        swipeOpen("work")

        rule.onAllNodesWithContentDescription(text(Res.string.tag_rename)).assertCountEquals(1)
    }

    @Test
    fun tappingASwipedTagClosesItWithoutOpeningIt() {
        show()
        swipeOpen("home")

        tagRow("home").performClick()
        rule.waitForIdle()

        rule.onAllNodesWithContentDescription(text(Res.string.tag_rename)).assertCountEquals(0)
        assertTrue(calls.isEmpty())
    }

    @Test
    fun screenReadersGetRenameAndDeleteAsActionsOfTheTag() {
        show()

        tagRow("home").performCustomAccessibilityActionWithLabel(text(Res.string.tag_delete))

        rule.onNodeWithText(text(Res.string.tag_delete_title, "home")).assertIsDisplayed()
    }

    // ---------------------------- renaming ----------------------------

    @Test
    fun renamingATagAsksForTheNameAndPassesItOn() {
        show()
        swipeOpen("home")

        rule.onNodeWithContentDescription(text(Res.string.tag_rename)).performClick()
        rule.onNodeWithText(text(Res.string.tag_rename_title)).assertIsDisplayed()
        renameTo("house")

        assertEquals(listOf("rename:home:house"), calls)
        rule.onAllNodesWithText(text(Res.string.tag_rename_title)).assertCountEquals(0)
    }

    @Test
    fun renamingToAnExistingTagAsksBeforeMergingIntoIt() {
        show()
        tagRow("home").performCustomAccessibilityActionWithLabel(text(Res.string.tag_rename))

        renameTo("WORK")

        assertTrue(calls.isEmpty())
        rule.onNodeWithText(text(Res.string.tag_merge_title, "work")).assertIsDisplayed()
        rule.onNodeWithText(text(Res.string.tag_merge_confirm)).performClick()
        rule.waitForIdle()
        assertEquals(listOf("rename:home:work"), calls)
    }

    @Test
    fun aNameThatIsEmptyOrUnchangedCannotBeSaved() {
        show()
        tagRow("home").performCustomAccessibilityActionWithLabel(text(Res.string.tag_rename))

        rule.onNode(renameButton).assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextReplacement(" # ")
        rule.onNode(renameButton).assertIsNotEnabled()
    }

    @Test
    fun aRenameThatFailsKeepsTheDialogOpenAndSaysSo() {
        succeed = false
        show()
        tagRow("home").performCustomAccessibilityActionWithLabel(text(Res.string.tag_rename))

        renameTo("house")

        rule.onNodeWithText(text(Res.string.tag_change_failed)).assertIsDisplayed()
        rule.onNodeWithText(text(Res.string.tag_rename_title)).assertIsDisplayed()
    }

    // ---------------------------- deleting ----------------------------

    @Test
    fun deletingATagAsksFirstAndCancelKeepsIt() {
        show()
        swipeOpen("home")

        rule.onNodeWithContentDescription(text(Res.string.tag_delete)).performClick()
        rule.onNodeWithText(text(Res.string.notes_confirm_cancel)).performClick()
        rule.waitForIdle()

        assertTrue(calls.isEmpty())
    }

    @Test
    fun confirmingTheDeletePassesItOn() {
        show()
        tagRow("home").performCustomAccessibilityActionWithLabel(text(Res.string.tag_delete))

        // The dialog's button: no swipe is open, so it's the only clickable "Delete".
        rule.onNode(hasText(text(Res.string.tag_delete)) and hasClickAction()).performClick()
        rule.waitForIdle()

        assertEquals(listOf("delete:home"), calls)
    }

    // ---------------------------- search and sort ----------------------------

    @Test
    fun searchOpensFromTheTopBarAndClosesWithItsBackArrow() {
        show()
        rule.onNodeWithContentDescription(text(Res.string.notes_menu_search)).performClick()
        assertEquals(listOf("searchOpen"), calls)

        rule.runOnUiThread { state = state.copy(isSearchOpen = true) }
        rule.onNodeWithText(text(Res.string.tags_search_hint)).assertIsDisplayed()
        rule.onNode(hasSetTextAction()).performTextInput("ho")
        rule.onNodeWithContentDescription(text(Res.string.notes_search_close)).performClick()

        assertEquals(listOf("searchOpen", "search:ho", "searchClose"), calls)
    }

    @Test
    fun sortOpensADialogWithTheCurrentChoiceSelectedAndChoosingApplies() {
        state = state.copy(sort = TagSort.NAME_AZ)
        show()

        rule.onNodeWithContentDescription(text(Res.string.notes_menu_sort)).performClick()
        rule.onNodeWithText(text(Res.string.tags_sort_title)).assertIsDisplayed()
        rule.onNodeWithText(text(Res.string.tags_sort_name_az)).assertIsSelected()
        rule.onNodeWithText(text(Res.string.tags_sort_least_used)).performClick()

        assertEquals(listOf("sort:LEAST_USED"), calls)
        rule.onAllNodesWithText(text(Res.string.tags_sort_title)).assertCountEquals(0)
    }

    @Test
    fun anEmptySearchSaysWhy() {
        val expected =
            mapOf(
                TagsEmpty.NoMatchForSearch("zzz") to text(Res.string.tags_empty_search, "zzz"),
            )
        show()

        for ((reason, message) in expected) {
            rule.runOnUiThread { state = state.copy(tags = emptyList(), empty = reason) }
            rule.onNodeWithText(message).assertIsDisplayed()
        }
    }

    @Test
    fun renamingChecksForAClashWithEveryTagNotJustTheShownOnes() {
        state = state.copy(tags = listOf(TagEntry(TagSummary("home", 3, 1, 1))), allTags = listOf("home", "work"))
        show()
        tagRow("home").performCustomAccessibilityActionWithLabel(text(Res.string.tag_rename))

        renameTo("work")

        rule.onNodeWithText(text(Res.string.tag_merge_title, "work")).assertIsDisplayed()
    }
}

package com.mowtiie.writa.feature.tags

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import com.mowtiie.writa.R
import com.mowtiie.writa.core.ui.theme.WritaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class TagsScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun text(
        id: Int,
        vararg args: Any,
    ) = context.getString(id, *args)

    private val calls = mutableListOf<String>()
    private var succeed = true
    private var state by mutableStateOf(
        TagsUiState(
            tags = listOf(TagSummary("home", 3, 1, 1), TagSummary("work", 2, 0, 0)),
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
                            delete = { tag ->
                                calls += "delete:$tag"
                                succeed
                            },
                            onSearchOpen = { calls += "searchOpen" },
                            onSearchChange = { calls += "search:$it" },
                            onSearchClose = { calls += "searchClose" },
                            onFilterToggle = { calls += "filter:$it" },
                            onSortSelected = { calls += "sort:$it" },
                        ),
                    navigation =
                        TagsNavigation(
                            onOpenTag = { calls += "open:$it" },
                            onOpenDrawer = { calls += "drawer" },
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

    private val renameButton get() = hasText(text(R.string.tag_rename)) and hasClickAction() and !hasSetTextAction()

    private fun renameTo(name: String) {
        rule.onNode(hasSetTextAction()).performTextReplacement(name)
        rule.onNode(renameButton).performClick()
        rule.waitForIdle()
    }

    // ---------------------------- the list ----------------------------

    @Test
    fun theTitleAndTheMenuButtonAreThere() {
        show()

        rule.onNodeWithText(text(R.string.tags_title)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(R.string.drawer_open)).performClick()

        assertEquals(listOf("drawer"), calls)
    }

    @Test
    fun eachTagShowsHowManyNotesHaveItAndWhereTheyAre() {
        show()

        tagRow("home").assertIsDisplayed()
        rule.onNodeWithText("5").assertIsDisplayed()
        rule
            .onNodeWithText(
                "${text(R.string.tags_archived, 1)} · ${text(R.string.tags_trashed, 1)}",
            ).assertIsDisplayed()
        rule.onNodeWithText("2").assertIsDisplayed()
    }

    @Test
    fun aTagIsReadWithItsCountAndWhereItsNotesAre() {
        show()

        val count = context.resources.getQuantityString(R.plurals.drawer_item_with_count, 5, "home", 5)
        val where = "${text(R.string.tags_archived, 1)} · ${text(R.string.tags_trashed, 1)}"
        rule.onNode(hasContentDescription("$count, $where")).assertIsDisplayed()
    }

    @Test
    fun tappingATagOpensItsNotes() {
        show()

        tagRow("work").performClick()

        assertEquals(listOf("open:work"), calls)
    }

    @Test
    fun withoutTagsTheScreenSaysSo() {
        state = TagsUiState(isLoaded = true, empty = TagsEmpty.NoTags)
        show()

        rule.onNodeWithText(text(R.string.tags_empty)).assertIsDisplayed()
        // Nothing to filter without tags.
        rule.onAllNodesWithText(text(R.string.tags_filter_archived)).assertCountEquals(0)
    }

    @Test
    fun nothingIsSaidWhileTheTagsAreStillLoading() {
        state = TagsUiState()
        show()

        rule.onAllNodesWithText(text(R.string.tags_empty)).assertCountEquals(0)
    }

    // ---------------------------- swiping ----------------------------

    @Test
    fun swipingATagRevealsRenameAndDelete() {
        show()

        swipeOpen("home")

        rule.onNodeWithContentDescription(text(R.string.tag_rename)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(R.string.tag_delete)).assertIsDisplayed()
    }

    @Test
    fun onlyOneTagIsSwipedOpenAtATime() {
        show()

        swipeOpen("home")
        swipeOpen("work")

        rule.onAllNodesWithContentDescription(text(R.string.tag_rename)).assertCountEquals(1)
    }

    @Test
    fun tappingASwipedTagClosesItWithoutOpeningIt() {
        show()
        swipeOpen("home")

        tagRow("home").performClick()
        rule.waitForIdle()

        rule.onAllNodesWithContentDescription(text(R.string.tag_rename)).assertCountEquals(0)
        assertTrue(calls.isEmpty())
    }

    @Test
    fun screenReadersGetRenameAndDeleteAsActionsOfTheTag() {
        show()

        tagRow("home").performCustomAccessibilityActionWithLabel(text(R.string.tag_delete))

        rule.onNodeWithText(text(R.string.tag_delete_title, "home")).assertIsDisplayed()
    }

    // ---------------------------- renaming ----------------------------

    @Test
    fun renamingATagAsksForTheNameAndPassesItOn() {
        show()
        swipeOpen("home")

        rule.onNodeWithContentDescription(text(R.string.tag_rename)).performClick()
        rule.onNodeWithText(text(R.string.tag_rename_title)).assertIsDisplayed()
        renameTo("house")

        assertEquals(listOf("rename:home:house"), calls)
        rule.onAllNodesWithText(text(R.string.tag_rename_title)).assertCountEquals(0)
    }

    @Test
    fun renamingToAnExistingTagAsksBeforeMergingIntoIt() {
        show()
        tagRow("home").performCustomAccessibilityActionWithLabel(text(R.string.tag_rename))

        renameTo("WORK")

        assertTrue(calls.isEmpty())
        rule.onNodeWithText(text(R.string.tag_merge_title, "work")).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.tag_merge_confirm)).performClick()
        rule.waitForIdle()
        assertEquals(listOf("rename:home:work"), calls)
    }

    @Test
    fun aNameThatIsEmptyOrUnchangedCannotBeSaved() {
        show()
        tagRow("home").performCustomAccessibilityActionWithLabel(text(R.string.tag_rename))

        rule.onNode(renameButton).assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextReplacement(" # ")
        rule.onNode(renameButton).assertIsNotEnabled()
    }

    @Test
    fun aRenameThatFailsKeepsTheDialogOpenAndSaysSo() {
        succeed = false
        show()
        tagRow("home").performCustomAccessibilityActionWithLabel(text(R.string.tag_rename))

        renameTo("house")

        rule.onNodeWithText(text(R.string.tag_change_failed)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.tag_rename_title)).assertIsDisplayed()
    }

    // ---------------------------- deleting ----------------------------

    @Test
    fun deletingATagAsksFirstAndCancelKeepsIt() {
        show()
        swipeOpen("home")

        rule.onNodeWithContentDescription(text(R.string.tag_delete)).performClick()
        rule.onNodeWithText(text(R.string.notes_confirm_cancel)).performClick()
        rule.waitForIdle()

        assertTrue(calls.isEmpty())
    }

    @Test
    fun confirmingTheDeletePassesItOn() {
        show()
        tagRow("home").performCustomAccessibilityActionWithLabel(text(R.string.tag_delete))

        // The dialog's button: no swipe is open, so it's the only clickable "Delete".
        rule.onNode(hasText(text(R.string.tag_delete)) and hasClickAction()).performClick()
        rule.waitForIdle()

        assertEquals(listOf("delete:home"), calls)
    }

    // ---------------------------- search, filter and sort ----------------------------

    @Test
    fun searchOpensFromTheTopBarAndClosesWithItsBackArrow() {
        show()
        rule.onNodeWithContentDescription(text(R.string.notes_menu_search)).performClick()
        assertEquals(listOf("searchOpen"), calls)

        rule.runOnUiThread { state = state.copy(isSearchOpen = true) }
        rule.onNodeWithText(text(R.string.tags_search_hint)).assertIsDisplayed()
        rule.onNode(hasSetTextAction()).performTextInput("ho")
        rule.onNodeWithContentDescription(text(R.string.notes_search_close)).performClick()

        assertEquals(listOf("searchOpen", "search:ho", "searchClose"), calls)
    }

    @Test
    fun theFilterChipsShowWhichIsOnAndPassOnATap() {
        state = state.copy(filter = TagFilter.ARCHIVED)
        show()

        rule.onNodeWithText(text(R.string.tags_filter_archived)).assertIsSelected()
        rule.onNodeWithText(text(R.string.tags_filter_in_notes)).assertIsNotSelected()
        rule.onNodeWithText(text(R.string.tags_filter_trashed)).performClick()

        assertEquals(listOf("filter:TRASHED_ONLY"), calls)
    }

    @Test
    fun sortOpensADialogWithTheCurrentChoiceSelectedAndChoosingApplies() {
        state = state.copy(sort = TagSort.NAME_AZ)
        show()

        rule.onNodeWithContentDescription(text(R.string.notes_menu_sort)).performClick()
        rule.onNodeWithText(text(R.string.tags_sort_title)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.tags_sort_name_az)).assertIsSelected()
        rule.onNodeWithText(text(R.string.tags_sort_least_used)).performClick()

        assertEquals(listOf("sort:LEAST_USED"), calls)
        rule.onAllNodesWithText(text(R.string.tags_sort_title)).assertCountEquals(0)
    }

    @Test
    fun anEmptySearchOrFilterSaysWhy() {
        val expected =
            mapOf(
                TagsEmpty.NoMatchForSearch("zzz") to text(R.string.tags_empty_search, "zzz"),
                TagsEmpty.NoMatchForFilter(TagFilter.IN_NOTES) to text(R.string.tags_empty_in_notes),
                TagsEmpty.NoMatchForFilter(TagFilter.ARCHIVED) to text(R.string.tags_empty_archived),
                TagsEmpty.NoMatchForFilter(TagFilter.TRASHED_ONLY) to text(R.string.tags_empty_trashed),
            )
        show()

        for ((reason, message) in expected) {
            rule.runOnUiThread { state = state.copy(tags = emptyList(), empty = reason) }
            rule.onNodeWithText(message).assertIsDisplayed()
        }
    }

    @Test
    fun renamingChecksForAClashWithEveryTagNotJustTheShownOnes() {
        state = state.copy(tags = listOf(TagSummary("home", 3, 1, 1)), allTags = listOf("home", "work"))
        show()
        tagRow("home").performCustomAccessibilityActionWithLabel(text(R.string.tag_rename))

        renameTo("work")

        rule.onNodeWithText(text(R.string.tag_merge_title, "work")).assertIsDisplayed()
    }
}

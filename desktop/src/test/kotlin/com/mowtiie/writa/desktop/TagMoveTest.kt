package com.mowtiie.writa.desktop

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.rightClick
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Moving tags on the desktop's Tags page: dragging a row, and "Move to…". */
@OptIn(ExperimentalTestApi::class)
class TagMoveTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun aTagDraggedOntoAnotherGoesUnderItWithItsNotes() =
        app { container ->
            drag("errands", onto = { centreOf("home") })

            awaitTags(container, "home", "home/errands", "work/admin")
            // The branch it went into opens, so it stays in sight.
            awaitText("errands")
            screenshot("tag-moved")
        }

    @Test
    fun aTagDroppedOnTheStripAtTheFootGoesToTheTopLevel() =
        app { container ->
            onNodeWithContentDescription("Expand", useUnmergedTree = true).performClick()
            awaitText("admin")

            drag("admin", onto = { centreOf("Drop here for the top level") }, shot = "tag-dragging")

            awaitTags(container, "admin", "errands", "home")
        }

    @Test
    fun moveToInTheMenuListsWhereATagCanGo() =
        app { container ->
            onNodeWithText("errands").performMouseInput { rightClick() }
            onNodeWithText("Move to…").performClick()
            awaitText("Move #errands to")
            screenshot("tag-move-to")

            onNodeWithText("#home").performClick()

            awaitTags(container, "home", "home/errands", "work/admin")
        }

    @Test
    fun aMoveOntoATakenNameAsksBeforeMerging() =
        app { container ->
            runBlocking { container.noteRepository.create("Keys", "Spare", listOf("home/errands"), pinned = false) }
            onNodeWithText("errands").performMouseInput { rightClick() }
            onNodeWithText("Move to…").performClick()

            onNodeWithText("#home").performClick()
            awaitText("Merge into #home/errands?")
            onNodeWithText("Merge").performClick()

            awaitTags(container, "home", "home/errands", "home/errands", "work/admin")
        }

    private fun ComposeUiTest.centreOf(text: String): Offset =
        onAllNodesWithText(text)
            .onFirst()
            .fetchSemanticsNode()
            .boundsInRoot.center

    /** Drags the row of [tag] with the mouse to where [onto] says once the drag has begun. */
    private fun ComposeUiTest.drag(
        tag: String,
        onto: ComposeUiTest.() -> Offset,
        shot: String? = null,
    ) {
        val start = centreOf(tag)
        val root = onAllNodes(isRoot()).onFirst()
        root.performMouseInput {
            moveTo(start)
            press()
            moveTo(start + Offset(0f, 40f))
        }
        waitForIdle()
        val end = onto()
        root.performMouseInput { moveTo(end) }
        waitForIdle()
        if (shot != null) screenshot(shot)
        root.performMouseInput { release() }
    }

    private fun ComposeUiTest.awaitText(text: String) =
        waitUntil("\"$text\" shows", UI_TIMEOUT_MS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    /** Waits until the tags on the notes are [expected]. */
    private fun ComposeUiTest.awaitTags(
        container: DesktopContainer,
        vararg expected: String,
    ) = waitUntil("the tags are ${expected.toList()}", UI_TIMEOUT_MS) {
        runBlocking {
            container.noteRepository
                .observeActive()
                .first()
                .flatMap { it.tags }
                .sorted()
        } == expected.sorted()
    }

    private fun app(checks: ComposeUiTest.(DesktopContainer) -> Unit) =
        runAppWith(
            folder.root,
            width = 1400,
            seed = {
                noteRepository.create("Invoices", "March", listOf("work/admin"), pinned = false)
                noteRepository.create("Milk", "Eggs", listOf("errands"), pinned = false)
                noteRepository.create("Seeds", "Beans", listOf("home"), pinned = false)
            },
        ) { container ->
            onNodeWithText("Tags").performClick()
            awaitText("errands")
            checks(container)
        }
}

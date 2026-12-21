package com.mowtiie.writa.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import com.mowtiie.writa.core.ui.markdown.MarkdownPlain
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.NoteListQuery
import com.mowtiie.writa.feature.notes.SearchableNotes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.measureTime

/**
 * Timings over [PERF_NOTES] notes, offscreen: for comparing before and after a change on one computer, not for pass
 * or fail. Run with `./gradlew :desktop:test -Pperf --tests "*PerfBenchmarkTest"`.
 */
@OptIn(ExperimentalTestApi::class)
class PerfBenchmarkTest {
    @get:Rule
    val folder = TemporaryFolder()

    /** The list's steps one by one, without the UI. */
    @Test
    fun listPieces() {
        assumeTrue("only with -Pperf", System.getProperty("writa.perf").toBoolean())
        val container = DesktopContainer(folder.root)
        try {
            runBlocking {
                container.seedPerfNotes()
                repeat(3) {
                    lateinit var notes: List<Note>
                    report("read and decrypt the notes") {
                        notes =
                            runBlocking { container.noteRepository.observeActive().first() }
                    }
                    lateinit var searchable: SearchableNotes
                    report("index them for search") { searchable = SearchableNotes(notes) }
                    report("search them") { searchable.apply(NoteListQuery("garden")) }
                    report("snippets for every card") { notes.forEach { MarkdownPlain.snippet(it.content.orEmpty()) } }
                }
            }
        } finally {
            container.close()
        }
    }

    @Test
    fun timings() {
        assumeTrue("only with -Pperf", System.getProperty("writa.perf").toBoolean())
        runAppWith(folder.root, width = 1400, seed = { seedPerfNotes() }, timeout = 15.minutes) { container ->
            report("list the notes") {
                runCatching {
                    waitUntil(timeoutMillis = LOAD_TIMEOUT_MS) {
                        onAllNodesWithText(BIG_NOTE_TITLE).fetchSemanticsNodes().isNotEmpty()
                    }
                }.onFailure { screenshot("perf-list") }.getOrThrow()
            }

            report("scroll the list, ${SCROLL_STEPS} jumps") {
                val list = onAllNodes(hasScrollToIndexAction()).onFirst()
                repeat(SCROLL_STEPS) { step ->
                    list.performScrollToIndex(step * SCROLL_BY)
                    waitForIdle()
                }
                list.performScrollToIndex(0)
                waitForIdle()
            }

            report("save one note until the list shows it") {
                val note =
                    runBlocking {
                        container.noteRepository.observeActive().first().first {
                            it.title !=
                                BIG_NOTE_TITLE
                        }
                    }
                runBlocking { container.noteRepository.save(note.copy(title = SAVED_TITLE)) }
                waitUntil(timeoutMillis = LOAD_TIMEOUT_MS) {
                    onAllNodesWithText(SAVED_TITLE).fetchSemanticsNodes().isNotEmpty()
                }
            }

            report("open the big note") {
                onAllNodesWithText(BIG_NOTE_TITLE).onFirst().performClick()
                toWrite()
                waitForIdle()
            }

            type("type $TYPED characters in Write")
            onAllNodesWithText("Split").onFirst().performClick()
            waitForIdle()
            type("type $TYPED characters in Split")

            // The same in a small note: what a keystroke costs whatever the note's size.
            onAllNodesWithText("Note 2:", substring = true).onFirst().performClick()
            toWrite()
            waitForIdle()
            type("type $TYPED characters in a small note, Write")
            onAllNodesWithText("Split").onFirst().performClick()
            waitForIdle()
            type("type $TYPED characters in a small note, Split")
        }
    }

    private fun ComposeUiTest.type(label: String) {
        val field = onAllNodesWithContentDescription("Content").onFirst()
        report(label) {
            repeat(TYPED) {
                field.performTextInput("a")
                waitForIdle()
            }
        }
    }

    private fun report(
        label: String,
        block: () -> Unit,
    ) {
        println("PERF $label: ${measureTime(block).inWholeMilliseconds} ms")
    }

    private companion object {
        const val TYPED = 50
        const val SCROLL_STEPS = 60
        const val SCROLL_BY = 25
        const val SAVED_TITLE = "Saved for timing"
        const val LOAD_TIMEOUT_MS = 120_000L
    }
}

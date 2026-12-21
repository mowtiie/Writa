package com.mowtiie.writa.desktop

import com.mowtiie.writa.feature.notebooks.NewNotebook
import com.mowtiie.writa.feature.notes.cache.NewNote
import kotlinx.coroutines.runBlocking
import java.io.File
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.random.Random
import kotlin.system.exitProcess

/** `./gradlew :desktop:perfSeed -Pargs="<data dir>"`: notes without an account, to measure the app with. */
fun main(args: Array<String>) {
    require(args.size == 1) { "usage: <data dir>" }
    val dir = File(args[0]).apply { mkdirs() }
    val container = DesktopContainer(dir)
    try {
        runBlocking { container.seedPerfNotes() }
        println("Seeded $PERF_NOTES notes into ${dir.absolutePath}")
    } finally {
        container.close()
    }
    exitProcess(0)
}

internal const val PERF_NOTES = 2_000
internal const val BIG_NOTE_TITLE = "Big note"
private const val BIG_NOTE_CHARS = 50_000

private val WORDS =
    (
        "notes garden river window paper coffee morning planning project travel recipe meeting idea draft list " +
            "quiet orange bridge winter summer budget reading writing market station"
    ).split(' ')

/**
 * The same notes every time: [PERF_NOTES] of mixed lengths in four notebooks, some tagged, with one large Markdown
 * note ([BIG_NOTE_TITLE]) newest so it is first in the list.
 */
internal suspend fun DesktopContainer.seedPerfNotes() {
    val random = Random(1)
    val notebooks =
        listOf("Work", "Home", "Ideas", "Archive of plans").map { name ->
            (notebookRepository.create(name, null) as NewNotebook.Created).id
        }
    val start = Instant.now().minus(PERF_NOTES.toLong(), ChronoUnit.HOURS)

    fun sentence() = (1..random.nextInt(6, 16)).joinToString(" ") { WORDS.random(random) } + "."

    fun body(chars: Int): String =
        buildString {
            var section = 0
            while (length < chars) {
                section++
                appendLine("## Section $section").appendLine()
                appendLine("${sentence()} **${sentence()}** ${sentence()} #${WORDS.random(random)}").appendLine()
                appendLine("- [ ] ${sentence()}").appendLine("- [x] ${sentence()}").appendLine()
                if (section % 4 == 0) {
                    appendLine("| Item | Cost |").appendLine("| --- | --- |")
                    appendLine("| ${WORDS.random(random)} | ${random.nextInt(100)} |").appendLine()
                }
            }
        }

    val notes =
        (1 until PERF_NOTES).map { index ->
            val at = start.plus(index.toLong(), ChronoUnit.HOURS).toString()
            NewNote(
                title = "Note $index: ${WORDS.random(random)}",
                content = body(listOf(80, 300, 1_000, 4_000).random(random)),
                tags = if (index % 3 == 0) listOf(WORDS.random(random)) else emptyList(),
                pinned = index % 500 == 0,
                archived = index % 20 == 0,
                createdAt = at,
                updatedAt = at,
                notebookId = notebooks.random(random),
            )
        }
    val big = NewNote(BIG_NOTE_TITLE, body(BIG_NOTE_CHARS), emptyList(), pinned = false, archived = false)
    noteRepository.createAll(listOf(big) + notes)
}

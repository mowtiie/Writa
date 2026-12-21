package com.mowtiie.writa.desktop

import com.mowtiie.writa.core.perf.Trace
import com.mowtiie.writa.feature.notes.list.NoteListViewModel
import java.io.File
import java.time.Duration
import java.time.Instant
import javax.swing.SwingUtilities

/**
 * For measuring startup. With `-Dwrita.trace=<file>` each mark is written there once, with the milliseconds since
 * the Java process started; with `-Dwrita.exitAfterStart=true` as well, the app quits once the window has drawn and
 * the notes are listed. The installed app takes them from `JAVA_TOOL_OPTIONS`.
 */
internal object StartupTrace {
    private const val FILE_PROPERTY = "writa.trace"
    private const val EXIT_PROPERTY = "writa.exitAfterStart"
    const val MAIN = "main"
    const val CONTAINER = "container"
    const val FIRST_FRAME = "first-frame"

    private val seen = mutableSetOf<String>()
    private var out: File? = null

    private val started by lazy {
        ProcessHandle
            .current()
            .info()
            .startInstant()
            .orElse(Instant.now())
    }

    /** Run when the app is to quit after starting; set once there is something to quit. */
    @Volatile
    var quit: (() -> Unit)? = null
        set(value) {
            field = value
            exitIfStarted()
        }

    /** Listens for the marks, if they are to be written or the app is to quit on them. */
    fun start() {
        val path = System.getProperty(FILE_PROPERTY)?.takeIf { it.isNotBlank() }
        out = path?.let { File(it).apply { writeText("") } }
        if (path != null || exitsAfterStart) Trace.listener = ::record
    }

    private val exitsAfterStart: Boolean get() = System.getProperty(EXIT_PROPERTY).toBoolean() || TrainingRun.active

    private fun record(name: String) {
        // java.base only: the packaged runtime has no java.management.
        val elapsed = Duration.between(started, Instant.now()).toMillis()
        synchronized(seen) {
            if (!seen.add(name)) return
            out?.appendText("$name $elapsed\n")
        }
        exitIfStarted()
    }

    private fun exitIfStarted() {
        if (!exitsAfterStart) return
        val quit = quit ?: return
        val ready =
            synchronized(seen) { seen.containsAll(listOf(FIRST_FRAME, NoteListViewModel.TRACE_NOTES_LISTED)) }
        if (ready) SwingUtilities.invokeLater(quit)
    }
}

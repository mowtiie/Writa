package com.mowtiie.writa.desktop

import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import kotlin.concurrent.thread
import kotlin.system.exitProcess

/**
 * Packaging starts the app once and keeps the classes it loaded in `app.jsa`, which later launches read instead of
 * loading each class again (class data sharing). That run is on the build computer, so it must not open the notes
 * there, and must quit by itself: it uses a data folder of its own with a few notes to draw, and quits once they are
 * listed.
 */
internal object TrainingRun {
    private const val PROPERTY = "compose.aot.training-run"

    // Far longer than a start takes, even on a busy computer: only there so a build cannot hang.
    private const val LATEST_MS = 300_000L

    val active: Boolean get() = System.getProperty(PROPERTY).toBoolean()

    private var dir: File? = null

    /** Before anything reads the data folder. */
    fun prepare() {
        val temp = Files.createTempDirectory("writa-training").toFile()
        dir = temp
        System.setProperty(DesktopDirs.DATA_DIR_PROPERTY, temp.absolutePath)
        // A build never hangs on a run that fails to start.
        thread(isDaemon = true, name = "training-run-limit") {
            Thread.sleep(LATEST_MS)
            System.err.println("Training run: the app did not list its notes in ${LATEST_MS / 1_000} s")
            exitProcess(1)
        }
        Runtime.getRuntime().addShutdownHook(Thread { temp.deleteRecursively() })
    }

    /** A few notes, so the list's cards and their Markdown are among what is loaded. */
    fun seed(container: DesktopContainer) {
        runBlocking {
            repeat(3) { index ->
                container.noteRepository.create(
                    title = "Note ${index + 1}",
                    content = "# Heading\n\nSome **bold** text, `code` and a [link](https://example.com).\n\n- [ ] one",
                    tags = listOf("sample"),
                    pinned = index == 0,
                )
            }
        }
    }
}

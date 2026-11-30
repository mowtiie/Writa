package com.mowtiie.writa.desktop

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * The desktop's syncing besides coming online (frame 00: "the app syncs on focus, on network change and on a timer"),
 * in place of the phone's pull-to-refresh: [refresh] whenever the window comes to the front, and every [period] while
 * the app is open.
 *
 * Coming to the front again within [minGap] of the last refresh does nothing, so moving between windows does not
 * fetch the notes each time. [refresh] is the repository's: it does nothing while signed out, and nothing when a
 * refresh is already running.
 */
class DesktopSync(
    private val refresh: suspend () -> Unit,
    private val scope: CoroutineScope,
    private val period: Duration = 5.minutes,
    private val minGap: Duration = 30.seconds,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    @Volatile
    private var last: TimeMark? = null

    /** Starts the timer. */
    fun start() {
        scope.launch {
            while (true) {
                delay(period)
                run()
            }
        }
    }

    /** The window came to the front. */
    fun onWindowFocused() {
        val previous = last
        if (previous != null && previous.elapsedNow() < minGap) return
        scope.launch { run() }
    }

    private suspend fun run() {
        last = timeSource.markNow()
        refresh()
    }
}

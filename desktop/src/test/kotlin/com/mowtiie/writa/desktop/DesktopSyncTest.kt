package com.mowtiie.writa.desktop

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class DesktopSyncTest {
    private var refreshes = 0

    private fun TestScope.sync() =
        DesktopSync(
            refresh = { refreshes++ },
            scope = backgroundScope,
            period = 5.minutes,
            minGap = 30.seconds,
            timeSource = testScheduler.timeSource,
        )

    @Test
    fun theTimerRefreshesEveryPeriod() =
        runTest {
            sync().start()

            advanceTimeBy(5.minutes + 1.seconds)
            assertEquals(1, refreshes)
            advanceTimeBy(5.minutes)
            assertEquals(2, refreshes)
        }

    @Test
    fun comingToTheFrontRefreshesAtOnce() =
        runTest {
            sync().onWindowFocused()
            runCurrent()

            assertEquals(1, refreshes)
        }

    @Test
    fun comingBackSoonAfterDoesNotRefreshAgain() =
        runTest {
            val sync = sync()
            sync.onWindowFocused()
            runCurrent()

            advanceTimeBy(10.seconds)
            sync.onWindowFocused()
            runCurrent()

            assertEquals(1, refreshes)
        }

    @Test
    fun comingBackLaterRefreshesAgain() =
        runTest {
            val sync = sync()
            sync.onWindowFocused()
            runCurrent()

            advanceTimeBy(31.seconds)
            sync.onWindowFocused()
            runCurrent()

            assertEquals(2, refreshes)
        }

    @Test
    fun aTimedRefreshAlsoCountsAsTheLastOne() =
        runTest {
            val sync = sync()
            sync.start()
            advanceTimeBy(5.minutes + 1.seconds)

            sync.onWindowFocused()
            runCurrent()

            assertEquals(1, refreshes)
        }
}

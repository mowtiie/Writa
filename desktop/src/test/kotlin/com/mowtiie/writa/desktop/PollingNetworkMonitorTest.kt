package com.mowtiie.writa.desktop

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.SocketException
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class PollingNetworkMonitorTest {
    /** A monitor that sees [looks] one after another, then the last one for good. */
    private fun monitor(
        dispatcher: TestDispatcher,
        vararg looks: () -> Set<String>,
    ): PollingNetworkMonitor {
        var next = 0
        return PollingNetworkMonitor(
            addresses = { looks[minOf(next++, looks.lastIndex)]() },
            interval = 5.seconds,
            dispatcher = dispatcher,
        )
    }

    private val none = { emptySet<String>() }
    private val wifi = { setOf("192.168.1.20") }
    private val ethernet = { setOf("10.0.0.7") }

    @Test
    fun comingOnlineIsReported() =
        runTest {
            val online = monitor(StandardTestDispatcher(testScheduler), none, none, wifi).isOnline.take(2).toList()

            assertEquals(listOf(false, true), online)
        }

    @Test
    fun startingOnlineIsReportedAtOnce() =
        runTest {
            val online = monitor(StandardTestDispatcher(testScheduler), wifi).isOnline.take(1).toList()

            assertEquals(listOf(true), online)
        }

    @Test
    fun anotherNetworkWhileOnlineCountsAsAReconnect() =
        runTest {
            val online = monitor(StandardTestDispatcher(testScheduler), wifi, wifi, ethernet).isOnline.take(3).toList()

            assertEquals(listOf(true, false, true), online)
        }

    @Test
    fun goingOfflineAndBackIsReportedEachTime() =
        runTest {
            val online = monitor(StandardTestDispatcher(testScheduler), wifi, none, wifi).isOnline.take(3).toList()

            assertEquals(listOf(true, false, true), online)
        }

    @Test
    fun anAdapterErrorReadsAsOffline() =
        runTest {
            val broken = { throw SocketException("no adapters") }
            val online = monitor(StandardTestDispatcher(testScheduler), broken, wifi).isOnline.take(2).toList()

            assertEquals(listOf(false, true), online)
        }

    @Test
    fun thisComputersAddressesCanBeRead() {
        // Whatever the network here, reading them works and never lists the loopback.
        val addresses = usableAddresses()

        assertEquals(false, "127.0.0.1" in addresses)
        assertEquals(false, "0:0:0:0:0:0:0:1" in addresses)
    }
}

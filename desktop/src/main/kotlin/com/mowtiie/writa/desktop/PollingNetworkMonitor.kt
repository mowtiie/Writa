package com.mowtiie.writa.desktop

import com.mowtiie.writa.core.network.NetworkMonitor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.net.NetworkInterface
import java.net.SocketException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * [NetworkMonitor] on the desktop. The JDK tells of no network changes, so this looks every [interval] at the
 * computer's usable addresses ([addresses]): online while there is one.
 *
 * When the addresses change while online (Wi-Fi to Ethernet, a new address after waking up), it reports offline then
 * online again, so [com.mowtiie.writa.feature.notes.sync.ReconnectSync] treats it as the reconnect it is and uploads
 * what is waiting. Windows does not say whether a network reaches the internet (what Android calls validated): on one
 * that does not, the upload fails and the changes stay queued for the next try, as on a captive network on the phone.
 */
class PollingNetworkMonitor(
    private val addresses: () -> Set<String> = ::usableAddresses,
    private val interval: Duration = 5.seconds,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : NetworkMonitor {
    override val isOnline: Flow<Boolean> =
        flow {
            var last: Set<String>? = null
            while (true) {
                val now =
                    try {
                        addresses()
                    } catch (_: SocketException) {
                        emptySet()
                    }
                val online = now.isNotEmpty()
                // Still online, but on another network: a reconnect.
                if (online && !last.isNullOrEmpty() && now != last) emit(false)
                emit(online)
                last = now
                delay(interval)
            }
        }.distinctUntilChanged().flowOn(dispatcher)
}

/**
 * The addresses of the adapters that could carry traffic: up, not the loopback, and not link-local (an adapter with
 * no network assigns itself 169.254.x.x or fe80::).
 */
internal fun usableAddresses(): Set<String> =
    NetworkInterface
        .networkInterfaces()
        .filter { it.isUp && !it.isLoopback }
        .flatMap { adapter -> adapter.inetAddresses().filter { !it.isLoopbackAddress && !it.isLinkLocalAddress } }
        .map { it.hostAddress }
        .toList()
        .toSet()

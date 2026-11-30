package com.mowtiie.writa.feature.notes.sync

import com.mowtiie.writa.core.network.NetworkMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/** Uploads what is waiting whenever the device comes online, which includes the moment the app starts online. */
class ReconnectSync(
    private val networkMonitor: NetworkMonitor,
    private val syncEngine: SyncEngine,
    private val scope: CoroutineScope,
) {
    fun start() {
        scope.launch {
            networkMonitor.isOnline
                .distinctUntilChanged()
                .filter { it }
                .collect { syncEngine.trigger() }
        }
    }
}

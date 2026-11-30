package com.mowtiie.writa.core.network

import kotlinx.coroutines.flow.Flow

interface NetworkMonitor {
    /** True while the device has a default network that has been checked to reach the internet. */
    val isOnline: Flow<Boolean>
}

/**
 * What the default-network callbacks add up to. Callbacks can arrive in any order when the default network
 * changes (Wi-Fi to mobile data), so the state follows the current network only and ignores the others.
 */
class DefaultNetworkState {
    private var current: Any? = null
    private var validated = false

    val isOnline: Boolean get() = current != null && validated

    fun onAvailable(network: Any) {
        current = network
        validated = false
    }

    fun onCapabilitiesChanged(
        network: Any,
        validated: Boolean,
    ) {
        if (network == current) this.validated = validated
    }

    fun onLost(network: Any) {
        if (network == current) {
            current = null
            validated = false
        }
    }
}

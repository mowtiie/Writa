package com.mowtiie.writa.core.perf

import kotlin.concurrent.Volatile

/**
 * Named moments, such as the notes first being listed, for measuring how long the app takes to get there. Nothing
 * listens unless the desktop app is started with `writa.trace`.
 */
object Trace {
    @Volatile
    var listener: ((name: String) -> Unit)? = null

    fun mark(name: String) {
        listener?.invoke(name)
    }
}

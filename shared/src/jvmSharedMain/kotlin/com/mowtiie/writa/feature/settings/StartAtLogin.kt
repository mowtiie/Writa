package com.mowtiie.writa.feature.settings

/**
 * Starting Writa when the user signs in to the computer (the desktop's "Start with Windows"). The phone has none.
 * Calls may block (they read and write the system's settings): make them off the main thread.
 */
interface StartAtLogin {
    /** Whether it can be set at all: only for the installed app, as a development run has nothing to start. */
    val available: Boolean

    fun isEnabled(): Boolean

    /** Turns it on or off; false if the system refused. */
    fun setEnabled(enabled: Boolean): Boolean
}

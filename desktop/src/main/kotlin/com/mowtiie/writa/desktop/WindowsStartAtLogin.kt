package com.mowtiie.writa.desktop

import com.mowtiie.writa.feature.settings.StartAtLogin
import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg

/**
 * "Start with Windows": a value under the current user's Run key (no admin rights) that starts [exe] with
 * [BACKGROUND_ARG] when the user signs in. [exe] is the installed `Writa.exe`, which jpackage's launcher names in
 * `jpackage.app-path`; a development run has none, so it can't be set there. On is when the value starts this
 * [exe]: one left by an older install elsewhere reads as off, and turning it on points it here.
 */
internal class WindowsStartAtLogin(
    private val exe: String? = System.getProperty("jpackage.app-path"),
    private val key: String = RUN_KEY,
    private val name: String = VALUE_NAME,
) : StartAtLogin {
    override val available: Boolean get() = exe != null

    private val command: String? get() = exe?.let { "\"$it\" $BACKGROUND_ARG" }

    override fun isEnabled(): Boolean =
        runCatching {
            Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, key, name) &&
                Advapi32Util.registryGetStringValue(WinReg.HKEY_CURRENT_USER, key, name) == command
        }.getOrDefault(false)

    override fun setEnabled(enabled: Boolean): Boolean {
        val command = command ?: return false
        return runCatching {
            if (enabled) {
                if (!Advapi32Util.registryKeyExists(WinReg.HKEY_CURRENT_USER, key)) {
                    Advapi32Util.registryCreateKey(WinReg.HKEY_CURRENT_USER, key)
                }
                Advapi32Util.registrySetStringValue(WinReg.HKEY_CURRENT_USER, key, name, command)
            } else if (Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, key, name)) {
                Advapi32Util.registryDeleteValue(WinReg.HKEY_CURRENT_USER, key, name)
            }
            true
        }.getOrDefault(false)
    }

    companion object {
        /** Started this way, Writa stays in the tray (or minimized), out of the way. */
        const val BACKGROUND_ARG = "--background"
        const val RUN_KEY = "Software\\Microsoft\\Windows\\CurrentVersion\\Run"
        const val VALUE_NAME = "Writa"
    }
}

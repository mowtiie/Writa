package com.mowtiie.writa.desktop

import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.util.UUID

/**
 * "Start with Windows" against the real registry, under a throwaway key of the current user's (never the real Run
 * key), deleted afterwards.
 */
class WindowsStartAtLoginTest {
    private val parent = "Software\\WritaTest-${UUID.randomUUID()}"
    private val key = "$parent\\Run"
    private val exe = "C:\\Program Files\\Writa\\Writa.exe"

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @After
    fun cleanUp() {
        for (path in listOf(key, parent)) {
            if (Advapi32Util.registryKeyExists(WinReg.HKEY_CURRENT_USER, path)) {
                Advapi32Util.registryDeleteKey(WinReg.HKEY_CURRENT_USER, path)
            }
        }
    }

    private fun startup(exe: String? = this.exe) = WindowsStartAtLogin(exe, key, "Writa")

    @Test
    fun turningItOnWritesTheInstalledAppInTheBackgroundAndOffRemovesIt() {
        val startup = startup()
        assertTrue(startup.available)
        assertFalse(startup.isEnabled())

        assertTrue(startup.setEnabled(true))
        assertTrue(startup.isEnabled())
        assertEquals(
            "\"$exe\" --background",
            Advapi32Util.registryGetStringValue(WinReg.HKEY_CURRENT_USER, key, "Writa"),
        )

        assertTrue(startup.setEnabled(false))
        assertFalse(startup.isEnabled())
        assertFalse(Advapi32Util.registryValueExists(WinReg.HKEY_CURRENT_USER, key, "Writa"))
        assertTrue(startup.setEnabled(false)) // already off
    }

    @Test
    fun anEntryForAnotherInstallReadsAsOffAndTurningItOnPointsItHere() {
        Advapi32Util.registryCreateKey(WinReg.HKEY_CURRENT_USER, parent)
        Advapi32Util.registryCreateKey(WinReg.HKEY_CURRENT_USER, key)
        Advapi32Util.registrySetStringValue(WinReg.HKEY_CURRENT_USER, key, "Writa", "\"D:\\Old\\Writa.exe\"")
        val startup = startup()
        assertFalse(startup.isEnabled())

        assertTrue(startup.setEnabled(true))
        assertTrue(startup.isEnabled())
    }

    @Test
    fun aDevelopmentRunHasNothingToStart() {
        val startup = startup(exe = null)
        assertFalse(startup.available)
        assertFalse(startup.setEnabled(true))
        assertFalse(startup.isEnabled())
        assertFalse(Advapi32Util.registryKeyExists(WinReg.HKEY_CURRENT_USER, key))
    }
}

package com.mowtiie.writa.desktop

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.awt.Frame

class WindowChromeTest {
    @Test
    fun coloursGoToWindowsAsBlueGreenRed() {
        assertEquals(0x00332211, WindowChrome.colorRef(Color(0xFF112233)))
        assertEquals(0x00FFFFFF, WindowChrome.colorRef(Color.White))
        assertEquals(0, WindowChrome.colorRef(Color.Black))
    }

    @Test
    fun windowsTakesTheTitleBarColours() {
        assumeTrue(System.getProperty("os.name").startsWith("Windows"))
        // A native window that is never shown: nothing appears on the screen.
        val frame = Frame()
        try {
            frame.addNotify()
            val took = WindowChrome.apply(frame, Color(0xFF2D3139), Color(0xFFE2E2E9), Color(0xFF44474E), dark = true)
            val windows11 =
                System.getProperty("os.version").toDouble() >= 10.0 &&
                    (System.getProperty("os.name").contains("11") || build() >= 22000)
            if (windows11) assertTrue("Windows 11 took the colours", took)
        } finally {
            frame.dispose()
        }
    }

    /** Windows' build number, from the registry, or 0 when it can't be read. */
    private fun build(): Int =
        runCatching {
            com.sun.jna.platform.win32.Advapi32Util
                .registryGetStringValue(
                    com.sun.jna.platform.win32.WinReg.HKEY_LOCAL_MACHINE,
                    "SOFTWARE\\Microsoft\\Windows NT\\CurrentVersion",
                    "CurrentBuildNumber",
                ).toInt()
        }.getOrDefault(0)
}

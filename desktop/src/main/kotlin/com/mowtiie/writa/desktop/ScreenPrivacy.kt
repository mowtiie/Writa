package com.mowtiie.writa.desktop

import com.sun.jna.Native
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import java.awt.Window

/**
 * The Screen privacy setting on Windows: the window is left out of screenshots, screen recordings and screen sharing
 * (it shows as blank there), as `FLAG_SECURE` does on Android. Windows 10 version 2004 and later; on older versions,
 * or anywhere the call fails, the window simply stays capturable.
 */
internal object ScreenPrivacy {
    private const val WDA_NONE = 0x0
    private const val WDA_EXCLUDEFROMCAPTURE = 0x11

    @Suppress("FunctionName")
    private interface User32Affinity : StdCallLibrary {
        fun SetWindowDisplayAffinity(
            hWnd: WinDef.HWND,
            dwAffinity: Int,
        ): Boolean
    }

    private val user32: User32Affinity? by lazy {
        runCatching { Native.load("user32", User32Affinity::class.java, W32APIOptions.DEFAULT_OPTIONS) }.getOrNull()
    }

    /** Keeps [window] out of captures when [on], or lets it be captured again; true if Windows took it. */
    fun apply(
        window: Window,
        on: Boolean,
    ): Boolean {
        val library = user32 ?: return false
        return runCatching {
            val hwnd = WinDef.HWND(Native.getWindowPointer(window))
            library.SetWindowDisplayAffinity(hwnd, if (on) WDA_EXCLUDEFROMCAPTURE else WDA_NONE)
        }.getOrDefault(false)
    }
}

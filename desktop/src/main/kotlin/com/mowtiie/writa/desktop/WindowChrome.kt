package com.mowtiie.writa.desktop

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.sun.jna.Native
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.platform.win32.WinNT
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import java.awt.Window

/**
 * The window's title bar in Writa's colours: Windows keeps drawing it (its buttons, snap layouts, resizing and shadow
 * stay as they are), in the rail's colour with the app's text colour, dark when the app is. Windows 11 takes the
 * colours; Windows 10 takes dark mode only, and anything older leaves the bar as it was.
 */
internal object WindowChrome {
    private const val DWMWA_USE_IMMERSIVE_DARK_MODE = 20
    private const val DWMWA_BORDER_COLOR = 34
    private const val DWMWA_CAPTION_COLOR = 35
    private const val DWMWA_TEXT_COLOR = 36

    @Suppress("FunctionName")
    private interface Dwm : StdCallLibrary {
        fun DwmSetWindowAttribute(
            hwnd: WinDef.HWND,
            attribute: Int,
            value: IntByReference,
            size: Int,
        ): WinNT.HRESULT
    }

    private val dwm: Dwm? by lazy {
        runCatching { Native.load("dwmapi", Dwm::class.java, W32APIOptions.DEFAULT_OPTIONS) }.getOrNull()
    }

    /**
     * Colours [window]'s title bar: [caption] behind, [text] for the title, [border] round the window. True if Windows
     * took every part (Windows 10 refuses the colours, which is fine).
     */
    fun apply(
        window: Window,
        caption: Color,
        text: Color,
        border: Color,
        dark: Boolean,
    ): Boolean {
        val library = dwm ?: return false
        return runCatching {
            val hwnd = WinDef.HWND(Native.getWindowPointer(window))

            fun set(
                attribute: Int,
                value: Int,
            ) = library.DwmSetWindowAttribute(hwnd, attribute, IntByReference(value), Int.SIZE_BYTES)
            listOf(
                set(DWMWA_USE_IMMERSIVE_DARK_MODE, if (dark) 1 else 0),
                set(DWMWA_CAPTION_COLOR, colorRef(caption)),
                set(DWMWA_TEXT_COLOR, colorRef(text)),
                set(DWMWA_BORDER_COLOR, colorRef(border)),
            ).all { it.toInt() == 0 }
        }.getOrDefault(false)
    }

    /** [color] as Windows' COLORREF: `0x00BBGGRR`, without alpha. */
    internal fun colorRef(color: Color): Int {
        val argb = color.toArgb()
        val red = (argb shr 16) and 0xFF
        val green = (argb shr 8) and 0xFF
        val blue = argb and 0xFF
        return (blue shl 16) or (green shl 8) or red
    }
}

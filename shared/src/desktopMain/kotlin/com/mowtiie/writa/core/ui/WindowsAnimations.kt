package com.mowtiie.writa.core.ui

import com.sun.jna.Native
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions

/*
 * Windows' "Animation effects" (Settings, Accessibility), which Java does not pass on.
 */

private const val SPI_GETCLIENTAREAANIMATION = 0x1042

@Suppress("FunctionName")
private interface SystemParameters : StdCallLibrary {
    fun SystemParametersInfo(
        action: Int,
        param: Int,
        value: IntByReference,
        winIni: Int,
    ): Boolean
}

/** False when the user has turned animations off; read once, and true where Windows cannot be asked. */
internal val windowsAnimations: Boolean by lazy {
    runCatching {
        val user32 = Native.load("user32", SystemParameters::class.java, W32APIOptions.DEFAULT_OPTIONS)
        val on = IntByReference(1)
        !user32.SystemParametersInfo(SPI_GETCLIENTAREAANIMATION, 0, on, 0) || on.value != 0
    }.getOrDefault(true)
}

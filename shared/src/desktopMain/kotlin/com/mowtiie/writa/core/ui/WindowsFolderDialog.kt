package com.mowtiie.writa.core.ui

import com.sun.jna.Function
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.WString
import com.sun.jna.platform.win32.Guid
import com.sun.jna.platform.win32.Ole32
import com.sun.jna.platform.win32.WTypes
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference
import java.awt.Window

/**
 * Windows' folder picker (`IFileOpenDialog` set to pick folders), which AWT's `FileDialog` cannot show. Called
 * through COM by the position of each method in the interface.
 */
internal object WindowsFolderDialog {
    private val CLSID_FILE_OPEN_DIALOG = Guid.CLSID("{DC1C5A9C-E88A-4DDE-A5A1-60F82A20AEF7}")
    private val IID_FILE_OPEN_DIALOG = Guid.IID("{D57C7288-D4AD-4768-BE02-9D969532D960}")

    private const val RELEASE = 2
    private const val SHOW = 3
    private const val SET_OPTIONS = 9
    private const val GET_OPTIONS = 10
    private const val SET_TITLE = 17
    private const val GET_RESULT = 20

    /** `IShellItem::GetDisplayName`. */
    private const val GET_DISPLAY_NAME = 5

    private const val PICK_FOLDERS = 0x20
    private const val FORCE_FILE_SYSTEM = 0x40
    private const val FILE_SYSTEM_PATH = 0x80058000.toInt()

    /** Shows the dialog over [owner] and waits; the folder's path, or null when cancelled. Not on the UI thread. */
    fun choose(
        owner: Window?,
        title: String,
    ): String? =
        withDialog(title) { dialog ->
            // Cancelling is a failure result, like any other reason for there being no folder.
            if (call(dialog, SHOW, owner?.let { Native.getWindowPointer(it) }) < 0) return@withDialog null
            val item = PointerByReference()
            if (call(dialog, GET_RESULT, item) < 0) return@withDialog null
            try {
                pathOf(item.value)
            } finally {
                call(item.value, RELEASE)
            }
        }

    /** [block] with a dialog that is set up and not yet shown. */
    fun <T> withDialog(
        title: String,
        block: (Pointer) -> T,
    ): T {
        // A dialog needs a single-threaded apartment; a thread already set up another way keeps its own.
        val started = Ole32.INSTANCE.CoInitializeEx(null, Ole32.COINIT_APARTMENTTHREADED).toInt() >= 0
        try {
            val made = PointerByReference()
            val result =
                Ole32.INSTANCE.CoCreateInstance(
                    CLSID_FILE_OPEN_DIALOG,
                    null,
                    WTypes.CLSCTX_INPROC_SERVER,
                    IID_FILE_OPEN_DIALOG,
                    made,
                )
            check(result.toInt() >= 0) { "No folder dialog" }
            val dialog = made.value
            try {
                val options = IntByReference()
                check(call(dialog, GET_OPTIONS, options) >= 0)
                check(call(dialog, SET_OPTIONS, options.value or PICK_FOLDERS or FORCE_FILE_SYSTEM) >= 0)
                check(call(dialog, SET_TITLE, WString(title)) >= 0)
                return block(dialog)
            } finally {
                call(dialog, RELEASE)
            }
        } finally {
            if (started) Ole32.INSTANCE.CoUninitialize()
        }
    }

    /** The file system path of a shell item, or null if it has none. */
    fun pathOf(item: Pointer): String? {
        val name = PointerByReference()
        if (call(item, GET_DISPLAY_NAME, FILE_SYSTEM_PATH, name) < 0) return null
        return try {
            name.value.getWideString(0)
        } finally {
            Ole32.INSTANCE.CoTaskMemFree(name.value)
        }
    }

    private fun call(
        target: Pointer,
        method: Int,
        vararg arguments: Any?,
    ): Int {
        val address = target.getPointer(0).getPointer(method.toLong() * Native.POINTER_SIZE)
        return Function.getFunction(address, Function.ALT_CONVENTION).invokeInt(arrayOf(target, *arguments))
    }
}

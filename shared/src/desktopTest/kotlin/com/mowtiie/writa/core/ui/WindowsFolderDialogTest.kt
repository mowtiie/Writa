package com.mowtiie.writa.core.ui

import com.sun.jna.Function
import com.sun.jna.Platform
import com.sun.jna.WString
import com.sun.jna.platform.win32.Guid
import com.sun.jna.platform.win32.Ole32
import com.sun.jna.ptr.PointerByReference
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The COM calls behind the folder dialog, without showing it: a wrong method position would crash here. */
class WindowsFolderDialogTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun theDialogCanBeMadeAndSetUp() {
        assumeTrue(Platform.isWindows())

        assertEquals("ready", WindowsFolderDialog.withDialog("Title") { "ready" })
    }

    @Test
    fun aShellItemGivesItsPath() {
        assumeTrue(Platform.isWindows())
        val chosen = folder.newFolder("Notes ✓").canonicalFile

        Ole32.INSTANCE.CoInitializeEx(null, Ole32.COINIT_APARTMENTTHREADED)
        try {
            val item = PointerByReference()
            Function
                .getFunction("shell32", "SHCreateItemFromParsingName")
                .invokeInt(
                    arrayOf(
                        WString(chosen.path),
                        null,
                        Guid.IID("{43826D1E-E718-42EE-BC55-A1E261C37BFE}"),
                        item,
                    ),
                )

            assertEquals(chosen.path, WindowsFolderDialog.pathOf(item.value))
        } finally {
            Ole32.INSTANCE.CoUninitialize()
        }
    }
}

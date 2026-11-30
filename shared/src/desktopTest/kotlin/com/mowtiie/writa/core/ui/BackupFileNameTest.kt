package com.mowtiie.writa.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals

/** The path the desktop's Save dialog gives, as the backup is written. */
class BackupFileNameTest {
    @Test
    fun aNameTypedWithoutTheExtensionGetsIt() {
        assertEquals("C:\\Notes\\writa_backup.json", withJsonExtension("C:\\Notes\\writa_backup"))
    }

    @Test
    fun aNameWithTheExtensionIsKeptAsItIs() {
        assertEquals("C:\\Notes\\backup.JSON", withJsonExtension("C:\\Notes\\backup.JSON"))
        assertEquals("C:\\Notes\\backup.json", withJsonExtension("C:\\Notes\\backup.json"))
    }
}

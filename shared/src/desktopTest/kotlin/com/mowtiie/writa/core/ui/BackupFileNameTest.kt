package com.mowtiie.writa.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals

/** The path the desktop's Save dialog gives, as the backup is written. */
class BackupFileNameTest {
    @Test
    fun aNameTypedWithoutTheExtensionGetsIt() {
        assertEquals("C:\\Notes\\writa_backup.json", withExtension("C:\\Notes\\writa_backup", ".json"))
        assertEquals("C:\\Notes\\writa_notes.zip", withExtension("C:\\Notes\\writa_notes", ".zip"))
    }

    @Test
    fun aNameWithTheExtensionIsKeptAsItIs() {
        assertEquals("C:\\Notes\\backup.JSON", withExtension("C:\\Notes\\backup.JSON", ".json"))
        assertEquals("C:\\Notes\\backup.json", withExtension("C:\\Notes\\backup.json", ".json"))
    }
}

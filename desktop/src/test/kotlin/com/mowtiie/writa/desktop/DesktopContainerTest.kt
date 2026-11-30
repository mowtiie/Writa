package com.mowtiie.writa.desktop

import com.mowtiie.writa.core.assets.AssetReader
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** The real desktop graph over a temporary folder: Room on bundled SQLite, the DPAPI key, DataStore and assets. */
class DesktopContainerTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun aNoteSavedWithoutAnAccountIsThereAfterARestartAndEncryptedOnDisk() {
        val first = DesktopContainer(folder.root)
        runBlocking {
            first.noteRepository.create("Desktop note", "Body text, kept secret", listOf("work"), pinned = true)
        }
        first.close()

        val second = DesktopContainer(folder.root)
        val notes = runBlocking { second.noteRepository.observeActive().first() }
        second.close()

        assertEquals(listOf("Desktop note"), notes.map { it.title })
        assertEquals(listOf("work"), notes.single().tags)
        assertTrue(notes.single().pinned)
        assertTrue(File(folder.root, "cache.key").exists())
        val database = File(folder.root, "writa.db").readBytes().toString(Charsets.ISO_8859_1)
        assertFalse("the note's text is in the database file in the clear", database.contains("kept secret"))
    }

    @Test
    fun settingsAreKeptAcrossRestarts() {
        val first = DesktopContainer(folder.root)
        runBlocking { first.settingsStore.setDynamicColor(true) }
        first.close()

        val second = DesktopContainer(folder.root)
        val dynamicColor =
            runBlocking {
                second.settingsStore.settings
                    .first()
                    .dynamicColor
            }
        second.close()

        assertTrue(dynamicColor)
    }

    @Test
    fun theLicenceAndTheSetupSqlShipInsideTheApp() {
        val container = DesktopContainer(folder.root)

        val license = runBlocking { container.assets.read(AssetReader.LICENSE) }
        val schema = runBlocking { container.assets.read(AssetReader.SCHEMA) }

        assertEquals(File("../app/src/main/assets/license.txt").readText(), license)
        assertEquals(File("../schema.sql").readText(), schema)
        container.close()
    }
}

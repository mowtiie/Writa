package com.mowtiie.writa.desktop.security

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.GeneralSecurityException
import kotlin.test.assertFailsWith

/** Real DPAPI, so these run on Windows only (the desktop app's only platform). */
class DesktopSecurityTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val dpapi = Dpapi("test_purpose")

    @Before
    fun onWindows() = assumeTrue(System.getProperty("os.name").startsWith("Windows"))

    @Test
    fun dpapiRoundTrips() {
        val data = "secret bytes".toByteArray()

        val sealed = dpapi.protect(data)

        assertNotEquals(String(data), String(sealed))
        assertArrayEquals(data, dpapi.unprotect(sealed))
    }

    @Test
    fun dpapiRefusesDamagedData() {
        val sealed = dpapi.protect("secret".toByteArray())
        sealed[sealed.size / 2] = (sealed[sealed.size / 2].toInt() xor 0xFF).toByte()

        assertFailsWith<GeneralSecurityException> { dpapi.unprotect(sealed) }
    }

    @Test
    fun dpapiRefusesDataProtectedForAnotherPurpose() {
        val sealed = Dpapi("other_purpose").protect("secret".toByteArray())

        assertFailsWith<GeneralSecurityException> { dpapi.unprotect(sealed) }
    }

    @Test
    fun theKeyIsCreatedOnceAndOpensAgainLater() {
        val file = File(folder.root, "cache.key")

        val first = DpapiKeyFile(file, dpapi).getOrCreate()
        val again = DpapiKeyFile(file, dpapi).getOrCreate()

        assertEquals(32, first.encoded.size)
        assertArrayEquals(first.encoded, again.encoded)
        assertNull(File(folder.root, "cache.key.tmp").takeIf { it.exists() })
    }

    @Test
    fun aDamagedKeyFileFailsCleanlyAndIsNotReplaced() {
        val file = File(folder.root, "cache.key")
        DpapiKeyFile(file, dpapi).getOrCreate()
        val damaged = file.readBytes().also { it[it.size / 2] = (it[it.size / 2].toInt() xor 0xFF).toByte() }
        file.writeBytes(damaged)

        assertFailsWith<GeneralSecurityException> { DpapiKeyFile(file, dpapi).getOrCreate() }
        assertArrayEquals(damaged, file.readBytes())
    }

    @Test
    fun notesEncryptedWithTheKeyOpenOnlyForTheirRow() {
        val crypto = KeyFileNoteCrypto(DpapiKeyFile(File(folder.root, "cache.key"), dpapi))

        val stored = crypto.encrypt(1, "my note")

        assertEquals("my note", crypto.decrypt(1, stored))
        assertNull(crypto.decrypt(2, stored))
    }

    @Test
    fun notesCannotBeReadWhenTheKeyFileIsDamaged() {
        val file = File(folder.root, "cache.key")
        val stored = KeyFileNoteCrypto(DpapiKeyFile(file, dpapi)).encrypt(1, "my note")
        file.writeBytes(file.readBytes().also { it[it.size / 2] = (it[it.size / 2].toInt() xor 0xFF).toByte() })

        val crypto = KeyFileNoteCrypto(DpapiKeyFile(file, dpapi))

        assertNull(crypto.decrypt(1, stored))
        assertFailsWith<GeneralSecurityException> { crypto.encrypt(1, "new text") }
    }

    @Test
    fun secureStorageKeepsValuesAcrossOpens() {
        val factory = FileSecureStorageFactory(File(folder.root, "session.properties"), keyFile())

        factory.open().putAll(mapOf("token" to "abc", "refresh" to "def"))
        factory.open().putAll(mapOf("refresh" to null))

        val reopened = FileSecureStorageFactory(File(folder.root, "session.properties"), keyFile()).open()
        assertEquals("abc", reopened.get("token"))
        assertNull(reopened.get("refresh"))
        assertEquals(false, File(folder.root, "session.properties").readText().contains("abc"))
    }

    @Test
    fun destroyingTheSecureStorageRemovesItsFiles() {
        val factory = FileSecureStorageFactory(File(folder.root, "session.properties"), keyFile())
        factory.open().putAll(mapOf("token" to "abc"))

        factory.destroy()

        assertEquals(false, File(folder.root, "session.properties").exists())
        assertEquals(false, File(folder.root, "session.key").exists())
        assertNull(factory.open().get("token"))
    }

    private fun keyFile() = DpapiKeyFile(File(folder.root, "session.key"), dpapi)
}

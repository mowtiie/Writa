package com.mowtiie.writa.desktop.security

import java.io.File
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

/**
 * An AES-256 key kept in [file], protected by [protector] (Windows DPAPI in the app), the desktop's stand-in for a
 * key in the Android Keystore. Created on first use, then read once and kept in memory.
 *
 * A file that exists but cannot be opened is never replaced: what it protects would be lost for good. Reads then
 * fail with [GeneralSecurityException], so encrypting fails and decrypting finds nothing, as on Android when a
 * Keystore key is gone.
 */
class DpapiKeyFile(
    private val file: File,
    private val protector: DataProtector,
) {
    private val lock = Any()

    @Volatile
    private var cached: SecretKey? = null

    @Throws(GeneralSecurityException::class)
    fun getOrCreate(): SecretKey = cached ?: synchronized(lock) { cached ?: load().also { cached = it } }

    /** Deletes the key, so a broken store can be recreated from scratch. */
    fun delete() {
        synchronized(lock) {
            cached = null
            file.delete()
        }
    }

    private fun load(): SecretKey =
        try {
            if (file.exists()) read() else create()
        } catch (e: IOException) {
            throw GeneralSecurityException("Cannot use the key file ${file.name}", e)
        }

    private fun read(): SecretKey {
        val raw = protector.unprotect(file.readBytes())
        if (raw.size != KEY_SIZE_BYTES) throw GeneralSecurityException("The key file ${file.name} holds no AES-256 key")
        return SecretKeySpec(raw, ALGORITHM)
    }

    private fun create(): SecretKey {
        val raw = ByteArray(KEY_SIZE_BYTES).also { SecureRandom().nextBytes(it) }
        writeAtomically(protector.protect(raw))
        return SecretKeySpec(raw, ALGORITHM)
    }

    /** Through a temporary file, so a crash mid-write cannot leave a half-written key behind. */
    private fun writeAtomically(bytes: ByteArray) {
        file.parentFile?.mkdirs()
        val temp = File(file.parentFile, "${file.name}.tmp")
        temp.writeBytes(bytes)
        try {
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private companion object {
        const val ALGORITHM = "AES"
        const val KEY_SIZE_BYTES = 32
    }
}

/** Seals bytes so only this user on this computer can open them again. */
interface DataProtector {
    @Throws(GeneralSecurityException::class)
    fun protect(data: ByteArray): ByteArray

    /** Throws [GeneralSecurityException] if [data] is damaged or was protected by another user or for another purpose. */
    @Throws(GeneralSecurityException::class)
    fun unprotect(data: ByteArray): ByteArray
}

package com.mowtiie.writa.desktop.security

import com.mowtiie.writa.core.security.AesGcm
import com.mowtiie.writa.core.security.NoteCrypto
import com.mowtiie.writa.core.security.SecureStorage
import com.mowtiie.writa.core.security.SecureStorageFactory
import com.mowtiie.writa.core.security.ValueSealer
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.GeneralSecurityException
import java.util.Properties

/** [NoteCrypto] with the key from [keyFile]; each value is bound to its row as Android's Keystore version does. */
class KeyFileNoteCrypto(
    keyFile: DpapiKeyFile,
) : NoteCrypto {
    private val sealer = ValueSealer(AesGcm { keyFile.getOrCreate() })

    override fun encrypt(
        rowId: Long,
        plain: String,
    ): String = sealer.seal(entryName(rowId), plain)

    override fun decrypt(
        rowId: Long,
        stored: String,
    ): String? = sealer.unseal(entryName(rowId), stored)

    override fun encrypt(
        rowKey: String,
        plain: String,
    ): String = sealer.seal(rowKey, plain)

    override fun decrypt(
        rowKey: String,
        stored: String,
    ): String? = sealer.unseal(rowKey, stored)

    private fun entryName(rowId: Long) = "note:$rowId"
}

/** The session's secrets, each value sealed with the key from [keyFile] and bound to its name, in [file]. */
class FileSecureStorageFactory(
    private val file: File,
    private val keyFile: DpapiKeyFile,
) : SecureStorageFactory {
    @Throws(GeneralSecurityException::class)
    override fun open(): SecureStorage {
        keyFile.getOrCreate()
        return FileSecureStorage(file, ValueSealer(AesGcm { keyFile.getOrCreate() }))
    }

    override fun destroy() {
        file.delete()
        keyFile.delete()
    }
}

internal class FileSecureStorage(
    private val file: File,
    private val sealer: ValueSealer,
) : SecureStorage {
    private val lock = Any()

    override fun get(name: String): String? =
        synchronized(lock) {
            load().getProperty(name)
        }?.let { sealer.unseal(name, it) }

    @Throws(GeneralSecurityException::class)
    override fun putAll(values: Map<String, String?>) {
        val sealed = values.mapValues { (name, value) -> value?.let { sealer.seal(name, it) } }
        synchronized(lock) {
            val properties = load()
            for ((name, value) in sealed) {
                if (value == null) properties.remove(name) else properties.setProperty(name, value)
            }
            save(properties)
        }
    }

    override fun clear() {
        synchronized(lock) { file.delete() }
    }

    /** A missing or unreadable file reads as empty, as Android's preferences do. */
    private fun load(): Properties =
        Properties().also { properties ->
            try {
                if (file.exists()) file.reader(Charsets.UTF_8).use { properties.load(it) }
            } catch (_: IOException) {
                properties.clear()
            } catch (_: IllegalArgumentException) {
                properties.clear()
            }
        }

    private fun save(properties: Properties) {
        try {
            file.parentFile?.mkdirs()
            val temp = File(file.parentFile, "${file.name}.tmp")
            temp.writer(Charsets.UTF_8).use { properties.store(it, null) }
            Files.move(
                temp.toPath(),
                file.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        } catch (e: IOException) {
            throw GeneralSecurityException("Cannot save ${file.name}", e)
        }
    }
}

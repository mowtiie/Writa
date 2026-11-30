package com.mowtiie.writa.core.security

/** [NoteCrypto] with an AES-GCM key kept in the Android Keystore under [keyAlias]. */
class KeystoreNoteCrypto(
    keyAlias: String,
) : NoteCrypto {
    private val sealer = ValueSealer(AesGcm { KeystoreKeys.getOrCreate(keyAlias) })

    override fun encrypt(
        rowId: Long,
        plain: String,
    ): String = sealer.seal(entryName(rowId), plain)

    override fun decrypt(
        rowId: Long,
        stored: String,
    ): String? = sealer.unseal(entryName(rowId), stored)

    private fun entryName(rowId: Long) = "note:$rowId"
}

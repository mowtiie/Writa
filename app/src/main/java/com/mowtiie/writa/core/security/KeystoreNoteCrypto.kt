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

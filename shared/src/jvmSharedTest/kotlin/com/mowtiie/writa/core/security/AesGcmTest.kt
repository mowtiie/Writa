package com.mowtiie.writa.core.security

import java.security.GeneralSecurityException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class AesGcmTest {
    private fun newKey(): SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    private val key = newKey()
    private val aesGcm = AesGcm { key }
    private val aad = "name".toByteArray()
    private val plaintext = "secret".toByteArray()

    @Test
    fun decryptReturnsWhatWasEncrypted() {
        val blob = aesGcm.encrypt(aad, plaintext)

        assertContentEquals(plaintext, aesGcm.decrypt(aad, blob))
    }

    @Test
    fun everyEncryptionUsesAFreshIv() {
        val first = aesGcm.encrypt(aad, plaintext)
        val second = aesGcm.encrypt(aad, plaintext)

        assertFalse(first.contentEquals(second))
    }

    @Test
    fun differentAssociatedDataIsRejected() {
        val blob = aesGcm.encrypt(aad, plaintext)

        assertFailsWith<GeneralSecurityException> { aesGcm.decrypt("other".toByteArray(), blob) }
    }

    @Test
    fun aDifferentKeyIsRejected() {
        val blob = aesGcm.encrypt(aad, plaintext)
        val other = newKey()

        assertFailsWith<GeneralSecurityException> { AesGcm { other }.decrypt(aad, blob) }
    }

    @Test
    fun aTamperedCiphertextIsRejected() {
        val blob = aesGcm.encrypt(aad, plaintext)
        blob[blob.lastIndex] = (blob.last().toInt() xor 1).toByte()

        assertFailsWith<GeneralSecurityException> { aesGcm.decrypt(aad, blob) }
    }

    @Test
    fun aTooShortBlobIsRejected() {
        assertFailsWith<GeneralSecurityException> { aesGcm.decrypt(aad, ByteArray(12)) }
        assertFailsWith<GeneralSecurityException> { aesGcm.decrypt(aad, ByteArray(0)) }
    }
}

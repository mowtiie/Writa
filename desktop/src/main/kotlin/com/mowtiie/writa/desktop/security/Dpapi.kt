package com.mowtiie.writa.desktop.security

import com.sun.jna.LastErrorException
import com.sun.jna.platform.win32.Crypt32Util
import com.sun.jna.platform.win32.Win32Exception
import com.sun.jna.platform.win32.WinCrypt
import java.security.GeneralSecurityException

/**
 * Windows DPAPI for the current user: the data opens only for the same Windows account (on any computer it roams
 * to). [purpose] is mixed in as extra entropy, so data protected for one purpose does not open for another.
 */
class Dpapi(
    purpose: String,
) : DataProtector {
    private val entropy = purpose.toByteArray(Charsets.UTF_8)

    override fun protect(data: ByteArray): ByteArray =
        windows {
            Crypt32Util.cryptProtectData(data, entropy, WinCrypt.CRYPTPROTECT_UI_FORBIDDEN, "Writa", null)
        }

    override fun unprotect(data: ByteArray): ByteArray =
        windows { Crypt32Util.cryptUnprotectData(data, entropy, WinCrypt.CRYPTPROTECT_UI_FORBIDDEN, null) }

    private inline fun windows(call: () -> ByteArray): ByteArray =
        try {
            call()
        } catch (e: Win32Exception) {
            throw GeneralSecurityException("DPAPI failed: ${e.message}", e)
        } catch (e: LastErrorException) {
            throw GeneralSecurityException("DPAPI failed: ${e.message}", e)
        } catch (e: UnsatisfiedLinkError) {
            throw GeneralSecurityException("DPAPI is not available", e)
        }
}

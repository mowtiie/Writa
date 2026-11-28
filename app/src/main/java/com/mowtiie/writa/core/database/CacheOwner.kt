package com.mowtiie.writa.core.database

import java.security.MessageDigest

/**
 * Names who the cached notes belong to: [LOCAL] when nobody is signed in, or one account on one server. The cache
 * uses it to tell when someone signs in or out, and what to do with the notes it already holds.
 */
object CacheOwner {
    /** Nobody is signed in: the notes belong to this device. Account owners are hex digests, so they never match. */
    const val LOCAL = "local"

    fun of(
        baseUrl: String,
        email: String,
    ): String {
        val digest = MessageDigest.getInstance("SHA-256").digest("$baseUrl$SEPARATOR$email".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private const val SEPARATOR = '\n'
}

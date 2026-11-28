package com.mowtiie.writa.navigation

import com.mowtiie.writa.core.datastore.Connection
import com.mowtiie.writa.core.security.Session

/**
 * How far the user is with backing up and syncing their notes. The notes themselves never depend on it: they are
 * kept on this device either way.
 */
enum class AuthState {
    /** No server yet: the notes are kept only on this device. */
    NotConfigured,

    /** A server, but nobody signed in. */
    SignedOut,

    SignedIn,
    ;

    companion object {
        fun of(
            connection: Connection?,
            session: Session?,
        ): AuthState =
            when {
                connection == null -> NotConfigured
                session == null -> SignedOut
                else -> SignedIn
            }
    }
}

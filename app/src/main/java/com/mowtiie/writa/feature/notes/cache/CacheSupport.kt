package com.mowtiie.writa.feature.notes.cache

import com.mowtiie.writa.core.database.CacheOwner
import com.mowtiie.writa.core.datastore.ConnectionStore
import com.mowtiie.writa.core.security.SessionStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.UUID

/** Who the cache currently belongs to: an account on a server, or [CacheOwner.LOCAL] when nobody is signed in. */
interface CacheOwnerSource {
    val owner: Flow<String>
}

class SessionCacheOwnerSource(
    connectionStore: ConnectionStore,
    sessionStore: SessionStore,
) : CacheOwnerSource {
    override val owner: Flow<String> =
        combine(connectionStore.connection, sessionStore.session) { connection, session ->
            val email = session?.email
            if (connection == null || email == null) CacheOwner.LOCAL else CacheOwner.of(connection.baseUrl, email)
        }.distinctUntilChanged()
}

fun interface ClientIdGenerator {
    fun next(): String
}

class UuidClientIdGenerator : ClientIdGenerator {
    override fun next(): String = UUID.randomUUID().toString()
}

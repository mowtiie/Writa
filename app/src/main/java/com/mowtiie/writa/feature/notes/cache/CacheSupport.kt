package com.mowtiie.writa.feature.notes.cache

import com.mowtiie.writa.core.database.CacheOwner
import com.mowtiie.writa.core.datastore.ConnectionStore
import com.mowtiie.writa.core.security.SessionStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Who the cache currently belongs to: an account on a server, or [CacheOwner.LOCAL] when nobody is signed in. */
interface CacheOwnerSource {
    val owner: Flow<String>
}

@Singleton
class SessionCacheOwnerSource
    @Inject
    constructor(
        connectionStore: ConnectionStore,
        sessionStore: SessionStore,
    ) : CacheOwnerSource {
        override val owner: Flow<String> =
            combine(connectionStore.connection, sessionStore.session) { connection, session ->
                val email = session?.email
                if (connection == null || email == null) CacheOwner.LOCAL else CacheOwner.of(connection.baseUrl, email)
            }.distinctUntilChanged()
    }

/** A note to create on this device, for example from a backup. */
data class NewNote(
    val title: String,
    val content: String?,
    val tags: List<String>,
    val pinned: Boolean,
    val archived: Boolean,
)

fun interface ClientIdGenerator {
    fun next(): String
}

class UuidClientIdGenerator
    @Inject
    constructor() : ClientIdGenerator {
        override fun next(): String = UUID.randomUUID().toString()
    }

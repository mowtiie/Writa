package com.mowtiie.writa.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mowtiie.writa.core.datastore.ConnectionStore
import com.mowtiie.writa.core.di.appViewModel
import com.mowtiie.writa.core.security.SessionStore
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.RefreshFailure
import com.mowtiie.writa.feature.notes.RefreshState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant

/** What the desktop rail's sync card says (frames 01 and 04). */
sealed interface SyncStatus {
    /** No server: the notes are kept on this computer only. */
    data object LocalOnly : SyncStatus

    /** A server, but nobody signed in. */
    data object SignedOut : SyncStatus

    data object Syncing : SyncStatus

    /** The server could not be reached; [changes] wait to upload. */
    data class Offline(
        val changes: Int,
    ) : SyncStatus

    /** [changes] are waiting to upload. */
    data class Waiting(
        val changes: Int,
    ) : SyncStatus

    /** The server answered with an error; the next sync tries again. */
    data object Problem : SyncStatus

    /** Everything is up to date, as of [at] (null before the first sync this session). */
    data class Synced(
        val at: Instant?,
    ) : SyncStatus

    companion object {
        fun of(
            auth: AuthState,
            refresh: RefreshState,
            pending: Int,
            lastSynced: Instant?,
        ): SyncStatus =
            when (auth) {
                AuthState.NotConfigured -> {
                    LocalOnly
                }

                AuthState.SignedOut -> {
                    SignedOut
                }

                AuthState.SignedIn -> {
                    when {
                        refresh is RefreshState.Loading -> Syncing
                        refresh is RefreshState.Failed && refresh.reason == RefreshFailure.Offline -> Offline(pending)
                        refresh is RefreshState.Failed && refresh.reason != RefreshFailure.Unavailable -> Problem
                        pending > 0 -> Waiting(pending)
                        else -> Synced(lastSynced)
                    }
                }
            }
    }
}

/**
 * The sync card's status, from the sign-in state, the waiting changes and the repository's refreshes. When the last
 * sync finished is kept here, from the first one this session.
 */
class SyncStatusViewModel(
    connectionStore: ConnectionStore,
    sessionStore: SessionStore,
    private val repository: NoteRepository,
    private val clock: Clock,
) : ViewModel() {
    private val lastSynced = MutableStateFlow<Instant?>(null)

    init {
        viewModelScope.launch {
            var previous: RefreshState = RefreshState.Idle
            repository.refreshState.collect { now ->
                if (previous is RefreshState.Loading && now is RefreshState.Idle) lastSynced.value = clock.instant()
                previous = now
            }
        }
    }

    val status: StateFlow<SyncStatus?> =
        combine(
            connectionStore.connection,
            sessionStore.session,
            repository.refreshState,
            repository.observePendingCount(),
            lastSynced,
        ) { connection, session, refresh, pending, synced ->
            SyncStatus.of(AuthState.of(connection, session), refresh, pending, synced)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    /** Uploads what waits and downloads the rest, as Settings → Sync now does. */
    fun syncNow() {
        viewModelScope.launch { repository.refresh() }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

/** What a click on the sync card does: sync, or open the settings when there is no account to sync with yet. */
enum class SyncCardAction { Sync, OpenSettings }

fun syncCardAction(status: SyncStatus): SyncCardAction =
    when (status) {
        SyncStatus.LocalOnly, SyncStatus.SignedOut -> SyncCardAction.OpenSettings
        else -> SyncCardAction.Sync
    }

/** The sync card's [SyncStatusViewModel], kept as long as the window. */
@Composable
fun rememberSyncStatusViewModel(): SyncStatusViewModel =
    appViewModel { app ->
        SyncStatusViewModel(app.connectionStore, app.sessionStore, app.noteRepository, app.clock)
    }

/** What the sync card shows and what a click on it syncs with. */
class SyncCardState(
    val status: SyncStatus?,
    val onSync: () -> Unit,
)

/** The sync card's state, from the window's [SyncStatusViewModel]. */
@Composable
fun rememberSyncCardState(): SyncCardState {
    val viewModel = rememberSyncStatusViewModel()
    return SyncCardState(collectSyncStatus(viewModel), viewModel::syncNow)
}

/** The sync card's status. */
@Composable
fun collectSyncStatus(viewModel: SyncStatusViewModel = rememberSyncStatusViewModel()): SyncStatus? {
    val status by viewModel.status.collectAsStateWithLifecycle()
    return status
}

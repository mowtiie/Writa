package com.mowtiie.writa.navigation

import com.mowtiie.writa.feature.notes.RefreshFailure
import com.mowtiie.writa.feature.notes.RefreshState
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class SyncStatusTest {
    private val at = Instant.parse("2026-11-30T09:41:00Z")

    private fun of(
        auth: AuthState = AuthState.SignedIn,
        refresh: RefreshState = RefreshState.Idle,
        pending: Int = 0,
    ) = SyncStatus.of(auth, refresh, pending, at)

    @Test
    fun withoutAServerTheNotesAreLocalOnly() {
        assertEquals(SyncStatus.LocalOnly, of(auth = AuthState.NotConfigured, pending = 3))
    }

    @Test
    fun aServerWithNobodySignedInSaysSo() {
        assertEquals(SyncStatus.SignedOut, of(auth = AuthState.SignedOut))
    }

    @Test
    fun aRefreshUnderWayIsSyncing() {
        assertEquals(SyncStatus.Syncing, of(refresh = RefreshState.Loading, pending = 2))
    }

    @Test
    fun anUnreachableServerIsOfflineWithWhatWaits() {
        assertEquals(SyncStatus.Offline(2), of(refresh = RefreshState.Failed(RefreshFailure.Offline), pending = 2))
    }

    @Test
    fun aServerErrorIsAProblem() {
        assertEquals(SyncStatus.Problem, of(refresh = RefreshState.Failed(RefreshFailure.Server)))
    }

    @Test
    fun changesWaitingToUploadAreCounted() {
        assertEquals(SyncStatus.Waiting(3), of(pending = 3))
    }

    @Test
    fun nothingWaitingIsSyncedAndSaysWhen() {
        assertEquals(SyncStatus.Synced(at), of())
    }

    @Test
    fun beingSignedOutMidRefreshIsNotAProblem() {
        assertEquals(
            SyncStatus.Synced(at),
            of(refresh = RefreshState.Failed(RefreshFailure.Unavailable)),
        )
    }

    @Test
    fun aClickSyncsOnceThereIsAnAccountAndOpensTheSettingsBefore() {
        assertEquals(SyncCardAction.OpenSettings, syncCardAction(SyncStatus.LocalOnly))
        assertEquals(SyncCardAction.OpenSettings, syncCardAction(SyncStatus.SignedOut))
        for (status in listOf(
            SyncStatus.Synced(at),
            SyncStatus.Waiting(2),
            SyncStatus.Offline(1),
            SyncStatus.Problem,
        )) {
            assertEquals(SyncCardAction.Sync, syncCardAction(status))
        }
    }
}

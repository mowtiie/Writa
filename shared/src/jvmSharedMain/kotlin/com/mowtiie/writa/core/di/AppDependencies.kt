package com.mowtiie.writa.core.di

import com.mowtiie.writa.core.assets.AssetReader
import com.mowtiie.writa.core.datastore.ConnectionStore
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.core.security.SessionStore
import com.mowtiie.writa.feature.auth.AuthRepository
import com.mowtiie.writa.feature.crash.CrashReportStore
import com.mowtiie.writa.feature.notebooks.NotebookRepository
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.settings.StartAtLogin
import com.mowtiie.writa.feature.settings.backup.BackupService
import com.mowtiie.writa.feature.settings.backup.DocumentOpener
import com.mowtiie.writa.feature.settings.importer.MarkdownImportService
import com.mowtiie.writa.feature.setup.ServerProbe
import com.mowtiie.writa.feature.setup.SetupDefaults
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import java.time.Clock

/**
 * The shared objects the screens build their ViewModels from. Each platform's container provides them: Android's
 * `AppContainer`, and the desktop app's own.
 */
interface AppDependencies {
    val ioDispatcher: CoroutineDispatcher
    val defaultDispatcher: CoroutineDispatcher

    /** Work that must finish even when the screen that started it closes, such as an upload after a save. */
    val applicationScope: CoroutineScope
    val clock: Clock

    val settingsStore: SettingsStore
    val connectionStore: ConnectionStore
    val sessionStore: SessionStore
    val assets: AssetReader
    val documents: DocumentOpener
    val crashReportStore: CrashReportStore
    val serverProbe: ServerProbe
    val setupDefaults: SetupDefaults

    val noteRepository: NoteRepository
    val notebookRepository: NotebookRepository
    val authRepository: AuthRepository
    val backupService: BackupService
    val markdownImportService: MarkdownImportService

    /** The version the About screen shows. */
    val versionName: String

    /** Starting with the computer (the desktop's); none on the phone. */
    val startAtLogin: StartAtLogin? get() = null
}

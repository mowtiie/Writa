package com.mowtiie.writa.desktop

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.mowtiie.writa.core.assets.AssetReader
import com.mowtiie.writa.core.database.AppDatabase
import com.mowtiie.writa.core.datastore.ConnectionStore
import com.mowtiie.writa.core.datastore.PreferencesDataStores
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.core.di.AppDependencies
import com.mowtiie.writa.core.network.HttpClients
import com.mowtiie.writa.core.network.NetworkMonitor
import com.mowtiie.writa.core.network.TokenAuthenticator
import com.mowtiie.writa.core.network.apiJson
import com.mowtiie.writa.core.security.SessionStore
import com.mowtiie.writa.desktop.security.Dpapi
import com.mowtiie.writa.desktop.security.DpapiKeyFile
import com.mowtiie.writa.desktop.security.FileSecureStorageFactory
import com.mowtiie.writa.desktop.security.KeyFileNoteCrypto
import com.mowtiie.writa.feature.auth.AuthRepository
import com.mowtiie.writa.feature.crash.CrashReportStore
import com.mowtiie.writa.feature.notebooks.NotebookCache
import com.mowtiie.writa.feature.notebooks.NotebookCodec
import com.mowtiie.writa.feature.notebooks.NotebookRemoteDataSource
import com.mowtiie.writa.feature.notebooks.NotebookRepository
import com.mowtiie.writa.feature.notebooks.RecordSync
import com.mowtiie.writa.feature.notes.NoteCodec
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.cache.CacheOwnerSource
import com.mowtiie.writa.feature.notes.cache.NoteCache
import com.mowtiie.writa.feature.notes.cache.SessionCacheOwnerSource
import com.mowtiie.writa.feature.notes.cache.UuidClientIdGenerator
import com.mowtiie.writa.feature.notes.remote.NoteRemoteDataSource
import com.mowtiie.writa.feature.notes.sync.DatedConflictTitle
import com.mowtiie.writa.feature.notes.sync.ReconnectSync
import com.mowtiie.writa.feature.notes.sync.SyncEngine
import com.mowtiie.writa.feature.settings.StartAtLogin
import com.mowtiie.writa.feature.settings.backup.BackupFormat
import com.mowtiie.writa.feature.settings.backup.BackupService
import com.mowtiie.writa.feature.settings.backup.DocumentOpener
import com.mowtiie.writa.feature.settings.importer.MarkdownImportService
import com.mowtiie.writa.feature.setup.HttpServerProbe
import com.mowtiie.writa.feature.setup.ServerProbe
import com.mowtiie.writa.feature.setup.SetupDefaults
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.io.File
import java.time.Clock
import java.time.ZoneId

/**
 * The desktop app's dependency graph, as Android's `AppContainer`: each shared object built on first use and kept
 * for the life of the process. Everything is stored under [dir].
 */
class DesktopContainer(
    private val dir: File,
) : AppDependencies {
    // ------------------------------------------------------------- threads and time

    override val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    override val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default

    override val applicationScope: CoroutineScope by lazy { CoroutineScope(SupervisorJob() + defaultDispatcher) }

    override val clock: Clock = Clock.systemUTC()

    // ------------------------------------------------------------- storage on this computer

    override val settingsStore: SettingsStore by lazy { SettingsStore(preferencesDataStore(SETTINGS_FILE)) }
    override val connectionStore: ConnectionStore by lazy { ConnectionStore(preferencesDataStore(CONNECTION_FILE)) }

    override val sessionStore: SessionStore by lazy {
        val key = DpapiKeyFile(File(dir, SESSION_KEY_FILE), Dpapi(SESSION_KEY_PURPOSE))
        SessionStore(FileSecureStorageFactory(File(dir, SESSION_FILE), key), ioDispatcher)
    }

    private val databaseLazy =
        lazy {
            Room
                .databaseBuilder<AppDatabase>(name = File(dir, AppDatabase.FILE_NAME).absolutePath)
                .setDriver(BundledSQLiteDriver())
                .addMigrations(*AppDatabase.MIGRATIONS)
                .setQueryCoroutineContext(ioDispatcher)
                .build()
        }
    private val database: AppDatabase by databaseLazy

    override val assets: AssetReader by lazy { ResourceAssetReader(ioDispatcher) }
    override val documents: DocumentOpener by lazy { FileDocuments(ioDispatcher) }
    override val crashReportStore: CrashReportStore by lazy { CrashReportStore(File(dir, CrashReportStore.FILE_NAME)) }

    // ------------------------------------------------------------- network

    private val json: Json = apiJson

    private val plainClient: OkHttpClient by lazy { HttpClients.plain() }

    private val authedClient: OkHttpClient by lazy {
        HttpClients.authed(plainClient, TokenAuthenticator(connectionStore, sessionStore, plainClient, json))
    }

    /** Whether the computer has a network: looked at every few seconds, as Java is told of no changes. */
    private val networkMonitor: NetworkMonitor by lazy { PollingNetworkMonitor(dispatcher = ioDispatcher) }

    override val serverProbe: ServerProbe by lazy { HttpServerProbe(plainClient, ioDispatcher) }

    /** The desktop app has no built-in server; the user enters their own. */
    override val setupDefaults: SetupDefaults = SetupDefaults(url = "", key = "")
    override val versionName: String = BuildInfo.VERSION_NAME

    /** "Start with Windows", for the installed app. */
    override val startAtLogin: StartAtLogin by lazy { WindowsStartAtLogin() }

    // ------------------------------------------------------------- notes

    private val clientIds = UuidClientIdGenerator()

    private val cacheOwnerSource: CacheOwnerSource by lazy { SessionCacheOwnerSource(connectionStore, sessionStore) }

    private val noteCache: NoteCache by lazy {
        val key = DpapiKeyFile(File(dir, CACHE_KEY_FILE), Dpapi(CACHE_KEY_PURPOSE))
        NoteCache(
            dao = database.noteDao(),
            transactions = DriverTransactionRunner(database),
            codec = NoteCodec(KeyFileNoteCrypto(key), json),
            ownerSource = cacheOwnerSource,
            clock = clock,
            clientIds = clientIds,
            defaultDispatcher = defaultDispatcher,
        )
    }

    private val remote: NoteRemoteDataSource by lazy {
        NoteRemoteDataSource(connectionStore, sessionStore, authedClient, json, ioDispatcher)
    }

    private val notebookCache: NotebookCache by lazy {
        val key = DpapiKeyFile(File(dir, CACHE_KEY_FILE), Dpapi(CACHE_KEY_PURPOSE))
        NotebookCache(
            notebooks = database.notebookDao(),
            tags = database.tagDao(),
            meta = database.noteDao(),
            transactions = DriverTransactionRunner(database),
            codec = NotebookCodec(KeyFileNoteCrypto(key), json),
            ownerSource = cacheOwnerSource,
            clock = clock,
        )
    }

    private val recordSync: RecordSync by lazy {
        RecordSync(
            notebookCache,
            NotebookRemoteDataSource(connectionStore, sessionStore, authedClient, json, ioDispatcher),
        )
    }

    private val syncEngine: SyncEngine by lazy {
        SyncEngine(noteCache, remote, DatedConflictTitle(), clientIds, applicationScope, recordSync)
    }

    override val noteRepository: NoteRepository by lazy {
        NoteRepository(noteCache, remote, syncEngine, clock, cacheOwnerSource, recordSync, notebookCache)
    }

    override val notebookRepository: NotebookRepository by lazy {
        NotebookRepository(notebookCache, noteRepository, syncEngine)
    }

    /** Fetches and uploads when the window comes to the front, and every few minutes (the phone's pull-to-refresh). */
    val desktopSync: DesktopSync by lazy { DesktopSync(noteRepository::refresh, applicationScope) }

    /** Uploads what is waiting whenever the computer comes online (and once at the start, if it is). */
    val reconnectSync: ReconnectSync by lazy { ReconnectSync(networkMonitor, syncEngine, applicationScope) }

    // ------------------------------------------------------------- account and backups

    override val authRepository: AuthRepository by lazy {
        AuthRepository(connectionStore, sessionStore, plainClient, json, ioDispatcher, applicationScope)
    }

    override val markdownImportService: MarkdownImportService by lazy {
        MarkdownImportService(
            noteRepository,
            documents,
            ZoneId.systemDefault(),
            ioDispatcher,
            defaultDispatcher,
            notebookRepository,
        )
    }

    override val backupService: BackupService by lazy {
        BackupService(noteRepository, BackupFormat(), clock, ioDispatcher, notebookRepository)
    }

    /** Stops background work, the settings files and the database, when the app exits. */
    fun close() {
        // Waits (briefly) for the app's work to stop, so nothing queries the database after it closes.
        runBlocking {
            withTimeoutOrNull(CLOSE_WAIT_MS) { applicationScope.coroutineContext.job.cancelAndJoin() }
            applicationScope.cancel()
            storageJob.cancelAndJoin()
        }
        if (databaseLazy.isInitialized()) database.close()
    }

    /** The settings files' work; [close] waits for it, so a file is never open twice. */
    private val storageJob = SupervisorJob()

    private fun preferencesDataStore(name: String): DataStore<Preferences> =
        PreferencesDataStores.create(
            scope = CoroutineScope(storageJob + ioDispatcher),
            produceFile = { File(dir, "$name.preferences_pb") },
        )

    private companion object {
        // The file names and key purposes hold the user's data: never rename them.
        const val CLOSE_WAIT_MS = 2_000L
        const val SETTINGS_FILE = "settings"
        const val CONNECTION_FILE = "connection"
        const val SESSION_FILE = "session.properties"
        const val SESSION_KEY_FILE = "session.key"
        const val SESSION_KEY_PURPOSE = "writa_session_key"
        const val CACHE_KEY_FILE = "cache.key"
        const val CACHE_KEY_PURPOSE = "writa_cache_key"
    }
}

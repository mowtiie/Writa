package com.mowtiie.writa.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.mowtiie.writa.BuildConfig
import com.mowtiie.writa.core.assets.AndroidAssetReader
import com.mowtiie.writa.core.assets.AssetReader
import com.mowtiie.writa.core.database.AppDatabase
import com.mowtiie.writa.core.database.RoomTransactionRunner
import com.mowtiie.writa.core.datastore.ConnectionStore
import com.mowtiie.writa.core.datastore.PreferencesDataStores
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.core.network.ConnectivityNetworkMonitor
import com.mowtiie.writa.core.network.HttpClients
import com.mowtiie.writa.core.network.NetworkMonitor
import com.mowtiie.writa.core.network.TokenAuthenticator
import com.mowtiie.writa.core.network.apiJson
import com.mowtiie.writa.core.security.KeystoreNoteCrypto
import com.mowtiie.writa.core.security.KeystoreSecureStorageFactory
import com.mowtiie.writa.core.security.SessionStore
import com.mowtiie.writa.feature.auth.AuthRepository
import com.mowtiie.writa.feature.crash.CrashReportStore
import com.mowtiie.writa.feature.crash.forApp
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
import com.mowtiie.writa.feature.settings.backup.BackupFormat
import com.mowtiie.writa.feature.settings.backup.BackupService
import com.mowtiie.writa.feature.settings.backup.ContentResolverDocuments
import com.mowtiie.writa.feature.settings.backup.DocumentOpener
import com.mowtiie.writa.feature.settings.importer.MarkdownImportService
import com.mowtiie.writa.feature.setup.HttpServerProbe
import com.mowtiie.writa.feature.setup.ServerProbe
import com.mowtiie.writa.feature.setup.SetupDefaults
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.time.Clock
import java.time.ZoneId

/**
 * Every object the app shares, built on first use and kept for the life of the process. It is the whole dependency
 * graph in one place: each property calls a constructor, so a missing dependency fails the build. ViewModels are
 * not kept here; screens create them with [appViewModel], which keeps them as long as their screen.
 */
class AppContainer(
    private val context: Context,
) : AppDependencies {
    // ------------------------------------------------------------- threads and time

    override val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    override val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default

    /** Work that must finish even when the screen that started it closes, such as an upload after a save. */
    override val applicationScope: CoroutineScope by lazy { CoroutineScope(SupervisorJob() + defaultDispatcher) }

    override val clock: Clock = Clock.systemUTC()

    // ------------------------------------------------------------- storage on this device

    override val settingsStore: SettingsStore by lazy { SettingsStore(preferencesDataStore(SETTINGS_FILE)) }
    override val connectionStore: ConnectionStore by lazy { ConnectionStore(preferencesDataStore(CONNECTION_FILE)) }

    override val sessionStore: SessionStore by lazy {
        SessionStore(KeystoreSecureStorageFactory(context, SESSION_PREFS, SESSION_KEY_ALIAS), ioDispatcher)
    }

    private val database: AppDatabase by lazy {
        Room
            .databaseBuilder(context, AppDatabase::class.java, AppDatabase.FILE_NAME)
            .addMigrations(*AppDatabase.MIGRATIONS)
            .build()
    }

    override val assets: AssetReader by lazy { AndroidAssetReader(context, ioDispatcher) }
    override val documents: DocumentOpener by lazy { ContentResolverDocuments(context, ioDispatcher) }
    override val crashReportStore: CrashReportStore by lazy { CrashReportStore.forApp(context) }

    // ------------------------------------------------------------- network

    val json: Json = apiJson

    /** For calls that need no account: setup checks, sign-in and token refresh. */
    val plainClient: OkHttpClient by lazy { HttpClients.plain() }

    /** Sends the session's token, and refreshes it once when the server turns it down. */
    private val authedClient: OkHttpClient by lazy {
        HttpClients.authed(plainClient, TokenAuthenticator(connectionStore, sessionStore, plainClient, json))
    }

    val networkMonitor: NetworkMonitor by lazy { ConnectivityNetworkMonitor(context) }
    override val serverProbe: ServerProbe by lazy { HttpServerProbe(plainClient, ioDispatcher) }
    override val setupDefaults: SetupDefaults = SetupDefaults(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_KEY)
    override val versionName: String = BuildConfig.VERSION_NAME

    // ------------------------------------------------------------- notes

    private val clientIds = UuidClientIdGenerator()

    private val cacheOwnerSource: CacheOwnerSource by lazy { SessionCacheOwnerSource(connectionStore, sessionStore) }

    private val noteCache: NoteCache by lazy {
        NoteCache(
            dao = database.noteDao(),
            transactions = RoomTransactionRunner(database),
            codec = NoteCodec(KeystoreNoteCrypto(CACHE_KEY_ALIAS), json),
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
        NotebookCache(
            notebooks = database.notebookDao(),
            tags = database.tagDao(),
            meta = database.noteDao(),
            transactions = RoomTransactionRunner(database),
            codec = NotebookCodec(KeystoreNoteCrypto(CACHE_KEY_ALIAS), json),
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
        BackupService(
            noteRepository,
            BackupFormat(),
            clock,
            ioDispatcher,
            notebookRepository,
        )
    }

    private fun preferencesDataStore(name: String): DataStore<Preferences> =
        PreferencesDataStores.create(
            scope = CoroutineScope(SupervisorJob() + ioDispatcher),
            produceFile = { context.preferencesDataStoreFile(name) },
        )

    private companion object {
        // The file names and key aliases hold existing users' data: never rename them.
        const val SETTINGS_FILE = "settings"
        const val CONNECTION_FILE = "connection"
        const val SESSION_PREFS = "writa_session"
        const val SESSION_KEY_ALIAS = "writa_session_key"
        const val CACHE_KEY_ALIAS = "writa_cache_key"
    }
}

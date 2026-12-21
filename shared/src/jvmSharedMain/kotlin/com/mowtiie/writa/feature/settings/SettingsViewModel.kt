package com.mowtiie.writa.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mowtiie.writa.core.datastore.AppSettings
import com.mowtiie.writa.core.datastore.ConnectionStore
import com.mowtiie.writa.core.datastore.SettingsStore
import com.mowtiie.writa.core.datastore.Theme
import com.mowtiie.writa.core.security.SessionStore
import com.mowtiie.writa.core.ui.DisplayPrefs
import com.mowtiie.writa.core.ui.theme.Contrast
import com.mowtiie.writa.feature.auth.AuthRepository
import com.mowtiie.writa.feature.notebooks.Notebook
import com.mowtiie.writa.feature.notebooks.NotebookRepository
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.RefreshFailure
import com.mowtiie.writa.feature.notes.RefreshState
import com.mowtiie.writa.feature.notes.attempt
import com.mowtiie.writa.feature.notes.cache.NewNote
import com.mowtiie.writa.feature.settings.backup.BackupNote
import com.mowtiie.writa.feature.settings.backup.BackupService
import com.mowtiie.writa.feature.settings.backup.DocumentOpener
import com.mowtiie.writa.feature.settings.backup.InvalidBackupException
import com.mowtiie.writa.feature.settings.backup.UnsupportedBackupVersionException
import com.mowtiie.writa.feature.settings.importer.ImportTooLargeException
import com.mowtiie.writa.feature.settings.importer.LoadedFiles
import com.mowtiie.writa.feature.settings.importer.MarkdownImportOptions
import com.mowtiie.writa.feature.settings.importer.MarkdownImportService
import com.mowtiie.writa.feature.settings.importer.MarkdownPreview
import com.mowtiie.writa.navigation.AuthState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.net.URI

enum class Busy { Exporting, Reading, Importing }

/** A Markdown import waiting for the user's yes. */
data class MarkdownImportState(
    val preview: MarkdownPreview,
    val options: MarkdownImportOptions = MarkdownImportOptions(),
    /** Whether the notes already here are added again too. */
    val addDuplicates: Boolean = false,
    /** Whether any file was in a folder, so there is a folder tag to choose. */
    val hasFolders: Boolean = false,
    val tooLarge: List<String> = emptyList(),
) {
    /** What confirming adds. */
    val chosen: List<NewNote> get() = if (addDuplicates) preview.result.notes else preview.fresh
}

sealed interface SettingsMessage {
    data object ExportDone : SettingsMessage

    data object ExportFailed : SettingsMessage

    data object NothingToExport : SettingsMessage

    data object ImportInvalid : SettingsMessage

    data object ImportUnsupportedVersion : SettingsMessage

    data object ImportFailed : SettingsMessage

    data object NoMarkdownFound : SettingsMessage

    data object ImportTooLarge : SettingsMessage

    data object MarkdownReadFailed : SettingsMessage

    data class ImportDone(
        val count: Int,
    ) : SettingsMessage

    /** The system did not take "Start with Windows". */
    data object StartAtLoginFailed : SettingsMessage
}

sealed interface SettingsEvent {
    data class ChooseExportFile(
        val fileName: String,
    ) : SettingsEvent

    data class ChooseMarkdownExportFile(
        val fileName: String,
    ) : SettingsEvent
}

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val notebooks: List<Notebook> = emptyList(),
    /** Notes with changes the server does not have yet. */
    val pendingChanges: Int = 0,
    val busy: Busy? = null,
    /** How many notes the chosen backup holds, while the user is asked whether to import them. */
    val importCount: Int? = null,
    val markdownImport: MarkdownImportState? = null,
    val message: SettingsMessage? = null,
    /** How far the user is with syncing: no server, a server but signed out, or signed in. */
    val account: AuthState = AuthState.NotConfigured,
    /** The signed-in account's email, when the server gave one. */
    val email: String? = null,
    /** The connected server's host name, such as `yourproject.supabase.co`. */
    val server: String? = null,
    /** A sync is running. */
    val syncing: Boolean = false,
    /** Why the last sync failed, until the next one starts. */
    val syncFailure: RefreshFailure? = null,
    /** Whether "Start with Windows" can be set here (the installed desktop app), and whether it is on. */
    val startAtLoginAvailable: Boolean = false,
    val startAtLogin: Boolean = false,
)

/** Who is signed in where. */
private data class Account(
    val state: AuthState,
    val email: String?,
    val server: String?,
)

/**
 * The settings, and the backup and server actions that live with them. Appearance and privacy are written to the
 * settings store and the rest of the app follows. Import and export work on file locations the screen got from the
 * system file picker. Change server runs in the application scope: it ends with the app leaving this screen, which
 * must not cancel it half way.
 */
class SettingsViewModel(
    private val settingsStore: SettingsStore,
    private val repository: NoteRepository,
    private val backup: BackupService,
    private val markdown: MarkdownImportService,
    private val documents: DocumentOpener,
    private val auth: AuthRepository,
    private val connectionStore: ConnectionStore,
    sessionStore: SessionStore,
    private val applicationScope: CoroutineScope,
    private val startAtLogin: StartAtLogin? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    /** For the notebooks a new note can be set to go in. */
    notebookRepository: NotebookRepository? = null,
) : ViewModel() {
    private val local = MutableStateFlow(Local())
    private var chosenBackup: List<BackupNote> = emptyList()
    private var loadedMarkdown: LoadedFiles? = null
    private var previewing: Job? = null

    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events: Flow<SettingsEvent> = _events.receiveAsFlow()

    private val account: Flow<Account> =
        combine(connectionStore.connection, sessionStore.session) { connection, session ->
            Account(AuthState.of(connection, session), session?.email, connection?.baseUrl?.let(::hostOf))
        }.distinctUntilChanged()

    val state: StateFlow<SettingsUiState> =
        combine(
            settingsStore.settings,
            repository.observePendingCount(),
            local,
            account,
            repository.refreshState,
        ) { settings, pending, local, account, refresh ->
            SettingsUiState(
                settings = settings,
                pendingChanges = pending,
                busy = local.busy,
                importCount = local.importCount,
                markdownImport = local.markdownImport,
                message = local.message,
                account = account.state,
                email = account.email,
                server = account.server,
                syncing = refresh is RefreshState.Loading,
                syncFailure = (refresh as? RefreshState.Failed)?.reason,
                startAtLoginAvailable = startAtLogin?.available == true,
                startAtLogin = local.startAtLogin,
            )
        }.combine(notebookRepository?.observeNotebooks() ?: flowOf(emptyList())) { state, notebooks ->
            state.copy(notebooks = notebooks.filter { it.deletedAt == null })
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SettingsUiState())

    fun onThemeChange(theme: Theme) = write { settingsStore.setTheme(theme) }

    fun onContrastChange(contrast: Contrast) = write { settingsStore.setContrast(contrast) }

    fun onDynamicColorChange(enabled: Boolean) = write { settingsStore.setDynamicColor(enabled) }

    fun onScreenPrivacyChange(enabled: Boolean) = write { settingsStore.setScreenPrivacy(enabled) }

    fun onKeepInTrayChange(enabled: Boolean) = write { settingsStore.setKeepInTray(enabled) }

    fun onRenderMarkdownChange(enabled: Boolean) = write { settingsStore.setRenderMarkdown(enabled) }

    fun onDisplayChange(display: DisplayPrefs) = write { settingsStore.setDisplay(display) }

    // What the system says, read once the settings open: it can change outside Writa.
    init {
        startAtLogin?.takeIf { it.available }?.let { startup ->
            viewModelScope.launch {
                val enabled = withContext(ioDispatcher) { startup.isEnabled() }
                local.update { it.copy(startAtLogin = enabled) }
            }
        }
    }

    fun onStartAtLoginChange(enabled: Boolean) {
        val startup = startAtLogin?.takeIf { it.available } ?: return
        viewModelScope.launch {
            val done = withContext(ioDispatcher) { startup.setEnabled(enabled) }
            val now = withContext(ioDispatcher) { startup.isEnabled() }
            local.update { it.copy(startAtLogin = now) }
            if (!done) show(SettingsMessage.StartAtLoginFailed)
        }
    }

    fun onExport() = askWhereToExport { SettingsEvent.ChooseExportFile(backup.suggestedFileName()) }

    fun onExportMarkdown() =
        askWhereToExport { SettingsEvent.ChooseMarkdownExportFile(backup.suggestedMarkdownFileName()) }

    fun onExportFileChosen(uri: String) = exportTo(uri, backup::export)

    fun onMarkdownExportFileChosen(uri: String) = exportTo(uri, backup::exportMarkdown)

    private fun askWhereToExport(event: () -> SettingsEvent) {
        viewModelScope.launch {
            if (backup.exportableCount() == 0) {
                show(SettingsMessage.NothingToExport)
            } else {
                _events.send(event())
            }
        }
    }

    private fun exportTo(
        uri: String,
        export: suspend (OutputStream) -> Unit,
    ) {
        viewModelScope.launch {
            local.update { it.copy(busy = Busy.Exporting) }
            val message =
                if (attempt {
                        documents.write(uri) { out -> export(out) }
                        true
                    }
                ) {
                    SettingsMessage.ExportDone
                } else {
                    SettingsMessage.ExportFailed
                }
            local.update { it.copy(busy = null, message = message) }
        }
    }

    fun onImportFileChosen(uri: String) {
        viewModelScope.launch {
            local.update { it.copy(busy = Busy.Importing) }
            val notes = readBackup(uri)
            chosenBackup = notes.orEmpty()
            local.update { it.copy(busy = null, importCount = notes?.size) }
        }
    }

    fun onImportConfirm() {
        val notes = chosenBackup
        onImportDismiss()
        viewModelScope.launch {
            local.update { it.copy(busy = Busy.Importing) }
            val message = importMessage(notes)
            local.update { it.copy(busy = null, message = message) }
        }
    }

    fun onImportDismiss() {
        chosenBackup = emptyList()
        local.update { it.copy(importCount = null) }
    }

    fun onMarkdownChosen(uris: List<String>) {
        viewModelScope.launch {
            local.update { it.copy(busy = Busy.Reading) }
            try {
                offer(markdown.load(uris))
            } catch (e: CancellationException) {
                throw e
            } catch (_: ImportTooLargeException) {
                show(SettingsMessage.ImportTooLarge)
            } catch (_: Exception) {
                show(SettingsMessage.MarkdownReadFailed)
            }
            local.update { it.copy(busy = null) }
        }
    }

    /** Asks the user about importing [loaded], or says that there is nothing in it. */
    private suspend fun offer(loaded: LoadedFiles) {
        val preview = markdown.preview(loaded, MarkdownImportOptions())
        if (preview.result.notes.isEmpty()) {
            show(SettingsMessage.NoMarkdownFound)
            return
        }
        loadedMarkdown = loaded
        val state =
            MarkdownImportState(
                preview,
                hasFolders = loaded.files.any { '/' in it.path },
                tooLarge = loaded.tooLarge,
            )
        local.update { it.copy(markdownImport = state) }
    }

    fun onMarkdownOptionsChange(options: MarkdownImportOptions) {
        val loaded = loadedMarkdown ?: return
        // The choice shows at once; what it would import follows.
        local.update { it.copy(markdownImport = it.markdownImport?.copy(options = options)) }
        previewing?.cancel()
        previewing =
            viewModelScope.launch {
                val preview = markdown.preview(loaded, options)
                local.update { it.copy(markdownImport = it.markdownImport?.copy(preview = preview)) }
            }
    }

    fun onAddDuplicatesChange(add: Boolean) =
        local.update { it.copy(markdownImport = it.markdownImport?.copy(addDuplicates = add)) }

    fun onMarkdownConfirm() {
        val loaded = loadedMarkdown ?: return
        val state = local.value.markdownImport ?: return
        onMarkdownDismiss()
        viewModelScope.launch {
            local.update { it.copy(busy = Busy.Importing) }
            val message =
                try {
                    // Read again: a change of options may still have been in the making.
                    val latest = state.copy(preview = markdown.preview(loaded, state.options))
                    SettingsMessage.ImportDone(markdown.import(latest.chosen))
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    SettingsMessage.ImportFailed
                }
            local.update { it.copy(busy = null, message = message) }
        }
    }

    fun onMarkdownDismiss() {
        previewing?.cancel()
        loadedMarkdown = null
        local.update { it.copy(markdownImport = null) }
    }

    /** Uploads the changes made on this device and fetches the account's notes. */
    fun onSyncNow() {
        viewModelScope.launch { repository.refresh() }
    }

    /** Ends the session. The notes stay on this device; see NoteCache.verify. */
    fun onSignOut() {
        applicationScope.launch { auth.signOut() }
    }

    /** Signs out and forgets the server. The notes stay on this device. */
    fun onChangeServer() {
        applicationScope.launch {
            auth.signOut()
            connectionStore.clear()
        }
    }

    fun onMessageShown() = local.update { it.copy(message = null) }

    private fun write(change: suspend () -> Unit) {
        viewModelScope.launch { change() }
    }

    private fun show(message: SettingsMessage) = local.update { it.copy(message = message) }

    /** The notes of the chosen file, or null after telling the user why it cannot be used. */
    private suspend fun readBackup(uri: String): List<BackupNote>? {
        val notes =
            try {
                documents.read(uri) { backup.read(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: InvalidBackupException) {
                return failedToRead(SettingsMessage.ImportInvalid)
            } catch (_: UnsupportedBackupVersionException) {
                return failedToRead(SettingsMessage.ImportUnsupportedVersion)
            } catch (_: Exception) {
                return failedToRead(SettingsMessage.ImportFailed)
            }
        return notes.ifEmpty { failedToRead(SettingsMessage.ImportInvalid) }
    }

    private fun failedToRead(message: SettingsMessage): List<BackupNote>? {
        show(message)
        return null
    }

    private suspend fun importMessage(notes: List<BackupNote>): SettingsMessage =
        try {
            SettingsMessage.ImportDone(backup.import(notes))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            SettingsMessage.ImportFailed
        }

    private data class Local(
        val busy: Busy? = null,
        val importCount: Int? = null,
        val markdownImport: MarkdownImportState? = null,
        val message: SettingsMessage? = null,
        val startAtLogin: Boolean = false,
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L

        /** The host of a server address, or the address itself when it has none. */
        fun hostOf(url: String): String = runCatching { URI(url).host }.getOrNull() ?: url
    }
}

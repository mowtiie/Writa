package com.mowtiie.writa.feature.settings.importer

import com.mowtiie.writa.feature.notebooks.NotebookRepository
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.cache.NewNote
import com.mowtiie.writa.feature.settings.backup.DocumentOpener
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.ZoneId

/** What an import would do with the loaded files under one set of options. */
data class MarkdownPreview(
    val result: MarkdownImportResult,
    /** The notes not here yet. */
    val fresh: List<NewNote>,
    /** The notes already here, left out unless asked for. */
    val duplicates: List<NewNote>,
)

/** Import of Markdown files, folders and zips: load once, preview as often as the options change, then add. */
class MarkdownImportService(
    private val notes: NoteRepository,
    private val documents: DocumentOpener,
    zone: ZoneId,
    private val ioDispatcher: CoroutineDispatcher,
    private val defaultDispatcher: CoroutineDispatcher,
    private val notebooks: NotebookRepository? = null,
) {
    private val reader = MarkdownImport(zone)

    /** @throws ImportTooLargeException @throws java.io.IOException */
    suspend fun load(uris: List<String>): LoadedFiles =
        withContext(ioDispatcher) {
            val loader = ImportLoader()
            uris.forEach { uri -> documents.files(uri) { picked -> picked.forEach(loader::add) } }
            loader.result()
        }

    suspend fun preview(
        loaded: LoadedFiles,
        options: MarkdownImportOptions,
    ): MarkdownPreview {
        val existing = notes.observeActive().first() + notes.observeArchived().first()
        return withContext(defaultDispatcher) {
            val result = reader.read(loaded.files, options)
            val (fresh, duplicates) = reader.splitDuplicates(result.notes, existing)
            MarkdownPreview(result, fresh, duplicates)
        }
    }

    /** Adds [chosen] to this device, to be uploaded like any new note. Returns how many went in. */
    suspend fun import(chosen: List<NewNote>): Int = notes.createAll(notebooks?.fileInto(chosen) ?: chosen)
}

package com.mowtiie.writa.feature.settings.backup

import com.mowtiie.writa.core.database.CacheOwner
import com.mowtiie.writa.core.network.ApiException
import com.mowtiie.writa.feature.notebooks.NewNotebook
import com.mowtiie.writa.feature.notebooks.NotebookRepository
import com.mowtiie.writa.feature.notes.Note
import com.mowtiie.writa.feature.notes.NoteRepository
import com.mowtiie.writa.feature.notes.NotesFixture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.io.Sink
import kotlinx.io.Source
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.QueueDispatcher
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit
import kotlin.time.toKotlinInstant
import kotlin.time.Instant as KotlinInstant

private class FakeBackupCodec : BackupCodec {
    var written: List<BackupNote>? = null
    var exportedAt: KotlinInstant? = null
    var toRead: List<BackupNote> = emptyList()
    var readError: IOException? = null
    var readText: String? = null

    override fun write(
        sink: Sink,
        notes: List<BackupNote>,
        exportedAt: KotlinInstant,
    ) {
        written = notes
        this.exportedAt = exportedAt
        sink.writeString(WRITTEN)
        sink.flush()
    }

    override fun read(source: Source): List<BackupNote> {
        readText = source.readString()
        readError?.let { throw it }
        return toRead
    }

    companion object {
        const val WRITTEN = "the backup"
    }
}

class BackupServiceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val clock = Clock.fixed(Instant.parse("2026-11-05T12:30:09Z"), ZoneOffset.UTC)
    private val codec = FakeBackupCodec()
    private lateinit var fixture: NotesFixture
    private lateinit var notes: NoteRepository
    private lateinit var service: BackupService

    private val server get() = fixture.server

    @Before
    fun setUp() {
        fixture = NotesFixture(folder.root, clock).also { it.start() }
        (server.dispatcher as QueueDispatcher).setFailFast(MockResponse().setResponseCode(503))
        notes = NoteRepository(fixture.cache, fixture.backend.remote, fixture.engine, clock, fixture.ownerSource)
        service = BackupService(notes, codec, clock, Dispatchers.IO)
    }

    @After
    fun tearDown() = fixture.close()

    private fun row(id: Long) =
        """{"id":$id,"title":"imported $id","content":"c","tags":[],"pinned":false,"archived":false,""" +
            """"created_at":"2026-11-01T10:00:00+00:00","updated_at":"2026-11-01T10:00:00+00:00",""" +
            """"deleted_at":null,"client_id":null,"notebook_id":null}"""

    private fun seed(
        id: Long,
        title: String = "t$id",
        archived: Boolean = false,
        deletedAt: String? = null,
    ) = runBlocking {
        val note = Note(id, title, "c$id", listOf("x"), false, archived, "2026-01-01T00:00:00Z", null, deletedAt)
        fixture.dao.insert(fixture.codec.encode(note, id))
    }

    private fun backupNote(
        title: String,
        pinned: Boolean = false,
    ) = BackupNote(title, "body", "2020-01-01T00:00:00Z", listOf("a"), pinned, archived = false)

    private fun import(list: List<BackupNote>) = runBlocking { service.import(list) }

    private fun methods(): List<String> =
        generateSequence {
            server.takeRequest(
                SHORT_WAIT_MS,
                TimeUnit.MILLISECONDS,
            )
        }.map { it.method.orEmpty() }.toList()

    private fun body(request: RecordedRequest) = Json.parseToJsonElement(request.body.readUtf8())

    // ---------------------------- notebooks ----------------------------

    private fun withNotebooks(): Pair<BackupService, NotebookRepository> {
        val notebooks = NotebookRepository(fixture.notebookCache, notes, fixture.engine)
        return BackupService(notes, codec, clock, Dispatchers.IO, notebooks) to notebooks
    }

    @Test
    fun importingANoteWithNotebooksMakesThemAndFilesTheNoteInTheInnermost() {
        val (service, notebooks) = withNotebooks()

        runBlocking {
            service.import(
                listOf(
                    backupNote("a").copy(notebook = listOf("Work", "Projects")),
                    backupNote("b").copy(notebook = listOf("work")),
                    backupNote("c"),
                ),
            )
        }

        val all = runBlocking { notebooks.observeNotebooks().first() }
        // "work" is the Work that exists by then, whatever its case.
        assertEquals(listOf("Projects", "Work"), all.map { it.name }.sorted())
        val projects = all.first { it.name == "Projects" }
        val work = all.first { it.name == "Work" }
        assertEquals(work.id, projects.parentId)
        val filed = runBlocking { notes.observeActive().first() }.associate { it.title to it.notebookId }
        assertEquals(mapOf("a" to projects.id, "b" to work.id, "c" to null), filed)
    }

    @Test
    fun exportingCarriesEachNotesNotebookPath() {
        val (service, notebooks) = withNotebooks()
        val work = (runBlocking { notebooks.create("Work", null) } as NewNotebook.Created).id
        val inner = (runBlocking { notebooks.create("Inner", work) } as NewNotebook.Created).id
        seed(1)
        seed(2)
        runBlocking { notes.moveToNotebook(listOf(1L), inner) }

        runBlocking { service.export(ByteArrayOutputStream()) }

        val written = codec.written.orEmpty().associate { it.title to it.notebook }
        assertEquals(mapOf("t1" to listOf("Work", "Inner"), "t2" to emptyList()), written)
    }

    // ---------------------------- export ----------------------------

    @Test
    fun exportWritesTheNotesOnThisDeviceExceptTrashedOnes() {
        seed(1)
        seed(2, archived = true)
        seed(3, deletedAt = "2026-02-01T00:00:00Z")
        runBlocking { notes.setPinned(1, true) } // an unsent change is exported too
        val out = ByteArrayOutputStream()

        runBlocking { service.export(out) }

        val written = codec.written.orEmpty()
        assertEquals(setOf("t1", "t2"), written.map { it.title }.toSet())
        assertTrue(written.single { it.title == "t1" }.pinned)
        assertTrue(written.single { it.title == "t2" }.archived)
        assertEquals(FakeBackupCodec.WRITTEN, out.toString(Charsets.UTF_8))
        assertEquals(Instant.parse("2026-11-05T12:30:09Z").toKotlinInstant(), codec.exportedAt)
    }

    @Test
    fun aRealExportReadsBackThroughTheCallersStreamsAndLeavesThemOpen() {
        seed(1)
        seed(2, archived = true)
        val real = BackupService(notes, BackupFormat(), clock, Dispatchers.IO)
        var outClosed = false
        val out =
            object : ByteArrayOutputStream() {
                override fun close() {
                    outClosed = true
                }
            }

        runBlocking { real.export(out) }
        val back = runBlocking { real.read(ByteArrayInputStream(out.toByteArray())) }

        assertFalse(outClosed)
        assertEquals(listOf("t1", "t2"), back.map { it.title }.sorted())
        assertTrue(back.single { it.title == "t2" }.archived)
        assertEquals(listOf("x"), back.first().tags)
    }

    @Test
    fun exportingNothingWritesAnEmptyBackup() {
        runBlocking { service.export(ByteArrayOutputStream()) }

        assertEquals(emptyList<BackupNote>(), codec.written)
    }

    @Test
    fun exportDoesNotNeedTheNetwork() {
        seed(1)
        server.shutdown()

        runBlocking { service.export(ByteArrayOutputStream()) }

        assertEquals(1, codec.written?.size)
    }

    // ---------------------------- reading ----------------------------

    @Test
    fun readGivesTheNotesOfTheFile() {
        codec.toRead = listOf(backupNote("one"), backupNote("two"))
        val input = ByteArrayInputStream("the file".toByteArray())

        val read = runBlocking { service.read(input) }

        assertEquals(listOf("one", "two"), read.map { it.title })
        assertEquals("the file", codec.readText)
    }

    @Test
    fun anInvalidFileIsReportedNotSwallowed() {
        codec.readError = InvalidBackupException("not a backup")

        assertThrows(
            InvalidBackupException::class.java,
        ) { runBlocking { service.read(ByteArrayInputStream(ByteArray(0))) } }
    }

    @Test
    fun aNewerFileIsReportedWithItsVersion() {
        codec.readError = UnsupportedBackupVersionException(3)

        val error =
            assertThrows(UnsupportedBackupVersionException::class.java) {
                runBlocking { service.read(ByteArrayInputStream(ByteArray(0))) }
            }

        assertEquals(3, error.version)
    }

    // ---------------------------- import ----------------------------

    @Test
    fun importAddsTheNotesToThisDeviceAndDatesAnUndatedOneNow() {
        val imported = import(listOf(backupNote("Imported", pinned = true).copy(createdAt = null)))

        assertEquals(1, imported)
        val note = runBlocking { notes.observeActive().first() }.single()
        assertEquals("Imported", note.title)
        assertTrue(note.pinned)
        assertTrue(note.isLocalOnly)
        assertEquals(clock.instant().toString(), note.createdAt)
    }

    @Test
    fun importKeepsTheDatesOfTheFile() {
        val note = backupNote("Old").copy(createdAt = "2020-03-04T05:06:07+00:00", updatedAt = "2021-01-01T00:00:00Z")

        import(listOf(note))

        val stored = runBlocking { notes.observeActive().first() }.single()
        assertEquals("2020-03-04T05:06:07Z", stored.createdAt)
        assertEquals("2021-01-01T00:00:00Z", stored.updatedAt)
    }

    @Test
    fun importingNothingDoesNothing() {
        assertEquals(0, import(emptyList()))

        assertEquals(0, server.requestCount)
        assertTrue(fixture.dao.rows.isEmpty())
    }

    @Test
    fun importedNotesKeepTheBackupsOrderAboveTheExistingOnes() {
        seed(1)

        import(listOf(backupNote("a"), backupNote("b")))

        assertEquals(listOf("a", "b", "t1"), runBlocking { notes.observeActive().first() }.map { it.title })
    }

    @Test
    fun anUnreachableServerDoesNotStopTheImport() {
        server.shutdown()

        assertEquals(1, import(listOf(backupNote("a"))))

        assertEquals(1, fixture.dao.rows.size)
    }

    @Test
    fun withoutAnAccountTheImportWorksOffline() {
        fixture.owner.value = CacheOwner.LOCAL
        runBlocking { fixture.backend.sessionStore.clear() }

        assertEquals(1, import(listOf(backupNote("a"))))

        assertEquals(0, server.requestCount)
    }

    // ---------------------------- file name ----------------------------

    @Test
    fun theSuggestedFileNameCarriesTheUtcTime() {
        assertEquals("writa_backup_20261105_123009.json", service.suggestedFileName())
    }

    private companion object {
        const val SHORT_WAIT_MS = 300L
    }
}

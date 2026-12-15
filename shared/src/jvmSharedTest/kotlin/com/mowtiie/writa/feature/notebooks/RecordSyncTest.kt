package com.mowtiie.writa.feature.notebooks

import com.mowtiie.writa.core.database.FakeNoteDao
import com.mowtiie.writa.core.database.FakeNotebookDao
import com.mowtiie.writa.core.database.FakeTagDao
import com.mowtiie.writa.core.database.PassThroughTransactionRunner
import com.mowtiie.writa.core.network.TestBackend
import com.mowtiie.writa.core.network.apiJson
import com.mowtiie.writa.core.security.FakeNoteCrypto
import com.mowtiie.writa.feature.notes.cache.CacheOwnerSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.mockwebserver.MockResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Clock
import java.util.concurrent.TimeUnit

class RecordSyncTest {
    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var backend: TestBackend
    private val notebookDao = FakeNotebookDao()
    private val tagDao = FakeTagDao()
    private val meta = FakeNoteDao()
    private val owner = MutableStateFlow("owner-a")
    private val codec = NotebookCodec(FakeNoteCrypto(), apiJson)
    private lateinit var cache: NotebookCache
    private lateinit var sync: RecordSync

    @Before
    fun setUp() {
        backend = TestBackend(folder.root).also { it.start() }
        cache =
            NotebookCache(
                notebooks = notebookDao,
                tags = tagDao,
                meta = meta,
                transactions = PassThroughTransactionRunner(),
                codec = codec,
                ownerSource =
                    object : CacheOwnerSource {
                        override val owner = this@RecordSyncTest.owner
                    },
                clock = Clock.systemUTC(),
            )
        sync =
            RecordSync(
                cache,
                NotebookRemoteDataSource(
                    backend.connectionStore,
                    backend.sessionStore,
                    backend.client,
                    apiJson,
                    kotlinx.coroutines.Dispatchers.IO,
                ),
            )
        runBlocking {
            meta.putMeta(
                com.mowtiie.writa.core.database
                    .CacheMeta("records_owner", "owner-a"),
            )
        }
    }

    @After
    fun tearDown() = backend.close()

    private val server get() = backend.server

    private fun notebookJson(
        id: String,
        name: String = id,
        parent: String? = null,
        deletedAt: String? = null,
    ) = """{"id":"$id","name":"$name","parent_id":${parent?.let {
        "\"$it\""
    }},"created_at":"$T0","updated_at":"$T1",""" +
        """"deleted_at":${deletedAt?.let { "\"$it\"" }}}"""

    private fun tagJson(
        id: String,
        name: String = id,
    ) = """{"id":"$id","name":"$name","created_at":"$T0","updated_at":"$T1","deleted_at":null}"""

    private fun ok(vararg rows: String) =
        MockResponse().setResponseCode(200).setBody(rows.joinToString(prefix = "[", postfix = "]"))

    private fun notebook(
        id: String,
        parent: String? = null,
    ) = Notebook(id, id, parent, T0, null)

    private fun push() = runBlocking { sync.push() }

    private fun notebooks() = runBlocking { cache.observeNotebooks().first() }

    private fun tags() = runBlocking { cache.observeTags().first() }

    private fun nextRequest() = server.takeRequest(5, TimeUnit.SECONDS) ?: error("no request")

    @Test
    fun anEmptyNotebookIsUploadedAfterItsParentAndIsThenInSync() {
        runBlocking {
            cache.saveNotebook(notebook("child", parent = "root"))
            cache.saveNotebook(notebook("root"))
        }
        server.enqueue(ok(notebookJson("root")))
        server.enqueue(ok(notebookJson("child", parent = "root")))

        assertTrue(push())

        val first = nextRequest()
        assertEquals("POST", first.method)
        assertTrue(first.path!!.contains("on_conflict=id"))
        assertTrue(first.getHeader("Prefer")!!.contains("merge-duplicates"))
        assertEquals(
            "root",
            Json
                .parseToJsonElement(first.body.readUtf8())
                .jsonObject
                .getValue("id")
                .jsonPrimitive.content,
        )
        assertEquals(
            "child",
            Json
                .parseToJsonElement(nextRequest().body.readUtf8())
                .jsonObject
                .getValue("id")
                .jsonPrimitive.content,
        )
        assertTrue(notebookDao.rows.none { it.dirty })
        assertEquals(2, notebooks().size)
    }

    @Test
    fun aServerProblemStopsTheUploadAndKeepsEverythingQueued() {
        runBlocking {
            cache.saveNotebook(notebook("a"))
            cache.saveTag(TagRecord("t", "ideas", T0, null))
        }
        server.enqueue(MockResponse().setResponseCode(503).setBody("{}"))

        assertFalse(push())

        assertEquals(1, server.requestCount)
        assertTrue(notebookDao.rows.single().dirty)
        assertTrue(tagDao.rows.single().dirty)
    }

    @Test
    fun aTagWhoseNameAnotherDeviceTookIsDroppedAndNotesKeepTheirTag() {
        runBlocking { cache.saveTag(TagRecord("mine", "ideas", T0, null)) }
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"code":"23505","message":"duplicate"}"""))

        assertTrue(push())

        assertTrue(tagDao.rows.isEmpty())
    }

    @Test
    fun aDeletedNotebookIsSentAsDeletedAndThenForgotten() {
        runBlocking {
            cache.saveNotebook(notebook("a"))
            cache.notebookSynced("a", 1, notebook("a"))
            cache.deleteNotebook("a")
        }
        assertTrue(notebooks().isEmpty())
        server.enqueue(ok(notebookJson("a", deletedAt = T1)))

        assertTrue(push())

        assertNotNull(
            Json
                .parseToJsonElement(nextRequest().body.readUtf8())
                .jsonObject["deleted_at"]
                ?.jsonPrimitive
                ?.content,
        )
        assertTrue(notebookDao.rows.isEmpty())
    }

    @Test
    fun aRefreshTakesTheServersRecordsButKeepsLocalChangesAndDropsGoneOnes() {
        runBlocking {
            cache.saveNotebook(notebook("local-only"))
            cache.saveNotebook(notebook("kept"))
            cache.notebookSynced("kept", 1, notebook("kept"))
            cache.saveNotebook(Notebook("kept", "renamed here", null, T0, null)) // dirty again
            cache.saveNotebook(notebook("gone"))
            cache.notebookSynced("gone", 1, notebook("gone"))
        }
        server.enqueue(ok(notebookJson("kept", name = "server name"), notebookJson("new", name = "from server")))
        server.enqueue(ok(tagJson("t1", "ideas")))

        runBlocking { sync.refresh() }

        val names = notebooks().associate { it.id to it.name }
        assertEquals("renamed here", names["kept"])
        assertEquals("from server", names["new"])
        assertEquals("local-only", names["local-only"])
        assertNull(names["gone"])
        assertEquals(listOf("ideas"), tags().map { it.name })
    }

    @Test
    fun aNotebookDeletedOnAnotherDeviceDisappearsHere() {
        runBlocking {
            cache.saveNotebook(notebook("a"))
            cache.notebookSynced("a", 1, notebook("a"))
        }
        server.enqueue(ok(notebookJson("a", deletedAt = T1)))
        server.enqueue(ok())

        runBlocking { sync.refresh() }

        assertTrue(notebooks().isEmpty())
        assertTrue(notebookDao.rows.isEmpty())
    }

    @Test
    fun signingInToAnotherAccountUploadsEveryRecordAgain() {
        runBlocking {
            cache.saveNotebook(notebook("a"))
            cache.notebookSynced("a", 1, notebook("a"))
        }
        assertTrue(notebookDao.rows.none { it.dirty })

        owner.value = "owner-b"
        server.enqueue(ok(notebookJson("a")))
        assertTrue(push())

        assertEquals(
            "a",
            Json
                .parseToJsonElement(nextRequest().body.readUtf8())
                .jsonObject
                .getValue("id")
                .jsonPrimitive.content,
        )
    }

    @Test
    fun withoutAnAccountNothingIsUploadedAndNothingIsLost() {
        runBlocking { cache.saveNotebook(notebook("a")) }
        owner.value = com.mowtiie.writa.core.database.CacheOwner.LOCAL

        assertTrue(push())

        assertEquals(0, server.requestCount)
        assertEquals(1, notebooks().size)
    }

    private companion object {
        const val T0 = "2026-12-01T10:00:00+00:00"
        const val T1 = "2026-12-02T10:00:00+00:00"
    }
}

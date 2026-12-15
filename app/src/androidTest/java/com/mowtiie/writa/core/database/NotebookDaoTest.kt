package com.mowtiie.writa.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class NotebookDaoTest {
    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun tearDown() = database.close()

    private fun notebook(
        id: String,
        parentId: String? = null,
        deletedAt: String? = null,
        dirty: Boolean = false,
    ) = NotebookEntity(id, parentId, "2026-12-01T10:00:00Z", null, deletedAt, "payload-$id", dirty)

    @Test
    fun anEmptyNotebookIsKeptAndADeletedOneIsHidden() =
        runTest {
            val dao = database.notebookDao()
            dao.insertAll(listOf(notebook("a"), notebook("b", parentId = "a"), notebook("c", deletedAt = "x")))
            assertEquals(
                setOf("a", "b"),
                dao
                    .observeAll()
                    .first()
                    .map { it.id }
                    .toSet(),
            )
            assertEquals(3, dao.everything().size)
            assertEquals("a", dao.get("b")?.parentId)
        }

    @Test
    fun onlyChangedNotebooksAndTagsWaitForUpload() =
        runTest {
            database.notebookDao().insertAll(listOf(notebook("a"), notebook("b", dirty = true)))
            database.tagDao().insert(TagEntity("t", "2026-12-01T10:00:00Z", null, null, "p", dirty = true))
            assertEquals(listOf("b"), database.notebookDao().pending().map { it.id })
            assertEquals(listOf("t"), database.tagDao().pending().map { it.id })
            database.tagDao().delete("t")
            assertNull(database.tagDao().get("t"))
        }
}

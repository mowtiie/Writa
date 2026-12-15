package com.mowtiie.writa.core.database

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** An in-memory [NotebookDao]. [NotebookDaoTest] (instrumented) checks the real one. */
class FakeNotebookDao : NotebookDao {
    private val table = MutableStateFlow<Map<String, NotebookEntity>>(emptyMap())
    val rows: List<NotebookEntity> get() = table.value.values.toList()

    override fun observeAll(): Flow<List<NotebookEntity>> =
        table.map { map -> map.values.filter { it.deletedAt == null } }

    override suspend fun everything() = rows

    override suspend fun get(id: String) = table.value[id]

    override suspend fun pending() = rows.filter { it.dirty }

    override suspend fun insert(notebook: NotebookEntity) {
        table.value = table.value + (notebook.id to notebook)
    }

    override suspend fun insertAll(notebooks: List<NotebookEntity>) = notebooks.forEach { insert(it) }

    override suspend fun delete(id: String) {
        table.value = table.value - id
    }

    override suspend fun deleteAll() {
        table.value = emptyMap()
    }
}

class FakeTagDao : TagDao {
    private val table = MutableStateFlow<Map<String, TagEntity>>(emptyMap())
    val rows: List<TagEntity> get() = table.value.values.toList()

    override fun observeAll(): Flow<List<TagEntity>> = table.map { map -> map.values.filter { it.deletedAt == null } }

    override suspend fun everything() = rows

    override suspend fun get(id: String) = table.value[id]

    override suspend fun pending() = rows.filter { it.dirty }

    override suspend fun insert(tag: TagEntity) {
        table.value = table.value + (tag.id to tag)
    }

    override suspend fun insertAll(tags: List<TagEntity>) = tags.forEach { insert(it) }

    override suspend fun delete(id: String) {
        table.value = table.value - id
    }

    override suspend fun deleteAll() {
        table.value = emptyMap()
    }
}

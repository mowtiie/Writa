package com.mowtiie.writa.feature.notebooks

import com.mowtiie.writa.core.datastore.ConnectionStore
import com.mowtiie.writa.core.network.ApiException
import com.mowtiie.writa.core.network.ConnectionNotConfiguredException
import com.mowtiie.writa.core.network.NotSignedInException
import com.mowtiie.writa.core.network.SchemaCheck
import com.mowtiie.writa.core.network.SchemaOutdatedException
import com.mowtiie.writa.core.network.executeApi
import com.mowtiie.writa.core.security.SessionStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/**
 * PostgREST calls for the `notebooks` and `tags` tables, as [com.mowtiie.writa.feature.notes.remote.NoteRemoteDataSource]
 * does for notes. Ids are made on the device, so a write is an upsert: sending the same record twice (a retry after
 * a lost answer) changes nothing. A deleted record is sent with `deleted_at`, never removed.
 */
class NotebookRemoteDataSource(
    private val connectionStore: ConnectionStore,
    private val sessionStore: SessionStore,
    private val client: OkHttpClient,
    private val json: Json,
    private val ioDispatcher: CoroutineDispatcher,
) {
    suspend fun fetchNotebooks(): List<RemoteNotebook> = fetchAll(NOTEBOOKS_PATH, RemoteNotebook.serializer())

    suspend fun fetchTags(): List<RemoteTag> = fetchAll(TAGS_PATH, RemoteTag.serializer())

    suspend fun upsert(notebook: Notebook): RemoteNotebook =
        write(
            NOTEBOOKS_PATH,
            buildJsonObject {
                put("id", notebook.id)
                put("name", notebook.name)
                put("parent_id", notebook.parentId?.let(::JsonPrimitive) ?: JsonNull)
                put("description", notebook.description)
                if (notebook.createdAt.isNotEmpty()) put("created_at", notebook.createdAt)
                put("deleted_at", notebook.deletedAt?.let(::JsonPrimitive) ?: JsonNull)
            },
            RemoteNotebook.serializer(),
        )

    /** Throws [ApiException] with code 409 when another tag already has this name. */
    suspend fun upsert(tag: TagRecord): RemoteTag =
        write(
            TAGS_PATH,
            buildJsonObject {
                put("id", tag.id)
                put("name", tag.name)
                if (tag.createdAt.isNotEmpty()) put("created_at", tag.createdAt)
                put("deleted_at", tag.deletedAt?.let(::JsonPrimitive) ?: JsonNull)
            },
            RemoteTag.serializer(),
        )

    private suspend fun <T> fetchAll(
        path: String,
        serializer: KSerializer<T>,
    ): List<T> {
        val all = mutableListOf<T>()
        while (true) {
            val request =
                request(path, "select=*&order=created_at.asc,id.asc&limit=$PAGE_SIZE&offset=${all.size}").get().build()
            val page = parse(call(request), serializer)
            all += page
            if (page.size < PAGE_SIZE) return all
        }
    }

    private suspend fun <T> write(
        path: String,
        body: JsonObject,
        serializer: KSerializer<T>,
    ): T {
        val request =
            request(path, "on_conflict=id")
                .post(body.asBody())
                .header("Prefer", "resolution=merge-duplicates,return=representation")
                .build()
        return parse(call(request), serializer).firstOrNull() ?: throw IOException("Upsert returned no row")
    }

    private suspend fun call(request: Request): String =
        try {
            client.executeApi(request, ioDispatcher)
        } catch (e: ApiException) {
            throw if (SchemaCheck.isSchemaProblem(e)) SchemaOutdatedException(emptyList()) else e
        }

    private suspend fun request(
        path: String,
        query: String,
    ): Request.Builder {
        val connection = connectionStore.current() ?: throw ConnectionNotConfiguredException()
        val token = sessionStore.current()?.accessToken ?: throw NotSignedInException()
        val url = "${connection.baseUrl}$path?$query".toHttpUrlOrNull() ?: throw ConnectionNotConfiguredException()
        return Request
            .Builder()
            .url(url)
            .header("apikey", connection.anonKey)
            .header("Authorization", "Bearer $token")
    }

    private fun JsonElement.asBody() = toString().toRequestBody(JSON)

    private fun <T> parse(
        text: String,
        serializer: KSerializer<T>,
    ): List<T> =
        try {
            json.decodeFromString(ListSerializer(serializer), text)
        } catch (e: SerializationException) {
            throw IOException("Unreadable response", e)
        } catch (e: IllegalArgumentException) {
            throw IOException("Unreadable response", e)
        }

    private companion object {
        const val PAGE_SIZE = 500
        const val NOTEBOOKS_PATH = "/rest/v1/notebooks"
        const val TAGS_PATH = "/rest/v1/tags"
        val JSON = "application/json".toMediaType()
    }
}

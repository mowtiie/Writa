package com.mowtiie.writa.feature.settings.backup

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.OpenableColumns
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant

class ContentResolverDocuments(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) : DocumentOpener {
    override suspend fun write(
        uri: String,
        block: suspend (OutputStream) -> Unit,
    ) {
        withContext(ioDispatcher) {
            val out =
                context.contentResolver.openOutputStream(Uri.parse(uri))
                    ?: throw IOException("Cannot open the file")
            out.use { block(it) }
        }
    }

    override suspend fun <T> read(
        uri: String,
        block: suspend (InputStream) -> T,
    ): T =
        withContext(ioDispatcher) {
            val input =
                context.contentResolver.openInputStream(Uri.parse(uri)) ?: throw IOException("Cannot open the file")
            input.use { block(it) }
        }

    override suspend fun <T> files(
        uri: String,
        block: (Sequence<PickedFile>) -> T,
    ): T =
        withContext(ioDispatcher) {
            val picked = Uri.parse(uri)
            val found =
                if (DocumentsContract.isTreeUri(picked)) {
                    under(picked, DocumentsContract.getTreeDocumentId(picked), "", depth = 0)
                } else {
                    sequenceOf(single(picked))
                }
            block(found)
        }

    private fun single(uri: Uri): PickedFile {
        // Not every provider knows when a file changed, so all columns are asked for and looked up by name.
        val (name, modified) =
            query(uri, null) { cursor ->
                val name = cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                val column = cursor.getColumnIndex(Document.COLUMN_LAST_MODIFIED)
                name to if (column < 0) null else cursor.getLongOrNull(column)
            }.firstOrNull() ?: throw IOException("Cannot read the file's name")
        return pickedFile(uri, name, modified)
    }

    /** The files of the folder [folderId] of the picked [tree], and of the folders in it. */
    private fun under(
        tree: Uri,
        folderId: String,
        path: String,
        depth: Int,
    ): Sequence<PickedFile> =
        sequence {
            val columns =
                arrayOf(
                    Document.COLUMN_DOCUMENT_ID,
                    Document.COLUMN_DISPLAY_NAME,
                    Document.COLUMN_MIME_TYPE,
                    Document.COLUMN_LAST_MODIFIED,
                )
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, folderId)
            val found =
                query(children, columns) {
                    Child(it.getString(0), it.getString(1), it.getString(2), it.getLongOrNull(3))
                }
            for (child in found) {
                if (child.type != Document.MIME_TYPE_DIR) {
                    val uri = DocumentsContract.buildDocumentUriUsingTree(tree, child.id)
                    yield(pickedFile(uri, path + child.name, child.modified))
                } else if (!child.name.startsWith('.') && depth < MAX_DEPTH) {
                    yieldAll(under(tree, child.id, "$path${child.name}/", depth + 1))
                }
            }
        }

    private class Child(
        val id: String,
        val name: String,
        val type: String,
        val modified: Long?,
    )

    private fun pickedFile(
        uri: Uri,
        path: String,
        modified: Long?,
    ) = PickedFile(path, modified?.takeIf { it > 0 }?.let(Instant::ofEpochMilli)) {
        context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open the file")
    }

    private fun <T> query(
        uri: Uri,
        columns: Array<String>?,
        read: (Cursor) -> T,
    ): List<T> =
        context.contentResolver.query(uri, columns, null, null, null)?.use { cursor ->
            buildList { while (cursor.moveToNext()) add(read(cursor)) }
        } ?: throw IOException("Cannot list the folder")

    private fun Cursor.getLongOrNull(column: Int): Long? = if (isNull(column)) null else getLong(column)

    private companion object {
        const val MAX_DEPTH = 32
    }
}

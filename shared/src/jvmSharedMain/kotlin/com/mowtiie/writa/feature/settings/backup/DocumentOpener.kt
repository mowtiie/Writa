package com.mowtiie.writa.feature.settings.backup

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Opens a document the user picked with the system file picker, on the IO dispatcher, and closes it afterwards. */
interface DocumentOpener {
    suspend fun write(
        uri: String,
        block: suspend (OutputStream) -> Unit,
    )

    suspend fun <T> read(
        uri: String,
        block: suspend (InputStream) -> T,
    ): T
}

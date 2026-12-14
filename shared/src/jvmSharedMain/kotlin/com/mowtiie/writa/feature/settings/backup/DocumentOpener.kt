package com.mowtiie.writa.feature.settings.backup

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant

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

    /**
     * The file at [uri], or every file under it when it is a folder, handed to [block] on the IO dispatcher. Paths
     * start below the folder that was picked. Listing and opening happen as [block] asks for them.
     */
    suspend fun <T> files(
        uri: String,
        block: (Sequence<PickedFile>) -> T,
    ): T
}

/** A file picked for import, or found in a picked folder. */
class PickedFile(
    /** With `/` between its parts. */
    val path: String,
    val modifiedAt: Instant?,
    val open: () -> InputStream,
)

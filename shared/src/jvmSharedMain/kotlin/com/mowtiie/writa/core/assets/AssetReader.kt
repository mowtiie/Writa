package com.mowtiie.writa.core.assets

import java.io.IOException

/** Reads text files that ship inside the app, such as the licence and `schema.sql`. */
interface AssetReader {
    /** The text of the asset [name]. Throws [IOException] if it cannot be read. */
    @Throws(IOException::class)
    suspend fun read(name: String): String

    companion object {
        const val LICENSE = "license.txt"
        const val SCHEMA = "schema.sql"
    }
}

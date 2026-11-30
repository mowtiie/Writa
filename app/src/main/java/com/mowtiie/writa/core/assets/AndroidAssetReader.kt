package com.mowtiie.writa.core.assets

import android.content.Context
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException

class AndroidAssetReader(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) : AssetReader {
    override suspend fun read(name: String): String =
        withContext(ioDispatcher) {
            context.assets
                .open(name)
                .bufferedReader()
                .use { it.readText() }
        }
}

package com.mowtiie.writa.core.database

import androidx.room.withTransaction

/** [TransactionRunner] on Android, through Room's `withTransaction`. */
class RoomTransactionRunner(
    private val database: AppDatabase,
) : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> T): T = database.withTransaction { block() }
}

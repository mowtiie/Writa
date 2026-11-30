package com.mowtiie.writa.core.database

/** Runs several DAO calls as one all-or-nothing change. A seam so cache logic can be tested without Room. */
interface TransactionRunner {
    suspend fun <T> run(block: suspend () -> T): T
}

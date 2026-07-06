package com.kelotra.app.server.database

import com.kelotra.app.server.repository.TransactionRunner
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction

class ExposedTransactionRunner(
    private val database: Database,
) : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> T): T =
        suspendTransaction(database) {
            block()
        }
}

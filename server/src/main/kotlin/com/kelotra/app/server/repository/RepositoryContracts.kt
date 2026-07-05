package com.kelotra.app.server.repository

interface TransactionRunner {
    suspend fun <T> run(block: suspend () -> T): T
}

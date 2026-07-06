package com.kelotra.app.server.repository

import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import java.sql.Connection
import java.sql.ResultSet
import java.sql.Timestamp
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

internal fun currentConnection(): Connection =
    TransactionManager.current().connection.connection as Connection

internal fun ResultSet.uuid(column: String): UUID =
    UUID.fromString(getString(column))

internal fun ResultSet.nullableUuid(column: String): UUID? =
    getString(column)?.let(UUID::fromString)

internal fun ResultSet.instantString(column: String): String =
    getTimestamp(column).toInstantString()

internal fun ResultSet.nullableInstantString(column: String): String? =
    getTimestamp(column)?.toInstantString()

internal fun ResultSet.localDate(column: String): LocalDate =
    getDate(column).toLocalDate()

private fun Timestamp.toInstantString(): String =
    toInstant().toString()

internal fun nowIsoString(): String =
    Instant.now().toString()

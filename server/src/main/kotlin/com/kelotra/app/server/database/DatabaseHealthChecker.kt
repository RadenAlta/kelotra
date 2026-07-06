package com.kelotra.app.server.database

import javax.sql.DataSource

interface DatabaseReadinessChecker {
    fun isConnected(): Boolean
}

class DatabaseHealthChecker(
    private val dataSource: DataSource,
) : DatabaseReadinessChecker {
    override fun isConnected(): Boolean =
        dataSource.connection.use { connection ->
            connection.prepareStatement("SELECT 1").use { statement ->
                statement.executeQuery().use { resultSet ->
                    resultSet.next()
                }
            }
        }
}

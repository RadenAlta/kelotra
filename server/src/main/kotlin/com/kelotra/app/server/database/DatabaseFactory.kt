package com.kelotra.app.server.database

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.jetbrains.exposed.v1.jdbc.Database

object DatabaseFactory {
    fun createDataSource(settings: DatabaseSettings): HikariDataSource {
        val config = HikariConfig().apply {
            jdbcUrl = settings.jdbcUrl
            username = settings.user
            password = settings.password
            maximumPoolSize = settings.poolSize
            poolName = "kelotra-postgres-pool"
            driverClassName = "org.postgresql.Driver"
            validate()
        }
        return HikariDataSource(config)
    }

    fun connect(dataSource: HikariDataSource): Database =
        Database.connect(dataSource)
}

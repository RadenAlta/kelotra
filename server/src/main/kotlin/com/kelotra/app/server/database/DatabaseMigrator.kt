package com.kelotra.app.server.database

import org.flywaydb.core.Flyway
import org.slf4j.LoggerFactory
import javax.sql.DataSource

class DatabaseMigrator(
    private val dataSource: DataSource,
    private val settings: DatabaseSettings,
) {
    private val logger = LoggerFactory.getLogger(DatabaseMigrator::class.java)

    fun migrate() {
        logger.info("Running database migrations from {}", settings.migrationLocation)
        Flyway.configure()
            .dataSource(dataSource)
            .locations(settings.migrationLocation)
            .sqlMigrationPrefix("")
            .sqlMigrationSeparator("_")
            .sqlMigrationSuffixes(".sql")
            .baselineOnMigrate(true)
            .baselineVersion("1")
            .load()
            .migrate()
        logger.info("Database migrations finished")
    }
}

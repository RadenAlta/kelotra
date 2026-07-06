package com.kelotra.app.server.database

data class DatabaseSettings(
    val host: String,
    val port: Int,
    val database: String,
    val user: String,
    val password: String,
    val poolSize: Int = 10,
    val migrationLocation: String = DEFAULT_MIGRATION_LOCATION,
) {
    val jdbcUrl: String
        get() = "jdbc:postgresql://$host:$port/$database"

    companion object {
        fun fromEnvironment(): DatabaseSettings =
            DatabaseSettings(
                host = System.getenv("POSTGRES_HOST") ?: "127.0.0.1",
                port = System.getenv("POSTGRES_PORT")?.toIntOrNull() ?: 5432,
                database = System.getenv("POSTGRES_DB") ?: "kelotra_dev",
                user = System.getenv("POSTGRES_USER") ?: "kelotra",
                password = System.getenv("POSTGRES_PASSWORD") ?: "",
                poolSize = System.getenv("POSTGRES_POOL_SIZE")?.toIntOrNull() ?: 10,
            )

        const val DEFAULT_MIGRATION_LOCATION = "classpath:migrations"
    }
}

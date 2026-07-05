package com.kelotra.app.server.database

data class DatabaseSettings(
    val host: String,
    val port: Int,
    val database: String,
    val user: String,
) {
    companion object {
        fun fromEnvironment(): DatabaseSettings =
            DatabaseSettings(
                host = System.getenv("POSTGRES_HOST") ?: "127.0.0.1",
                port = System.getenv("POSTGRES_PORT")?.toIntOrNull() ?: 5432,
                database = System.getenv("POSTGRES_DB") ?: "kelotra_dev",
                user = System.getenv("POSTGRES_USER") ?: "kelotra",
            )
    }
}

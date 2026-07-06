package com.kelotra.app.server.config

data class ServerConfig(
    val host: String,
    val port: Int,
    val environment: String,
) {
    val isDevelopment: Boolean
        get() = environment.equals("development", ignoreCase = true)

    companion object {
        fun fromEnvironment(): ServerConfig =
            ServerConfig(
                host = System.getenv("SERVER_HOST") ?: "0.0.0.0",
                port = System.getenv("SERVER_PORT")?.toIntOrNull() ?: 8080,
                environment = System.getenv("APP_ENV") ?: "development",
            )
    }
}

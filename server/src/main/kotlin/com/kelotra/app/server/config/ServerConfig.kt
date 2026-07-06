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

data class JwtSettings(
    val secret: String,
    val issuer: String,
    val audience: String,
    val realm: String,
    val expiresInMinutes: Long,
) {
    companion object {
        private const val MIN_SECRET_LENGTH = 32

        fun fromEnvironment(config: ServerConfig): JwtSettings {
            val secret = System.getenv("JWT_SECRET")?.trim().orEmpty()
            validateSecret(secret, config)

            return JwtSettings(
                secret = secret,
                issuer = System.getenv("JWT_ISSUER")?.trim()?.takeIf { it.isNotBlank() } ?: "kelotra-server",
                audience = System.getenv("JWT_AUDIENCE")?.trim()?.takeIf { it.isNotBlank() } ?: "kelotra-client",
                realm = System.getenv("JWT_REALM")?.trim()?.takeIf { it.isNotBlank() } ?: "Kelotra API",
                expiresInMinutes = System.getenv("JWT_EXPIRES_IN_MINUTES")
                    ?.trim()
                    ?.toLongOrNull()
                    ?.takeIf { it > 0 }
                    ?: 60,
            )
        }

        private fun validateSecret(secret: String, config: ServerConfig) {
            val isPlaceholder = secret.isBlank() ||
                secret.equals("replace-with-local-secret", ignoreCase = true) ||
                secret.equals("replace-with-production-secret", ignoreCase = true) ||
                secret.equals("change-me", ignoreCase = true)

            if (isPlaceholder || secret.length < MIN_SECRET_LENGTH) {
                val scope = if (config.isDevelopment) "development" else "production"
                throw IllegalStateException(
                    "JWT_SECRET untuk $scope wajib diisi dengan secret minimal $MIN_SECRET_LENGTH karakter.",
                )
            }
        }
    }
}

data class CorsSettings(
    val allowedOrigins: List<String>,
    val allowCredentials: Boolean,
) {
    companion object {
        fun fromEnvironment(config: ServerConfig): CorsSettings {
            val origins = System.getenv("CORS_ALLOWED_ORIGINS")
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.distinct()
                ?: emptyList()

            if (!config.isDevelopment && origins.isEmpty()) {
                throw IllegalStateException("CORS_ALLOWED_ORIGINS wajib diisi pada production.")
            }
            if (!config.isDevelopment && origins.any { it == "*" }) {
                throw IllegalStateException("Wildcard CORS origin tidak diizinkan pada production.")
            }

            return CorsSettings(
                allowedOrigins = origins,
                allowCredentials = System.getenv("CORS_ALLOW_CREDENTIALS")
                    ?.trim()
                    ?.equals("true", ignoreCase = true)
                    ?: false,
            )
        }
    }
}

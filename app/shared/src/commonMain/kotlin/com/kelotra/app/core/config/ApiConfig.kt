package com.kelotra.app.core.config

enum class KelotraDataMode {
    LOCAL_DEMO,
    SERVER_API,
}

enum class ApiEnvironment {
    LOCAL_DEMO,
    LOCAL_SERVER,
    CUSTOM_SERVER,
}

data class ApiConfig(
    val environment: ApiEnvironment = ApiEnvironment.LOCAL_SERVER,
    val baseUrl: String = defaultApiBaseUrl(),
    val connectTimeoutMillis: Long = 15_000,
    val requestTimeoutMillis: Long = 30_000,
) {
    val normalizedBaseUrl: String = baseUrl.trim().trimEnd('/')

    init {
        require(normalizedBaseUrl.isNotBlank()) { "API base URL tidak boleh kosong." }
    }

    companion object {
        fun default(): ApiConfig = ApiConfig()

        fun localDemo(): ApiConfig =
            ApiConfig(environment = ApiEnvironment.LOCAL_DEMO)

        fun localServer(baseUrl: String = defaultApiBaseUrl()): ApiConfig =
            ApiConfig(
                environment = ApiEnvironment.LOCAL_SERVER,
                baseUrl = baseUrl,
            )

        fun customServer(baseUrl: String): ApiConfig =
            ApiConfig(
                environment = ApiEnvironment.CUSTOM_SERVER,
                baseUrl = baseUrl,
            )
    }
}

expect fun defaultApiBaseUrl(): String

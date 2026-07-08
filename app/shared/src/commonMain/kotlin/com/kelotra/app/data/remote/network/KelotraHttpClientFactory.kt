package com.kelotra.app.data.remote.network

import com.kelotra.app.core.config.ApiConfig
import com.kelotra.app.data.remote.dto.apiJson
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json

object KelotraHttpClientFactory {
    fun create(config: ApiConfig = ApiConfig.default()): HttpClient =
        HttpClient {
            configure(config)
        }

    fun create(engine: HttpClientEngine, config: ApiConfig = ApiConfig.default()): HttpClient =
        HttpClient(engine) {
            configure(config)
        }

    private fun io.ktor.client.HttpClientConfig<*>.configure(config: ApiConfig) {
        install(ContentNegotiation) {
            json(apiJson)
        }
        if (config.connectTimeoutMillis > 0 || config.requestTimeoutMillis > 0) {
            install(HttpTimeout) {
                if (config.connectTimeoutMillis > 0) {
                    connectTimeoutMillis = config.connectTimeoutMillis
                }
                if (config.requestTimeoutMillis > 0) {
                    requestTimeoutMillis = config.requestTimeoutMillis
                }
            }
        }
        expectSuccess = false
        defaultRequest {
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
        }
    }
}

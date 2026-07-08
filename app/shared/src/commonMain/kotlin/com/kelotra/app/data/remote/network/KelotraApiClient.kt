package com.kelotra.app.data.remote.network

import com.kelotra.app.core.config.ApiConfig
import com.kelotra.app.data.remote.session.ApiSessionStorage
import com.kelotra.app.data.remote.session.createApiSessionStorage
import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.request.put
import io.ktor.client.request.url
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess

class KelotraApiClient(
    private val config: ApiConfig = ApiConfig.default(),
    private val sessionStorage: ApiSessionStorage = createApiSessionStorage(),
    private val httpClient: HttpClient = KelotraHttpClientFactory.create(config),
) {
    suspend fun getJson(
        path: String,
        requiresAuth: Boolean = true,
        query: Map<String, String?> = emptyMap(),
    ): ApiResult<String> =
        execute {
            httpClient.get(urlFor(path)) {
                accept(ContentType.Application.Json)
                header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                applyAuthIfNeeded(requiresAuth)
                url {
                    query.forEach { (key, value) ->
                        if (!value.isNullOrBlank()) {
                            parameters.append(key, value)
                        }
                    }
                }
            }
        }

    suspend fun postJson(
        path: String,
        body: String,
        requiresAuth: Boolean = true,
    ): ApiResult<String> =
        execute {
            httpClient.post(urlFor(path)) {
                accept(ContentType.Application.Json)
                header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                applyAuthIfNeeded(requiresAuth)
                setBody(body)
            }
        }

    suspend fun putJson(
        path: String,
        body: String,
        requiresAuth: Boolean = true,
    ): ApiResult<String> =
        execute {
            httpClient.put(urlFor(path)) {
                accept(ContentType.Application.Json)
                header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                applyAuthIfNeeded(requiresAuth)
                setBody(body)
            }
        }

    suspend fun deleteJson(
        path: String,
        requiresAuth: Boolean = true,
    ): ApiResult<String> =
        execute {
            httpClient.delete(urlFor(path)) {
                accept(ContentType.Application.Json)
                header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                applyAuthIfNeeded(requiresAuth)
            }
        }

    private suspend fun execute(block: suspend () -> HttpResponse): ApiResult<String> =
        try {
            val response = block()
            val body = response.bodyAsText()
            if (response.status.isSuccess()) {
                ApiResult.Success(body)
            } else {
                ApiResult.Failure(ApiErrorMapper.fromHttp(response.status.value, body))
            }
        } catch (throwable: Throwable) {
            ApiResult.Failure(ApiErrorMapper.fromThrowable(throwable))
        }

    private suspend fun io.ktor.client.request.HttpRequestBuilder.applyAuthIfNeeded(requiresAuth: Boolean) {
        if (!requiresAuth) return
        val session = sessionStorage.load() ?: return
        val tokenType = session.tokenType.ifBlank { "Bearer" }
        header(HttpHeaders.Authorization, "$tokenType ${session.token}")
    }

    private fun urlFor(path: String): String {
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        return "${config.normalizedBaseUrl}$normalizedPath"
    }
}

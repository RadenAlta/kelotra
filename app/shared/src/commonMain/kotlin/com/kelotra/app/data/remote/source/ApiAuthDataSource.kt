package com.kelotra.app.data.remote.source

import com.kelotra.app.data.remote.dto.CurrentUserResponseDto
import com.kelotra.app.data.remote.dto.LoginRequestDto
import com.kelotra.app.data.remote.dto.LoginResponseDto
import com.kelotra.app.data.remote.dto.apiJson
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.network.KelotraApiClient
import com.kelotra.app.data.remote.network.mapCatching

class ApiAuthDataSource(
    private val apiClient: KelotraApiClient,
) {
    suspend fun login(request: LoginRequestDto): ApiResult<LoginResponseDto> =
        apiClient.postJson(
            path = "/api/v1/auth/login",
            body = apiJson.encodeToString(LoginRequestDto.serializer(), request),
            requiresAuth = false,
        ).mapCatching { raw ->
            apiJson.decodeFromString(LoginResponseDto.serializer(), raw)
        }

    suspend fun me(): ApiResult<CurrentUserResponseDto> =
        apiClient.getJson("/api/v1/auth/me")
            .mapCatching { raw ->
                apiJson.decodeFromString(CurrentUserResponseDto.serializer(), raw)
            }
}

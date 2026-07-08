package com.kelotra.app.data.remote.repository

import com.kelotra.app.core.time.currentEpochMillis
import com.kelotra.app.data.remote.dto.LoginRequestDto
import com.kelotra.app.data.remote.mapper.toApiSession
import com.kelotra.app.data.remote.mapper.toDomain
import com.kelotra.app.data.remote.network.ApiError
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.network.map
import com.kelotra.app.data.remote.session.ApiSession
import com.kelotra.app.data.remote.session.ApiSessionStorage
import com.kelotra.app.data.remote.session.createApiSessionStorage
import com.kelotra.app.domain.model.CurrentUser

class ApiAuthRepository(
    private val dataSource: com.kelotra.app.data.remote.source.ApiAuthDataSource,
    private val sessionStorage: ApiSessionStorage = createApiSessionStorage(),
    private val nowEpochMillis: () -> Long = ::currentEpochMillis,
) {
    suspend fun login(email: String, password: String): ApiResult<ApiSession> {
        val result = dataSource.login(
            LoginRequestDto(
                email = email,
                password = password,
            ),
        )
        return when (result) {
            is ApiResult.Success -> {
                val session = result.data.toApiSession(nowEpochMillis())
                sessionStorage.save(session)
                ApiResult.Success(session)
            }
            is ApiResult.Failure -> result
        }
    }

    suspend fun currentUser(): ApiResult<CurrentUser> =
        dataSource.me().map { it.toDomain() }

    suspend fun restoreSession(): ApiResult<ApiSession?> {
        val session = sessionStorage.load() ?: return ApiResult.Success(null)
        return if (session.isExpired(nowEpochMillis())) {
            sessionStorage.clear()
            ApiResult.Failure(
                ApiError.TokenExpired(
                    message = "Sesi API sudah kedaluwarsa.",
                    code = "TOKEN_EXPIRED",
                ),
            )
        } else {
            ApiResult.Success(session)
        }
    }

    suspend fun logout(): ApiResult<Unit> {
        sessionStorage.clear()
        return ApiResult.Success(Unit)
    }
}

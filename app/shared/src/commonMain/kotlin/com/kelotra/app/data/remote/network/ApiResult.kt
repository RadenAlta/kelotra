package com.kelotra.app.data.remote.network

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Failure(val error: ApiError) : ApiResult<Nothing>()
}

inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> =
    when (this) {
        is ApiResult.Success -> ApiResult.Success(transform(data))
        is ApiResult.Failure -> this
    }

inline fun <T, R> ApiResult<T>.mapCatching(transform: (T) -> R): ApiResult<R> =
    when (this) {
        is ApiResult.Success -> runCatching {
            ApiResult.Success(transform(data))
        }.getOrElse { throwable ->
            ApiResult.Failure(ApiError.SerializationFailure(causeMessage = throwable.message))
        }
        is ApiResult.Failure -> this
    }

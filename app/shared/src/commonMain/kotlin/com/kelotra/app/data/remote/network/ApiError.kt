package com.kelotra.app.data.remote.network

import com.kelotra.app.data.remote.dto.ApiErrorResponseDto
import com.kelotra.app.data.remote.dto.apiJson
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.CancellationException

sealed class ApiError(
    open val message: String,
    open val statusCode: Int? = null,
    open val code: String? = null,
    open val details: Map<String, String> = emptyMap(),
) {
    data class Unauthorized(
        override val message: String,
        override val statusCode: Int? = null,
        override val code: String? = null,
        override val details: Map<String, String> = emptyMap(),
    ) : ApiError(message, statusCode, code, details)

    data class InvalidCredentials(
        override val message: String,
        override val statusCode: Int? = null,
        override val code: String? = null,
        override val details: Map<String, String> = emptyMap(),
    ) : ApiError(message, statusCode, code, details)

    data class TokenInvalid(
        override val message: String,
        override val statusCode: Int? = null,
        override val code: String? = null,
        override val details: Map<String, String> = emptyMap(),
    ) : ApiError(message, statusCode, code, details)

    data class TokenExpired(
        override val message: String,
        override val statusCode: Int? = null,
        override val code: String? = null,
        override val details: Map<String, String> = emptyMap(),
    ) : ApiError(message, statusCode, code, details)

    data class UserInactive(
        override val message: String,
        override val statusCode: Int? = null,
        override val code: String? = null,
        override val details: Map<String, String> = emptyMap(),
    ) : ApiError(message, statusCode, code, details)

    data class Forbidden(
        override val message: String,
        override val statusCode: Int? = null,
        override val code: String? = null,
        override val details: Map<String, String> = emptyMap(),
    ) : ApiError(message, statusCode, code, details)

    data class NotFound(
        override val message: String,
        override val statusCode: Int? = null,
        override val code: String? = null,
        override val details: Map<String, String> = emptyMap(),
    ) : ApiError(message, statusCode, code, details)

    data class Validation(
        override val message: String,
        override val statusCode: Int? = null,
        override val code: String? = null,
        override val details: Map<String, String> = emptyMap(),
    ) : ApiError(message, statusCode, code, details)

    data class Conflict(
        override val message: String,
        override val statusCode: Int? = null,
        override val code: String? = null,
        override val details: Map<String, String> = emptyMap(),
    ) : ApiError(message, statusCode, code, details)

    data class ActiveBorrowingExists(
        override val message: String,
        override val statusCode: Int? = null,
        override val code: String? = null,
        override val details: Map<String, String> = emptyMap(),
    ) : ApiError(message, statusCode, code, details)

    data class ActiveReturnExists(
        override val message: String,
        override val statusCode: Int? = null,
        override val code: String? = null,
        override val details: Map<String, String> = emptyMap(),
    ) : ApiError(message, statusCode, code, details)

    data class InsufficientStock(
        override val message: String,
        override val statusCode: Int? = null,
        override val code: String? = null,
        override val details: Map<String, String> = emptyMap(),
    ) : ApiError(message, statusCode, code, details)

    data class ServerError(
        override val message: String,
        override val statusCode: Int? = null,
        override val code: String? = null,
        override val details: Map<String, String> = emptyMap(),
    ) : ApiError(message, statusCode, code, details)

    data class Timeout(
        override val message: String = "Koneksi ke server melewati batas waktu.",
    ) : ApiError(message)

    data class NetworkUnavailable(
        override val message: String = "Server tidak dapat dihubungi. Periksa koneksi atau alamat API.",
        val causeMessage: String? = null,
    ) : ApiError(message)

    data class SerializationFailure(
        override val message: String = "Response server tidak dapat dibaca.",
        val causeMessage: String? = null,
    ) : ApiError(message)

    data class Unknown(
        override val message: String = "Terjadi kesalahan yang belum dikenali.",
        override val statusCode: Int? = null,
        override val code: String? = null,
        val causeMessage: String? = null,
    ) : ApiError(message, statusCode, code)
}

object ApiErrorMapper {
    fun fromHttp(statusCode: Int, rawBody: String): ApiError {
        val body = decodeErrorBody(rawBody)
        val code = body?.error?.code
        val message = body?.error?.message ?: defaultMessage(statusCode)
        val details = body?.error?.details.orEmpty()

        return when (code) {
            "UNAUTHORIZED" -> ApiError.Unauthorized(message, statusCode, code, details)
            "INVALID_CREDENTIALS" -> ApiError.InvalidCredentials(message, statusCode, code, details)
            "TOKEN_EXPIRED" -> ApiError.TokenExpired(message, statusCode, code, details)
            "TOKEN_INVALID" -> ApiError.TokenInvalid(message, statusCode, code, details)
            "USER_INACTIVE" -> ApiError.UserInactive(message, statusCode, code, details)

            "FORBIDDEN" -> ApiError.Forbidden(message, statusCode, code, details)
            "NOT_FOUND" -> ApiError.NotFound(message, statusCode, code, details)
            "VALIDATION_ERROR" -> ApiError.Validation(message, statusCode, code, details)
            "CONFLICT" -> ApiError.Conflict(message, statusCode, code, details)
            "ACTIVE_BORROWING_EXISTS" -> ApiError.ActiveBorrowingExists(message, statusCode, code, details)
            "ACTIVE_RETURN_EXISTS" -> ApiError.ActiveReturnExists(message, statusCode, code, details)

            "INSUFFICIENT_STOCK" -> ApiError.InsufficientStock(message, statusCode, code, details)
            "INTERNAL_ERROR" -> ApiError.ServerError(message, statusCode, code, details)
            else -> when (statusCode) {
                400 -> ApiError.Validation(message, statusCode, code, details)
                401 -> ApiError.Unauthorized(message, statusCode, code, details)
                403 -> ApiError.Forbidden(message, statusCode, code, details)
                404 -> ApiError.NotFound(message, statusCode, code, details)
                409 -> ApiError.Conflict(message, statusCode, code, details)
                422 -> ApiError.Validation(message, statusCode, code, details)
                in 500..599 -> ApiError.ServerError(message, statusCode, code, details)
                else -> ApiError.Unknown(message, statusCode, code)
            }
        }
    }

    fun fromThrowable(throwable: Throwable): ApiError {
        if (throwable is CancellationException) throw throwable
        return when (throwable) {
            is HttpRequestTimeoutException -> ApiError.Timeout()
            else -> ApiError.NetworkUnavailable(causeMessage = throwable.message)
        }
    }

    private fun decodeErrorBody(rawBody: String): ApiErrorResponseDto? =
        runCatching {
            apiJson.decodeFromString(ApiErrorResponseDto.serializer(), rawBody)
        }.getOrNull()

    private fun defaultMessage(statusCode: Int): String =
        when (statusCode) {
            400 -> "Request tidak valid."
            401 -> "Sesi tidak valid atau belum login."
            403 -> "Role tidak diizinkan mengakses data ini."
            404 -> "Data tidak ditemukan."
            409 -> "Data sedang konflik dengan aturan bisnis."
            422 -> "Data tidak memenuhi aturan bisnis."
            in 500..599 -> "Server mengalami gangguan."
            else -> "Request gagal dengan status $statusCode."
        }
}

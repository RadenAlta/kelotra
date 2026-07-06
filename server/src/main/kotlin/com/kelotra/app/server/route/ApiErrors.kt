package com.kelotra.app.server.route

import com.kelotra.app.server.dto.ApiErrorBodyDto
import com.kelotra.app.server.dto.ApiErrorResponseDto
import io.ktor.http.HttpStatusCode

enum class ApiErrorCode {
    UNAUTHORIZED,
    FORBIDDEN,
    NOT_FOUND,
    VALIDATION_ERROR,
    CONFLICT,
    ACTIVE_BORROWING_EXISTS,
    ACTIVE_RETURN_EXISTS,
    INSUFFICIENT_STOCK,
    INVALID_CREDENTIALS,
    TOKEN_EXPIRED,
    TOKEN_INVALID,
    USER_INACTIVE,
    INTERNAL_ERROR,
}

class ApiException(
    val code: ApiErrorCode,
    val statusCode: HttpStatusCode,
    override val message: String,
    val details: Map<String, String> = emptyMap(),
) : RuntimeException(message)

fun apiError(
    code: ApiErrorCode,
    message: String,
    details: Map<String, String> = emptyMap(),
): ApiErrorResponseDto =
    ApiErrorResponseDto(
        error = ApiErrorBodyDto(
            code = code.name,
            message = message,
            details = details,
        ),
    )

fun validationError(
    message: String = "Data tidak valid.",
    details: Map<String, String> = emptyMap(),
): Nothing = throw ApiException(
    code = ApiErrorCode.VALIDATION_ERROR,
    statusCode = HttpStatusCode.BadRequest,
    message = message,
    details = details,
)

fun unauthorized(message: String = "Aktor development tidak valid."): Nothing =
    throw ApiException(ApiErrorCode.UNAUTHORIZED, HttpStatusCode.Unauthorized, message)

fun forbidden(message: String = "Role tidak diizinkan mengakses endpoint ini."): Nothing =
    throw ApiException(ApiErrorCode.FORBIDDEN, HttpStatusCode.Forbidden, message)

fun notFound(message: String): Nothing =
    throw ApiException(ApiErrorCode.NOT_FOUND, HttpStatusCode.NotFound, message)

fun conflict(message: String, details: Map<String, String> = emptyMap()): Nothing =
    throw ApiException(ApiErrorCode.CONFLICT, HttpStatusCode.Conflict, message, details)

fun activeBorrowingExists(message: String = "Member masih memiliki peminjaman aktif untuk aset ini."): Nothing =
    throw ApiException(ApiErrorCode.ACTIVE_BORROWING_EXISTS, HttpStatusCode.Conflict, message)

fun activeReturnExists(message: String = "Pengajuan pengembalian aktif sudah ada."): Nothing =
    throw ApiException(ApiErrorCode.ACTIVE_RETURN_EXISTS, HttpStatusCode.Conflict, message)

fun insufficientStock(message: String = "Stok aset tidak mencukupi."): Nothing =
    throw ApiException(ApiErrorCode.INSUFFICIENT_STOCK, HttpStatusCode.UnprocessableEntity, message)

fun invalidCredentials(message: String = "Email atau kata sandi tidak valid."): Nothing =
    throw ApiException(ApiErrorCode.INVALID_CREDENTIALS, HttpStatusCode.Unauthorized, message)

fun tokenExpired(message: String = "Token sudah kedaluwarsa."): Nothing =
    throw ApiException(ApiErrorCode.TOKEN_EXPIRED, HttpStatusCode.Unauthorized, message)

fun tokenInvalid(message: String = "Token tidak valid."): Nothing =
    throw ApiException(ApiErrorCode.TOKEN_INVALID, HttpStatusCode.Unauthorized, message)

fun userInactive(message: String = "User tidak aktif atau tidak ditemukan."): Nothing =
    throw ApiException(ApiErrorCode.USER_INACTIVE, HttpStatusCode.Unauthorized, message)

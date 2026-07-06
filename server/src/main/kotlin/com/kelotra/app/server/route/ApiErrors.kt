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

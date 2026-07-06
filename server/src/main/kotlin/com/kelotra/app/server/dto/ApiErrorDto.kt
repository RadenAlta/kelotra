package com.kelotra.app.server.dto

data class ApiErrorResponseDto(
    val error: ApiErrorBodyDto,
)

data class ApiErrorBodyDto(
    val code: String,
    val message: String,
    val details: Map<String, String> = emptyMap(),
)

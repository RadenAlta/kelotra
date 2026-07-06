package com.kelotra.app.server.dto

data class HealthResponseDto(
    val status: String,
    val service: String,
)

data class DatabaseHealthResponseDto(
    val status: String,
    val database: String,
)

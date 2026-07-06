package com.kelotra.app.server.dto

data class LoginRequestDto(
    val email: String? = null,
    val password: String? = null,
)

data class LoginResponseDto(
    val token: String,
    val tokenType: String,
    val expiresInMinutes: Long,
    val user: LoginUserResponseDto,
)

data class LoginUserResponseDto(
    val id: String,
    val name: String,
    val email: String,
    val role: String,
    val unit: String,
)

data class CurrentUserResponseDto(
    val id: String,
    val name: String,
    val email: String,
    val role: String,
    val unit: String,
    val contact: String,
)

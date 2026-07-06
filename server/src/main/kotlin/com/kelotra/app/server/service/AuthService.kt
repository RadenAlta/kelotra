package com.kelotra.app.server.service

import com.kelotra.app.server.auth.AuthenticatedUser
import com.kelotra.app.server.auth.JwtService
import com.kelotra.app.server.auth.PasswordHasher
import com.kelotra.app.server.dto.CurrentUserResponseDto
import com.kelotra.app.server.dto.LoginRequestDto
import com.kelotra.app.server.dto.LoginResponseDto
import com.kelotra.app.server.dto.LoginUserResponseDto
import com.kelotra.app.server.model.BackendActivityType
import com.kelotra.app.server.model.UserRecord
import com.kelotra.app.server.repository.TransactionRunner
import com.kelotra.app.server.repository.UserRepository
import com.kelotra.app.server.route.invalidCredentials
import com.kelotra.app.server.route.userInactive
import com.kelotra.app.server.route.validationError

class AuthService(
    private val transactionRunner: TransactionRunner,
    private val userRepository: UserRepository,
    private val passwordHasher: PasswordHasher,
    private val jwtService: JwtService,
    private val activityLogService: ActivityLogService,
) {
    suspend fun login(request: LoginRequestDto): LoginResponseDto =
        transactionRunner.run {
            val email = request.email?.trim().orEmpty()
            val password = request.password.orEmpty()
            val errors = mutableMapOf<String, String>()

            if (email.isBlank()) errors["email"] = "Email wajib diisi."
            if (password.isBlank()) errors["password"] = "Kata sandi wajib diisi."
            if (errors.isNotEmpty()) validationError(details = errors)

            val credentials = userRepository.findActiveByEmail(email)
                ?: invalidCredentials()
            if (!passwordHasher.verify(password, credentials.passwordHash)) {
                invalidCredentials()
            }

            val token = jwtService.generate(credentials.user)
            activityLogService.record(
                actor = credentials.user.toAuthenticatedUser(),
                type = BackendActivityType.AUTH_LOGIN_SUCCESS,
                description = "${credentials.user.email} berhasil login.",
            )

            LoginResponseDto(
                token = token.token,
                tokenType = "Bearer",
                expiresInMinutes = token.expiresInMinutes,
                user = credentials.user.toLoginUserResponseDto(),
            )
        }

    suspend fun me(actor: AuthenticatedUser): CurrentUserResponseDto =
        transactionRunner.run {
            val user = userRepository.findActiveById(actor.id)
                ?: userInactive()
            user.toCurrentUserResponseDto()
        }
}

fun UserRecord.toAuthenticatedUser(): AuthenticatedUser =
    AuthenticatedUser(
        id = id,
        name = name,
        email = email,
        role = role,
        unit = unit,
        contact = contact,
    )

private fun UserRecord.toLoginUserResponseDto(): LoginUserResponseDto =
    LoginUserResponseDto(
        id = id.toString(),
        name = name,
        email = email,
        role = role.name,
        unit = unit,
    )

private fun UserRecord.toCurrentUserResponseDto(): CurrentUserResponseDto =
    CurrentUserResponseDto(
        id = id.toString(),
        name = name,
        email = email,
        role = role.name,
        unit = unit,
        contact = contact,
    )

package com.kelotra.app.server.auth

import com.kelotra.app.server.config.ServerConfig
import com.kelotra.app.server.model.BackendUserRole
import com.kelotra.app.server.repository.TransactionRunner
import com.kelotra.app.server.repository.UserRepository
import com.kelotra.app.server.route.forbidden
import com.kelotra.app.server.route.unauthorized
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.header
import java.util.UUID

class DevelopmentActorProvider(
    private val config: ServerConfig,
    private val transactionRunner: TransactionRunner,
    private val userRepository: UserRepository,
) {
    suspend fun requireActor(
        call: ApplicationCall,
        allowedRoles: Set<BackendUserRole>,
    ): AuthenticatedUser {
        if (!config.isDevelopment) {
            unauthorized("Development actor hanya aktif pada APP_ENV=development.")
        }

        val actorId = call.request.header(DEV_USER_ID_HEADER)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: unauthorized("Header $DEV_USER_ID_HEADER wajib diisi untuk development.")

        val userId = runCatching { UUID.fromString(actorId) }.getOrNull()
            ?: unauthorized("Header $DEV_USER_ID_HEADER tidak valid.")

        val user = transactionRunner.run {
            userRepository.findActiveById(userId)
        } ?: unauthorized("User development tidak ditemukan.")

        if (user.role !in allowedRoles) {
            forbidden()
        }

        return AuthenticatedUser(
            id = user.id,
            name = user.name,
            role = user.role,
        )
    }

    companion object {
        const val DEV_USER_ID_HEADER = "X-Kelotra-Dev-User-Id"
    }
}

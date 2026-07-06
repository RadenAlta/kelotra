package com.kelotra.app.server.auth

import com.kelotra.app.server.config.ServerConfig
import com.kelotra.app.server.model.BackendUserRole
import com.kelotra.app.server.repository.TransactionRunner
import com.kelotra.app.server.repository.UserRepository
import com.kelotra.app.server.route.forbidden
import com.kelotra.app.server.route.tokenInvalid
import com.kelotra.app.server.route.unauthorized
import com.kelotra.app.server.route.userInactive
import com.kelotra.app.server.service.toAuthenticatedUser
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.header
import org.slf4j.LoggerFactory
import java.util.UUID

class DevelopmentActorProvider(
    private val config: ServerConfig,
    private val transactionRunner: TransactionRunner,
    private val userRepository: UserRepository,
    private val jwtService: JwtService,
) {
    init {
        if (config.isDevelopment) {
            logger.info("Development actor fallback is enabled for APP_ENV=development.")
        }
    }

    suspend fun requireActor(
        call: ApplicationCall,
        allowedRoles: Set<BackendUserRole>,
    ): AuthenticatedUser {
        val bearerToken = call.request.header("Authorization")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.let { header ->
                if (!header.startsWith("Bearer ", ignoreCase = true)) {
                    tokenInvalid("Authorization Bearer token tidak valid.")
                }
                header.substringAfter(" ", missingDelimiterValue = "").trim()
                    .takeIf { it.isNotBlank() }
                    ?: tokenInvalid("Authorization Bearer token tidak valid.")
            }

        if (bearerToken != null) {
            return requireJwtActor(bearerToken, allowedRoles)
        }

        if (!config.isDevelopment) {
            tokenInvalid("Authorization Bearer token wajib diisi.")
        }

        val actorId = call.request.header(DEV_USER_ID_HEADER)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: unauthorized("Header $DEV_USER_ID_HEADER wajib diisi untuk development.")

        val userId = runCatching { UUID.fromString(actorId) }.getOrNull()
            ?: unauthorized("Header $DEV_USER_ID_HEADER tidak valid.")

        val user = transactionRunner.run {
            userRepository.findActiveById(userId)
        } ?: userInactive("User development tidak aktif atau tidak ditemukan.")

        if (user.role !in allowedRoles) {
            forbidden()
        }

        return user.toAuthenticatedUser()
    }

    private suspend fun requireJwtActor(
        token: String,
        allowedRoles: Set<BackendUserRole>,
    ): AuthenticatedUser {
        val jwt = jwtService.verify(token)
        val userId = runCatching { UUID.fromString(jwt.subject) }.getOrNull()
            ?: tokenInvalid("Subject token tidak valid.")

        val user = transactionRunner.run {
            userRepository.findActiveById(userId)
        } ?: userInactive()

        if (user.role !in allowedRoles) {
            forbidden()
        }

        return user.toAuthenticatedUser()
    }

    companion object {
        const val DEV_USER_ID_HEADER = "X-Kelotra-Dev-User-Id"
        private val logger = LoggerFactory.getLogger(DevelopmentActorProvider::class.java)
    }
}

package com.kelotra.app.server.route

import com.kelotra.app.server.database.DatabaseReadinessChecker
import com.kelotra.app.server.dto.DatabaseHealthResponseDto
import com.kelotra.app.server.dto.HealthResponseDto
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import org.slf4j.LoggerFactory

fun Route.healthRoutes(databaseHealthChecker: DatabaseReadinessChecker? = null) {
    val logger = LoggerFactory.getLogger("HealthRoutes")

    get("/health") {
        call.respond(
            HealthResponseDto(
                status = "ok",
                service = "kelotra-server",
            ),
        )
    }

    get("/health/db") {
        if (databaseHealthChecker == null) {
            call.respond(
                HttpStatusCode.ServiceUnavailable,
                apiError(ApiErrorCode.INTERNAL_ERROR, "Database health checker belum tersedia."),
            )
            return@get
        }

        runCatching { databaseHealthChecker.isConnected() }
            .onSuccess { isConnected ->
                if (isConnected) {
                    call.respond(DatabaseHealthResponseDto(status = "ok", database = "connected"))
                } else {
                    call.respond(
                        HttpStatusCode.ServiceUnavailable,
                        apiError(ApiErrorCode.INTERNAL_ERROR, "Database tidak siap."),
                    )
                }
            }
            .onFailure { error ->
                logger.warn("Database readiness check failed: {}", error.message)
                call.respond(
                    HttpStatusCode.ServiceUnavailable,
                    apiError(ApiErrorCode.INTERNAL_ERROR, "Database tidak dapat dihubungi."),
                )
            }
    }
}

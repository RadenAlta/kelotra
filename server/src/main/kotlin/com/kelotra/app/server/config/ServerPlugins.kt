package com.kelotra.app.server.config

import com.fasterxml.jackson.databind.SerializationFeature
import com.kelotra.app.server.auth.JwtService
import com.kelotra.app.server.route.ApiErrorCode
import com.kelotra.app.server.route.ApiException
import com.kelotra.app.server.route.apiError
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import io.ktor.serialization.jackson.jackson
import org.slf4j.LoggerFactory

fun Application.configureServerPlugins(jwtService: JwtService) {
    val logger = LoggerFactory.getLogger("KelotraServer")

    install(ContentNegotiation) {
        jackson {
            disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        }
    }

    install(StatusPages) {
        exception<ApiException> { call, cause ->
            call.respond(
                cause.statusCode,
                apiError(cause.code, cause.message, cause.details),
            )
        }

        exception<BadRequestException> { call, _ ->
            call.respond(
                HttpStatusCode.BadRequest,
                apiError(ApiErrorCode.VALIDATION_ERROR, "Request body tidak valid."),
            )
        }

        exception<Throwable> { call, cause ->
            logger.error("Unexpected server error: {}", cause.message)
            call.respond(
                HttpStatusCode.InternalServerError,
                apiError(ApiErrorCode.INTERNAL_ERROR, "Terjadi kesalahan internal server."),
            )
        }
    }

    install(Authentication) {
        jwt("kelotra-jwt") {
            realm = jwtService.settings.realm
            verifier(jwtService.verifier)
            validate { credential ->
                if (credential.payload.subject.isNullOrBlank()) {
                    null
                } else {
                    JWTPrincipal(credential.payload)
                }
            }
        }
    }
}

package com.kelotra.app.server.config

import com.fasterxml.jackson.databind.SerializationFeature
import com.kelotra.app.server.auth.JwtService
import com.kelotra.app.server.route.ApiErrorCode
import com.kelotra.app.server.route.ApiException
import com.kelotra.app.server.route.apiError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.HttpMethod
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import io.ktor.serialization.jackson.jackson
import org.slf4j.LoggerFactory
import java.net.URI

fun Application.configureServerPlugins(
    config: ServerConfig,
    jwtService: JwtService,
    corsSettings: CorsSettings,
) {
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

    install(CORS) {
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
        allowMethod(HttpMethod.Options)
        allowHeader(HttpHeaders.Authorization)
        allowHeader(HttpHeaders.ContentType)
        allowHeader("X-Kelotra-Dev-User-Id")
        allowCredentials = corsSettings.allowCredentials

        corsSettings.allowedOrigins.forEach { origin ->
            if (origin == "*") {
                anyHost()
            } else {
                val uri = URI(origin)
                val host = if (uri.port == -1) uri.host else "${uri.host}:${uri.port}"
                allowHost(host, schemes = listOf(uri.scheme))
            }
        }
    }

    if (config.isDevelopment) {
        logger.info("CORS allowed origins: {}", corsSettings.allowedOrigins.joinToString(", ").ifBlank { "(none)" })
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

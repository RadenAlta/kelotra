package com.kelotra.app.server.auth

import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import com.auth0.jwt.exceptions.JWTVerificationException
import com.auth0.jwt.exceptions.TokenExpiredException
import com.auth0.jwt.interfaces.DecodedJWT
import com.kelotra.app.server.config.JwtSettings
import com.kelotra.app.server.model.UserRecord
import com.kelotra.app.server.route.tokenExpired
import com.kelotra.app.server.route.tokenInvalid
import java.time.Clock
import java.time.Duration
import java.util.Date

data class GeneratedJwt(
    val token: String,
    val expiresInMinutes: Long,
)

class JwtService(
    val settings: JwtSettings,
    private val clock: Clock = Clock.systemUTC(),
) {
    private val algorithm: Algorithm = Algorithm.HMAC256(settings.secret)
    val verifier: JWTVerifier = JWT
        .require(algorithm)
        .withIssuer(settings.issuer)
        .withAudience(settings.audience)
        .build()

    fun generate(user: UserRecord): GeneratedJwt {
        val expiresAt = clock.instant().plus(Duration.ofMinutes(settings.expiresInMinutes))
        val token = JWT.create()
            .withIssuer(settings.issuer)
            .withAudience(settings.audience)
            .withSubject(user.id.toString())
            .withClaim("email", user.email)
            .withClaim("role", user.role.name)
            .withExpiresAt(Date.from(expiresAt))
            .sign(algorithm)

        return GeneratedJwt(
            token = token,
            expiresInMinutes = settings.expiresInMinutes,
        )
    }

    fun verify(token: String): DecodedJWT =
        try {
            verifier.verify(token)
        } catch (_: TokenExpiredException) {
            tokenExpired()
        } catch (_: JWTVerificationException) {
            tokenInvalid()
        } catch (_: IllegalArgumentException) {
            tokenInvalid()
        }
}

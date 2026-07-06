package com.kelotra.app.server.route

import com.kelotra.app.server.auth.DevelopmentActorProvider
import com.kelotra.app.server.dto.LoginRequestDto
import com.kelotra.app.server.model.BackendUserRole
import com.kelotra.app.server.service.AuthService
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.authRoutes(
    actorProvider: DevelopmentActorProvider,
    authService: AuthService,
) {
    route("/api/v1/auth") {
        post("/login") {
            val request = call.receive<LoginRequestDto>()
            call.respond(authService.login(request))
        }

        get("/me") {
            val actor = actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN, BackendUserRole.MEMBER))
            call.respond(authService.me(actor))
        }
    }
}

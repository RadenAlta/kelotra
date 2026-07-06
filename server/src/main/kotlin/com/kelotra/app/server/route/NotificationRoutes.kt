package com.kelotra.app.server.route

import com.kelotra.app.server.auth.DevelopmentActorProvider
import com.kelotra.app.server.dto.ReadNotificationResponseDto
import com.kelotra.app.server.dto.toResponseDto
import com.kelotra.app.server.model.BackendUserRole
import com.kelotra.app.server.service.NotificationService
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.notificationRoutes(
    actorProvider: DevelopmentActorProvider,
    notificationService: NotificationService,
) {
    route("/api/v1/notifications") {
        get {
            val actor = actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN, BackendUserRole.MEMBER))
            val page = call.queryInt("page", defaultValue = 1, minValue = 1)
            val pageSize = call.queryInt("pageSize", defaultValue = 20, minValue = 1, maxValue = 100)
            call.respond(notificationService.list(actor, page, pageSize).toResponseDto { it.toResponseDto() })
        }

        post("/{id}/read") {
            val actor = actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN, BackendUserRole.MEMBER))
            val id = call.uuidPathParameter("id")
            notificationService.markRead(actor, id)
            call.respond(ReadNotificationResponseDto(read = true))
        }
    }
}

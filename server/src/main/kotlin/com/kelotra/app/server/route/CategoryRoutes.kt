package com.kelotra.app.server.route

import com.kelotra.app.server.auth.DevelopmentActorProvider
import com.kelotra.app.server.dto.CategoryRequestDto
import com.kelotra.app.server.dto.DeleteResponseDto
import com.kelotra.app.server.dto.toResponseDto
import com.kelotra.app.server.model.BackendUserRole
import com.kelotra.app.server.service.CategoryService
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import java.util.UUID

fun Route.categoryRoutes(
    actorProvider: DevelopmentActorProvider,
    categoryService: CategoryService,
) {
    route("/api/v1/categories") {
        get {
            actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN, BackendUserRole.MEMBER))
            call.respond(categoryService.list().map { it.toResponseDto() })
        }

        post {
            val actor = actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN))
            val request = call.receive<CategoryRequestDto>()
            val response = categoryService.create(actor, request).toResponseDto()
            call.respond(HttpStatusCode.Created, response)
        }

        put("/{id}") {
            val actor = actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN))
            val id = call.uuidPathParameter("id")
            val request = call.receive<CategoryRequestDto>()
            call.respond(categoryService.update(actor, id, request).toResponseDto())
        }

        delete("/{id}") {
            val actor = actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN))
            val id = call.uuidPathParameter("id")
            categoryService.delete(actor, id)
            call.respond(DeleteResponseDto(deleted = true))
        }
    }
}

internal fun io.ktor.server.application.ApplicationCall.uuidPathParameter(name: String): UUID {
    val value = parameters[name]
        ?: validationError(details = mapOf(name to "Parameter $name wajib diisi."))
    return runCatching { UUID.fromString(value) }.getOrNull()
        ?: validationError(details = mapOf(name to "Format UUID tidak valid."))
}

package com.kelotra.app.server.route

import com.kelotra.app.server.auth.DevelopmentActorProvider
import com.kelotra.app.server.dto.AssetRequestDto
import com.kelotra.app.server.dto.DeleteResponseDto
import com.kelotra.app.server.dto.toResponseDto
import com.kelotra.app.server.model.AssetQuery
import com.kelotra.app.server.model.BackendAssetAvailability
import com.kelotra.app.server.model.BackendAssetCondition
import com.kelotra.app.server.model.BackendUserRole
import com.kelotra.app.server.service.AssetService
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

fun Route.assetRoutes(
    actorProvider: DevelopmentActorProvider,
    assetService: AssetService,
) {
    route("/api/v1/assets") {
        get {
            actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN, BackendUserRole.MEMBER))
            val query = call.assetQuery()
            call.respond(assetService.list(query).toResponseDto { it.toResponseDto() })
        }

        get("/{id}") {
            actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN, BackendUserRole.MEMBER))
            val id = call.uuidPathParameter("id")
            call.respond(assetService.detail(id).toResponseDto())
        }

        post {
            val actor = actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN))
            val request = call.receive<AssetRequestDto>()
            val response = assetService.create(actor, request).toResponseDto()
            call.respond(HttpStatusCode.Created, response)
        }

        put("/{id}") {
            val actor = actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN))
            val id = call.uuidPathParameter("id")
            val request = call.receive<AssetRequestDto>()
            call.respond(assetService.update(actor, id, request).toResponseDto())
        }

        delete("/{id}") {
            val actor = actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN))
            val id = call.uuidPathParameter("id")
            assetService.delete(actor, id)
            call.respond(DeleteResponseDto(deleted = true))
        }
    }
}

private fun io.ktor.server.application.ApplicationCall.assetQuery(): AssetQuery {
    val page = queryInt("page", defaultValue = 1, minValue = 1)
    val pageSize = queryInt("pageSize", defaultValue = 20, minValue = 1, maxValue = 100)
    val categoryId = request.queryParameters["categoryId"]
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?.let { value ->
            runCatching { UUID.fromString(value) }.getOrNull()
                ?: validationError(details = mapOf("categoryId" to "Format kategori tidak valid."))
        }
    val condition = request.queryParameters["condition"]
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?.uppercase()
        ?.let { value ->
            runCatching { BackendAssetCondition.valueOf(value) }.getOrNull()
                ?: validationError(details = mapOf("condition" to "Kondisi harus GOOD, DAMAGED, atau LOST."))
        }
    val availability = request.queryParameters["availability"]
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?.uppercase()
        ?.let { value ->
            runCatching { BackendAssetAvailability.valueOf(value) }.getOrNull()
                ?: validationError(details = mapOf("availability" to "Availability harus ALL, AVAILABLE, atau UNAVAILABLE."))
        } ?: BackendAssetAvailability.ALL

    return AssetQuery(
        search = request.queryParameters["search"]?.trim()?.takeIf { it.isNotBlank() },
        categoryId = categoryId,
        condition = condition,
        availability = availability,
        page = page,
        pageSize = pageSize,
    )
}

private fun io.ktor.server.application.ApplicationCall.queryInt(
    name: String,
    defaultValue: Int,
    minValue: Int,
    maxValue: Int? = null,
): Int {
    val rawValue = request.queryParameters[name]?.trim()?.takeIf { it.isNotBlank() }
        ?: return defaultValue
    val parsed = rawValue.toIntOrNull()
        ?: validationError(details = mapOf(name to "Nilai harus berupa angka."))
    if (parsed < minValue) {
        validationError(details = mapOf(name to "Nilai minimal adalah $minValue."))
    }
    if (maxValue != null && parsed > maxValue) {
        validationError(details = mapOf(name to "Nilai maksimal adalah $maxValue."))
    }
    return parsed
}

package com.kelotra.app.server.route

import com.kelotra.app.server.auth.DevelopmentActorProvider
import com.kelotra.app.server.dto.toResponseDto
import com.kelotra.app.server.model.BackendAssetAvailability
import com.kelotra.app.server.model.BackendAssetCondition
import com.kelotra.app.server.model.BackendUserRole
import com.kelotra.app.server.model.InventoryReportQuery
import com.kelotra.app.server.service.ReportService
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import java.util.UUID

fun Route.reportRoutes(
    actorProvider: DevelopmentActorProvider,
    reportService: ReportService,
) {
    route("/api/v1/reports") {
        get("/dashboard") {
            actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN))
            call.respond(reportService.dashboard().toResponseDto())
        }

        get("/inventory") {
            actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN))
            call.respond(reportService.inventory(call.inventoryReportQuery()).toResponseDto())
        }
    }
}

private fun io.ktor.server.application.ApplicationCall.inventoryReportQuery(): InventoryReportQuery {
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

    return InventoryReportQuery(
        categoryId = categoryId,
        condition = condition,
        availability = availability,
    )
}

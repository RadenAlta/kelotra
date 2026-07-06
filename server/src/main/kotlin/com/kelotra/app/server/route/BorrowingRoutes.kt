package com.kelotra.app.server.route

import com.kelotra.app.server.auth.DevelopmentActorProvider
import com.kelotra.app.server.dto.BorrowingRequestDto
import com.kelotra.app.server.dto.RejectBorrowingRequestDto
import com.kelotra.app.server.dto.ReturnRequestCreateDto
import com.kelotra.app.server.dto.VerifyReturnRequestDto
import com.kelotra.app.server.dto.toResponseDto
import com.kelotra.app.server.model.BackendBorrowRequestStatus
import com.kelotra.app.server.model.BackendBorrowingStatus
import com.kelotra.app.server.model.BackendUserRole
import com.kelotra.app.server.model.BorrowingQuery
import com.kelotra.app.server.service.BorrowingService
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.borrowingRoutes(
    actorProvider: DevelopmentActorProvider,
    borrowingService: BorrowingService,
) {
    route("/api/v1/borrowings") {
        get {
            val actor = actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN))
            val query = call.borrowingQuery()
            call.respond(borrowingService.listAdmin(query).toResponseDto { it.toResponseDto() })
        }

        get("/me") {
            val actor = actorProvider.requireActor(call, setOf(BackendUserRole.MEMBER))
            val query = call.borrowingQuery()
            call.respond(borrowingService.listMine(actor, query).toResponseDto { it.toResponseDto() })
        }

        get("/{id}") {
            val actor = actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN, BackendUserRole.MEMBER))
            val id = call.uuidPathParameter("id")
            call.respond(borrowingService.detail(actor, id).toResponseDto())
        }

        post {
            val actor = actorProvider.requireActor(call, setOf(BackendUserRole.MEMBER))
            val request = call.receive<BorrowingRequestDto>()
            call.respond(HttpStatusCode.Created, borrowingService.create(actor, request).toResponseDto())
        }

        post("/{id}/approve") {
            val actor = actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN))
            val id = call.uuidPathParameter("id")
            call.respond(borrowingService.approve(actor, id).toResponseDto())
        }

        post("/{id}/reject") {
            val actor = actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN))
            val id = call.uuidPathParameter("id")
            val request = call.receive<RejectBorrowingRequestDto>()
            call.respond(borrowingService.reject(actor, id, request).toResponseDto())
        }

        post("/{id}/return-request") {
            val actor = actorProvider.requireActor(call, setOf(BackendUserRole.MEMBER))
            val id = call.uuidPathParameter("id")
            val request = call.receive<ReturnRequestCreateDto>()
            call.respond(HttpStatusCode.Created, borrowingService.requestReturn(actor, id, request).toResponseDto())
        }

        post("/{id}/verify-return") {
            val actor = actorProvider.requireActor(call, setOf(BackendUserRole.ADMIN))
            val id = call.uuidPathParameter("id")
            val request = call.receive<VerifyReturnRequestDto>()
            call.respond(borrowingService.verifyReturn(actor, id, request).toResponseDto())
        }
    }
}

private fun io.ktor.server.application.ApplicationCall.borrowingQuery(): BorrowingQuery =
    BorrowingQuery(
        search = request.queryParameters["search"]?.trim()?.takeIf { it.isNotBlank() },
        requestStatus = request.queryParameters["requestStatus"]
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.uppercase()
            ?.let { value ->
                runCatching { BackendBorrowRequestStatus.valueOf(value) }.getOrNull()
                    ?: validationError(details = mapOf("requestStatus" to "Status request tidak valid."))
            },
        borrowingStatus = request.queryParameters["borrowingStatus"]
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.uppercase()
            ?.let { value ->
                runCatching { BackendBorrowingStatus.valueOf(value) }.getOrNull()
                    ?: validationError(details = mapOf("borrowingStatus" to "Status peminjaman tidak valid."))
            },
        borrowerId = null,
        page = queryInt("page", defaultValue = 1, minValue = 1),
        pageSize = queryInt("pageSize", defaultValue = 20, minValue = 1, maxValue = 100),
    )

internal fun io.ktor.server.application.ApplicationCall.queryInt(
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

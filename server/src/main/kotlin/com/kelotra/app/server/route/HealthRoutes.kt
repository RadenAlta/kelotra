package com.kelotra.app.server.route

import io.ktor.http.ContentType
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get

fun Route.healthRoutes() {
    get("/health") {
        call.respondText(
            text = """{"status":"ok","service":"kelotra-server"}""",
            contentType = ContentType.Application.Json,
        )
    }
}

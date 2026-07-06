package com.kelotra.app

import com.kelotra.app.server.config.ServerConfig
import com.kelotra.app.server.config.ServerDependencies
import com.kelotra.app.server.config.configureServerPlugins
import com.kelotra.app.server.config.createProductionDependencies
import com.kelotra.app.server.route.assetRoutes
import com.kelotra.app.server.route.authRoutes
import com.kelotra.app.server.route.borrowingRoutes
import com.kelotra.app.server.route.categoryRoutes
import com.kelotra.app.server.route.healthRoutes
import com.kelotra.app.server.route.notificationRoutes
import com.kelotra.app.server.route.reportRoutes
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun main() {
    val config = ServerConfig.fromEnvironment()
    embeddedServer(Netty, port = config.port, host = config.host, module = Application::module)
        .start(wait = true)
}

fun Application.module() {
    val dependencies = createProductionDependencies()
    configureKelotraServer(dependencies)
}

fun Application.configureKelotraServer(dependencies: ServerDependencies) {
    configureServerPlugins(dependencies.config, dependencies.jwtService, dependencies.corsSettings)

    monitor.subscribe(ApplicationStopped) {
        dependencies.dataSource?.close()
    }

    routing {
        get("/") {
            call.respondText(sayHello("Ktor"))
        }
        healthRoutes(dependencies.databaseHealthChecker)
        authRoutes(dependencies.actorProvider, dependencies.authService)
        categoryRoutes(dependencies.actorProvider, dependencies.categoryService)
        assetRoutes(dependencies.actorProvider, dependencies.assetService)
        borrowingRoutes(dependencies.actorProvider, dependencies.borrowingService)
        notificationRoutes(dependencies.actorProvider, dependencies.notificationService)
        reportRoutes(dependencies.actorProvider, dependencies.reportService)
    }
}

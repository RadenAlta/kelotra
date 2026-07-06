package com.kelotra.app.server.config

import com.kelotra.app.server.auth.BCryptPasswordHasher
import com.kelotra.app.server.auth.DevelopmentActorProvider
import com.kelotra.app.server.auth.JwtService
import com.kelotra.app.server.database.DatabaseFactory
import com.kelotra.app.server.database.DatabaseHealthChecker
import com.kelotra.app.server.database.DatabaseReadinessChecker
import com.kelotra.app.server.database.DatabaseMigrator
import com.kelotra.app.server.database.DatabaseSettings
import com.kelotra.app.server.database.ExposedTransactionRunner
import com.kelotra.app.server.repository.PostgresActivityLogRepository
import com.kelotra.app.server.repository.PostgresAssetRepository
import com.kelotra.app.server.repository.PostgresBorrowingRepository
import com.kelotra.app.server.repository.PostgresCategoryRepository
import com.kelotra.app.server.repository.PostgresNotificationRepository
import com.kelotra.app.server.repository.PostgresReportRepository
import com.kelotra.app.server.repository.PostgresUserRepository
import com.kelotra.app.server.service.ActivityLogService
import com.kelotra.app.server.service.AuthService
import com.kelotra.app.server.service.AssetService
import com.kelotra.app.server.service.BorrowingService
import com.kelotra.app.server.service.CategoryService
import com.kelotra.app.server.service.NotificationService
import com.kelotra.app.server.service.OverdueService
import com.kelotra.app.server.service.ReportService
import com.zaxxer.hikari.HikariDataSource
import io.ktor.server.application.Application

data class ServerDependencies(
    val config: ServerConfig,
    val corsSettings: CorsSettings,
    val dataSource: HikariDataSource?,
    val databaseHealthChecker: DatabaseReadinessChecker?,
    val jwtService: JwtService,
    val actorProvider: DevelopmentActorProvider,
    val authService: AuthService,
    val categoryService: CategoryService,
    val assetService: AssetService,
    val borrowingService: BorrowingService,
    val notificationService: NotificationService,
    val reportService: ReportService,
)

fun Application.createProductionDependencies(): ServerDependencies {
    val config = ServerConfig.fromEnvironment()
    val corsSettings = CorsSettings.fromEnvironment(config)
    val jwtService = JwtService(JwtSettings.fromEnvironment(config))
    val databaseSettings = DatabaseSettings.fromEnvironment()
    val dataSource = DatabaseFactory.createDataSource(databaseSettings)

    DatabaseMigrator(dataSource, databaseSettings).migrate()
    val database = DatabaseFactory.connect(dataSource)
    val transactionRunner = ExposedTransactionRunner(database)

    val userRepository = PostgresUserRepository()
    val categoryRepository = PostgresCategoryRepository()
    val assetRepository = PostgresAssetRepository()
    val borrowingRepository = PostgresBorrowingRepository()
    val notificationRepository = PostgresNotificationRepository()
    val reportRepository = PostgresReportRepository()
    val activityLogRepository = PostgresActivityLogRepository()
    val activityLogService = ActivityLogService(activityLogRepository)
    val authService = AuthService(
        transactionRunner = transactionRunner,
        userRepository = userRepository,
        passwordHasher = BCryptPasswordHasher(),
        jwtService = jwtService,
        activityLogService = activityLogService,
    )
    val notificationService = NotificationService(transactionRunner, notificationRepository, userRepository)
    val overdueService = OverdueService(borrowingRepository)
    val reportService = ReportService(
        transactionRunner = transactionRunner,
        reportRepository = reportRepository,
        activityLogRepository = activityLogRepository,
        overdueService = overdueService,
    )

    return ServerDependencies(
        config = config,
        corsSettings = corsSettings,
        dataSource = dataSource,
        databaseHealthChecker = DatabaseHealthChecker(dataSource),
        jwtService = jwtService,
        actorProvider = DevelopmentActorProvider(config, transactionRunner, userRepository, jwtService),
        authService = authService,
        categoryService = CategoryService(transactionRunner, categoryRepository, activityLogService),
        assetService = AssetService(transactionRunner, assetRepository, categoryRepository, activityLogService),
        borrowingService = BorrowingService(
            transactionRunner = transactionRunner,
            borrowingRepository = borrowingRepository,
            assetRepository = assetRepository,
            userRepository = userRepository,
            notificationService = notificationService,
            activityLogService = activityLogService,
            overdueService = overdueService,
        ),
        notificationService = notificationService,
        reportService = reportService,
    )
}

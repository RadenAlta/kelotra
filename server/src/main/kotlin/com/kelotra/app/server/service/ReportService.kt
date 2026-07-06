package com.kelotra.app.server.service

import com.kelotra.app.server.model.DashboardReportRecord
import com.kelotra.app.server.model.InventoryReportQuery
import com.kelotra.app.server.model.InventoryReportRecord
import com.kelotra.app.server.repository.ActivityLogRepository
import com.kelotra.app.server.repository.ReportRepository
import com.kelotra.app.server.repository.TransactionRunner

class ReportService(
    private val transactionRunner: TransactionRunner,
    private val reportRepository: ReportRepository,
    private val activityLogRepository: ActivityLogRepository,
    private val overdueService: OverdueService,
) {
    suspend fun dashboard(): DashboardReportRecord =
        transactionRunner.run {
            overdueService.refreshOverdue()
            DashboardReportRecord(
                totalAssets = reportRepository.totalAssetQuantity(),
                availableAssets = reportRepository.availableAssetQuantity(),
                borrowedAssets = reportRepository.borrowedAssetQuantity(),
                damagedAssets = reportRepository.damagedAssetQuantity(),
                lostAssets = reportRepository.lostAssetQuantity(),
                pendingBorrowings = reportRepository.pendingBorrowingCount(),
                activeBorrowings = reportRepository.activeBorrowingCount(),
                pendingReturns = reportRepository.pendingReturnCount(),
                overdueBorrowings = reportRepository.overdueBorrowingCount(),
                totalCategories = reportRepository.activeCategoryCount(),
                recentActivities = activityLogRepository.findRecent(limit = 10),
                assetsByCategory = reportRepository.assetsByCategory(),
            )
        }

    suspend fun inventory(query: InventoryReportQuery): InventoryReportRecord =
        transactionRunner.run {
            val items = reportRepository.assetsByCategory(query)
            InventoryReportRecord(
                items = items,
                summary = reportRepository.inventorySummary(query),
            )
        }
}

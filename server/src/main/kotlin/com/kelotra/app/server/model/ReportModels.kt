package com.kelotra.app.server.model

import java.util.UUID

data class DashboardReportRecord(
    val totalAssets: Int,
    val availableAssets: Int,
    val borrowedAssets: Int,
    val damagedAssets: Int,
    val lostAssets: Int,
    val pendingBorrowings: Int,
    val activeBorrowings: Int,
    val pendingReturns: Int,
    val overdueBorrowings: Int,
    val totalCategories: Int,
    val recentActivities: List<ActivityLogRecord>,
    val assetsByCategory: List<AssetsByCategoryRecord>,
)

data class ActivityLogRecord(
    val id: UUID,
    val type: BackendActivityType,
    val description: String,
    val actorName: String,
    val relatedAssetId: UUID?,
    val relatedBorrowingId: UUID?,
    val createdAt: String,
)

data class AssetsByCategoryRecord(
    val categoryId: UUID,
    val categoryName: String,
    val assetCount: Int,
    val totalQuantity: Int,
    val availableQuantity: Int,
    val borrowedQuantity: Int,
    val damagedQuantity: Int,
    val lostQuantity: Int,
)

data class InventoryReportRecord(
    val items: List<AssetsByCategoryRecord>,
    val summary: InventorySummaryRecord,
)

data class InventorySummaryRecord(
    val totalCategories: Int,
    val totalAssets: Int,
    val totalQuantity: Int,
    val availableQuantity: Int,
    val borrowedQuantity: Int,
    val damagedQuantity: Int,
    val lostQuantity: Int,
)

data class InventoryReportQuery(
    val categoryId: UUID?,
    val condition: BackendAssetCondition?,
    val availability: BackendAssetAvailability,
)

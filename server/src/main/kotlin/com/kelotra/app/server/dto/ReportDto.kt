package com.kelotra.app.server.dto

data class DashboardReportResponseDto(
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
    val recentActivities: List<ActivityLogResponseDto>,
    val assetsByCategory: List<AssetsByCategoryResponseDto>,
)

data class ActivityLogResponseDto(
    val id: String,
    val type: String,
    val description: String,
    val actorName: String,
    val relatedAssetId: String?,
    val relatedBorrowingId: String?,
    val createdAt: String,
)

data class AssetsByCategoryResponseDto(
    val categoryId: String,
    val categoryName: String,
    val totalQuantity: Int,
    val availableQuantity: Int,
    val borrowedQuantity: Int,
    val damagedQuantity: Int,
    val lostQuantity: Int,
)

data class InventoryReportResponseDto(
    val items: List<InventoryCategoryResponseDto>,
    val summary: InventorySummaryResponseDto,
)

data class InventoryCategoryResponseDto(
    val categoryId: String,
    val categoryName: String,
    val assetCount: Int,
    val totalQuantity: Int,
    val availableQuantity: Int,
    val borrowedQuantity: Int,
    val damagedQuantity: Int,
    val lostQuantity: Int,
)

data class InventorySummaryResponseDto(
    val totalCategories: Int,
    val totalAssets: Int,
    val totalQuantity: Int,
    val availableQuantity: Int,
    val borrowedQuantity: Int,
    val damagedQuantity: Int,
    val lostQuantity: Int,
)

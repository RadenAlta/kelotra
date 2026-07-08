package com.kelotra.app.data.remote.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal val apiJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

@Serializable
data class LoginRequestDto(
    val email: String? = null,
    val password: String? = null,
) {
    override fun toString(): String =
        "LoginRequestDto(email=$email, password=<redacted>)"
}

@Serializable
data class LoginResponseDto(
    val token: String,
    val tokenType: String,
    val expiresInMinutes: Long,
    val user: LoginUserResponseDto,
)

@Serializable
data class LoginUserResponseDto(
    val id: String,
    val name: String,
    val email: String,
    val role: String,
    val unit: String,
)

@Serializable
data class CurrentUserResponseDto(
    val id: String,
    val name: String,
    val email: String,
    val role: String,
    val unit: String,
    val contact: String = "",
)

@Serializable
data class CategoryResponseDto(
    val id: String,
    val name: String,
    val description: String,
    val iconName: String,
    val assetCount: Int = 0,
    val createdAt: String,
    val updatedAt: String = createdAt,
)

@Serializable
data class CreateCategoryRequestDto(
    val name: String? = null,
    val description: String? = null,
    val iconName: String? = null,
)

@Serializable
data class UpdateCategoryRequestDto(
    val name: String? = null,
    val description: String? = null,
    val iconName: String? = null,
)

@Serializable
data class AssetResponseDto(
    val id: String,
    val name: String,
    val assetCode: String,
    val categoryId: String,
    val categoryName: String,
    val totalQuantity: Int,
    val availableQuantity: Int,
    val condition: String,
    val location: String,
    val description: String,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class CreateAssetRequestDto(
    val name: String? = null,
    val assetCode: String? = null,
    val categoryId: String? = null,
    val totalQuantity: Int? = null,
    val availableQuantity: Int? = null,
    val condition: String? = null,
    val location: String? = null,
    val description: String? = null,
)

@Serializable
data class UpdateAssetRequestDto(
    val name: String? = null,
    val assetCode: String? = null,
    val categoryId: String? = null,
    val totalQuantity: Int? = null,
    val availableQuantity: Int? = null,
    val condition: String? = null,
    val location: String? = null,
    val description: String? = null,
)

@Serializable
data class PaginationResponseDto(
    val page: Int,
    val pageSize: Int,
    val totalItems: Int,
    val totalPages: Int,
)

@Serializable
data class PagedResponseDto<T>(
    val items: List<T>,
    val pagination: PaginationResponseDto,
)

@Serializable
data class BorrowingRequestDto(
    val assetId: String? = null,
    val borrowerContact: String? = null,
    val eventName: String? = null,
    val quantity: Int? = null,
    val borrowDate: String? = null,
    val dueDate: String? = null,
    val notes: String? = null,
)

@Serializable
data class RejectBorrowingRequestDto(
    val reason: String? = null,
)

@Serializable
data class ReturnRequestDto(
    val returnDate: String? = null,
    val returnedQuantity: Int? = null,
    val returnCondition: String? = null,
    val notes: String? = null,
)

@Serializable
data class VerifyReturnRequestDto(
    val acceptedQuantity: Int? = null,
    val finalCondition: String? = null,
    val notes: String? = null,
)

@Serializable
data class BorrowingResponseDto(
    val id: String,
    val assetId: String,
    val assetName: String,
    val assetCode: String,
    val borrowerId: String,
    val borrowerName: String,
    val borrowerContact: String,
    val eventName: String,
    val quantity: Int,
    val borrowDate: String,
    val dueDate: String,
    val requestStatus: String,
    val borrowingStatus: String? = null,
    val notes: String,
    val rejectionReason: String? = null,
    val approvedBy: String? = null,
    val approvedAt: String? = null,
    val rejectedBy: String? = null,
    val rejectedAt: String? = null,
    val createdAt: String,
    val updatedAt: String,
    val returnRequest: ReturnRequestResponseDto? = null,
)

@Serializable
data class ReturnRequestResponseDto(
    val id: String,
    val borrowingId: String,
    val requestedBy: String,
    val returnDate: String,
    val returnedQuantity: Int,
    val returnCondition: String,
    val notes: String,
    val status: String,
    val verifiedBy: String? = null,
    val verifiedAt: String? = null,
    val acceptedQuantity: Int? = null,
    val finalCondition: String? = null,
    val verificationNotes: String? = null,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class NotificationResponseDto(
    val id: String,
    val title: String,
    val message: String,
    val type: String,
    val relatedAssetId: String? = null,
    val relatedBorrowingId: String? = null,
    val readAt: String? = null,
    val createdAt: String,
)

@Serializable
data class ReadNotificationResponseDto(
    val read: Boolean,
)

@Serializable
data class DashboardReportDto(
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
    val recentActivities: List<ActivityLogDto>,
    val assetsByCategory: List<AssetsByCategoryDto>,
)

@Serializable
data class ActivityLogDto(
    val id: String,
    val type: String,
    val description: String,
    val actorName: String,
    val relatedAssetId: String? = null,
    val relatedBorrowingId: String? = null,
    val createdAt: String,
)

@Serializable
data class AssetsByCategoryDto(
    val categoryId: String,
    val categoryName: String,
    val totalQuantity: Int,
    val availableQuantity: Int,
    val borrowedQuantity: Int,
    val damagedQuantity: Int,
    val lostQuantity: Int,
)

@Serializable
data class InventoryReportDto(
    val items: List<InventoryCategoryDto>,
    val summary: InventorySummaryDto,
)

@Serializable
data class InventoryCategoryDto(
    val categoryId: String,
    val categoryName: String,
    val assetCount: Int,
    val totalQuantity: Int,
    val availableQuantity: Int,
    val borrowedQuantity: Int,
    val damagedQuantity: Int,
    val lostQuantity: Int,
)

@Serializable
data class InventorySummaryDto(
    val totalCategories: Int,
    val totalAssets: Int,
    val totalQuantity: Int,
    val availableQuantity: Int,
    val borrowedQuantity: Int,
    val damagedQuantity: Int,
    val lostQuantity: Int,
)

@Serializable
data class ApiErrorResponseDto(
    val error: ApiErrorBodyDto,
)

@Serializable
data class ApiErrorBodyDto(
    val code: String,
    val message: String,
    val details: Map<String, String> = emptyMap(),
)

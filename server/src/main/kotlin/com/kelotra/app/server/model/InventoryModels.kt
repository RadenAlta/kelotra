package com.kelotra.app.server.model

import java.util.UUID

data class UserRecord(
    val id: UUID,
    val name: String,
    val email: String,
    val role: BackendUserRole,
    val unit: String,
    val contact: String,
)

data class UserCredentialsRecord(
    val user: UserRecord,
    val passwordHash: String?,
)

data class CategoryRecord(
    val id: UUID,
    val name: String,
    val description: String,
    val iconName: String,
    val createdAt: String,
    val updatedAt: String,
    val assetCount: Int,
)

data class CategoryInput(
    val name: String,
    val description: String,
    val iconName: String,
)

data class AssetRecord(
    val id: UUID,
    val name: String,
    val assetCode: String,
    val categoryId: UUID,
    val categoryName: String,
    val totalQuantity: Int,
    val availableQuantity: Int,
    val condition: BackendAssetCondition,
    val location: String,
    val description: String,
    val createdAt: String,
    val updatedAt: String,
)

data class AssetInput(
    val name: String,
    val assetCode: String,
    val categoryId: UUID,
    val totalQuantity: Int,
    val availableQuantity: Int,
    val condition: BackendAssetCondition,
    val location: String,
    val description: String,
)

data class AssetQuery(
    val search: String?,
    val categoryId: UUID?,
    val condition: BackendAssetCondition?,
    val availability: BackendAssetAvailability,
    val page: Int,
    val pageSize: Int,
)

data class PagedResult<T>(
    val items: List<T>,
    val page: Int,
    val pageSize: Int,
    val totalItems: Int,
)

package com.kelotra.app.server.dto

data class AssetRequestDto(
    val name: String? = null,
    val assetCode: String? = null,
    val categoryId: String? = null,
    val totalQuantity: Int? = null,
    val availableQuantity: Int? = null,
    val condition: String? = null,
    val location: String? = null,
    val description: String? = null,
)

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

data class PaginationResponseDto(
    val page: Int,
    val pageSize: Int,
    val totalItems: Int,
    val totalPages: Int,
)

data class PagedResponseDto<T>(
    val items: List<T>,
    val pagination: PaginationResponseDto,
)

data class DeleteResponseDto(
    val deleted: Boolean,
)

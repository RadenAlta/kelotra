package com.kelotra.app.server.dto

import com.kelotra.app.server.model.AssetRecord
import com.kelotra.app.server.model.CategoryRecord
import com.kelotra.app.server.model.PagedResult

fun CategoryRecord.toResponseDto(): CategoryResponseDto =
    CategoryResponseDto(
        id = id.toString(),
        name = name,
        description = description,
        iconName = iconName,
        assetCount = assetCount,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun AssetRecord.toResponseDto(): AssetResponseDto =
    AssetResponseDto(
        id = id.toString(),
        name = name,
        assetCode = assetCode,
        categoryId = categoryId.toString(),
        categoryName = categoryName,
        totalQuantity = totalQuantity,
        availableQuantity = availableQuantity,
        condition = condition.name,
        location = location,
        description = description,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun <T, R> PagedResult<T>.toResponseDto(mapper: (T) -> R): PagedResponseDto<R> {
    val totalPages = if (totalItems == 0) 0 else ((totalItems + pageSize - 1) / pageSize)
    return PagedResponseDto(
        items = items.map(mapper),
        pagination = PaginationResponseDto(
            page = page,
            pageSize = pageSize,
            totalItems = totalItems,
            totalPages = totalPages,
        ),
    )
}

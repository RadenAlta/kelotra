package com.kelotra.app.server.dto

import com.kelotra.app.server.model.AssetRecord
import com.kelotra.app.server.model.ActivityLogRecord
import com.kelotra.app.server.model.AssetsByCategoryRecord
import com.kelotra.app.server.model.BorrowingRecord
import com.kelotra.app.server.model.CategoryRecord
import com.kelotra.app.server.model.DashboardReportRecord
import com.kelotra.app.server.model.InventoryReportRecord
import com.kelotra.app.server.model.InventorySummaryRecord
import com.kelotra.app.server.model.NotificationRecord
import com.kelotra.app.server.model.PagedResult
import com.kelotra.app.server.model.ReturnRequestRecord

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

fun BorrowingRecord.toResponseDto(): BorrowingResponseDto =
    BorrowingResponseDto(
        id = id.toString(),
        assetId = assetId.toString(),
        assetName = assetName,
        assetCode = assetCode,
        borrowerId = borrowerId.toString(),
        borrowerName = borrowerName,
        borrowerContact = borrowerContact,
        eventName = eventName,
        quantity = quantity,
        borrowDate = borrowDate.toString(),
        dueDate = dueDate.toString(),
        requestStatus = requestStatus.name,
        borrowingStatus = borrowingStatus?.name,
        notes = notes,
        rejectionReason = rejectionReason,
        approvedBy = approvedBy?.toString(),
        approvedAt = approvedAt,
        rejectedBy = rejectedBy?.toString(),
        rejectedAt = rejectedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
        returnRequest = returnRequest?.toResponseDto(),
    )

fun ReturnRequestRecord.toResponseDto(): ReturnRequestResponseDto =
    ReturnRequestResponseDto(
        id = id.toString(),
        borrowingId = borrowingId.toString(),
        requestedBy = requestedBy.toString(),
        returnDate = returnDate.toString(),
        returnedQuantity = returnedQuantity,
        returnCondition = returnCondition.name,
        notes = notes,
        status = status.name,
        verifiedBy = verifiedBy?.toString(),
        verifiedAt = verifiedAt,
        acceptedQuantity = acceptedQuantity,
        finalCondition = finalCondition?.name,
        verificationNotes = verificationNotes,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

fun NotificationRecord.toResponseDto(): NotificationResponseDto =
    NotificationResponseDto(
        id = id.toString(),
        title = title,
        message = message,
        type = type.name,
        relatedAssetId = relatedAssetId?.toString(),
        relatedBorrowingId = relatedBorrowingId?.toString(),
        readAt = readAt,
        createdAt = createdAt,
    )

fun DashboardReportRecord.toResponseDto(): DashboardReportResponseDto =
    DashboardReportResponseDto(
        totalAssets = totalAssets,
        availableAssets = availableAssets,
        borrowedAssets = borrowedAssets,
        damagedAssets = damagedAssets,
        lostAssets = lostAssets,
        pendingBorrowings = pendingBorrowings,
        activeBorrowings = activeBorrowings,
        pendingReturns = pendingReturns,
        overdueBorrowings = overdueBorrowings,
        totalCategories = totalCategories,
        recentActivities = recentActivities.map { it.toResponseDto() },
        assetsByCategory = assetsByCategory.map { it.toAssetsByCategoryResponseDto() },
    )

fun ActivityLogRecord.toResponseDto(): ActivityLogResponseDto =
    ActivityLogResponseDto(
        id = id.toString(),
        type = type.name,
        description = description,
        actorName = actorName,
        relatedAssetId = relatedAssetId?.toString(),
        relatedBorrowingId = relatedBorrowingId?.toString(),
        createdAt = createdAt,
    )

fun AssetsByCategoryRecord.toAssetsByCategoryResponseDto(): AssetsByCategoryResponseDto =
    AssetsByCategoryResponseDto(
        categoryId = categoryId.toString(),
        categoryName = categoryName,
        totalQuantity = totalQuantity,
        availableQuantity = availableQuantity,
        borrowedQuantity = borrowedQuantity,
        damagedQuantity = damagedQuantity,
        lostQuantity = lostQuantity,
    )

fun InventoryReportRecord.toResponseDto(): InventoryReportResponseDto =
    InventoryReportResponseDto(
        items = items.map { it.toInventoryCategoryResponseDto() },
        summary = summary.toResponseDto(),
    )

fun AssetsByCategoryRecord.toInventoryCategoryResponseDto(): InventoryCategoryResponseDto =
    InventoryCategoryResponseDto(
        categoryId = categoryId.toString(),
        categoryName = categoryName,
        assetCount = assetCount,
        totalQuantity = totalQuantity,
        availableQuantity = availableQuantity,
        borrowedQuantity = borrowedQuantity,
        damagedQuantity = damagedQuantity,
        lostQuantity = lostQuantity,
    )

fun InventorySummaryRecord.toResponseDto(): InventorySummaryResponseDto =
    InventorySummaryResponseDto(
        totalCategories = totalCategories,
        totalAssets = totalAssets,
        totalQuantity = totalQuantity,
        availableQuantity = availableQuantity,
        borrowedQuantity = borrowedQuantity,
        damagedQuantity = damagedQuantity,
        lostQuantity = lostQuantity,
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

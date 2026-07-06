package com.kelotra.app.server.model

import java.time.LocalDate
import java.util.UUID

data class BorrowingRecord(
    val id: UUID,
    val assetId: UUID,
    val assetName: String,
    val assetCode: String,
    val borrowerId: UUID,
    val borrowerName: String,
    val borrowerContact: String,
    val eventName: String,
    val quantity: Int,
    val borrowDate: LocalDate,
    val dueDate: LocalDate,
    val requestStatus: BackendBorrowRequestStatus,
    val borrowingStatus: BackendBorrowingStatus?,
    val notes: String,
    val rejectionReason: String?,
    val approvedBy: UUID?,
    val approvedAt: String?,
    val rejectedBy: UUID?,
    val rejectedAt: String?,
    val createdAt: String,
    val updatedAt: String,
    val returnRequest: ReturnRequestRecord? = null,
)

data class ReturnRequestRecord(
    val id: UUID,
    val borrowingId: UUID,
    val requestedBy: UUID,
    val returnDate: LocalDate,
    val returnedQuantity: Int,
    val returnCondition: BackendAssetCondition,
    val notes: String,
    val status: BackendReturnRequestStatus,
    val verifiedBy: UUID?,
    val verifiedAt: String?,
    val acceptedQuantity: Int?,
    val finalCondition: BackendAssetCondition?,
    val verificationNotes: String?,
    val createdAt: String,
    val updatedAt: String,
)

data class BorrowingInput(
    val assetId: UUID,
    val borrowerContact: String,
    val eventName: String,
    val quantity: Int,
    val borrowDate: LocalDate,
    val dueDate: LocalDate,
    val notes: String,
)

data class ReturnRequestInput(
    val returnDate: LocalDate,
    val returnedQuantity: Int,
    val returnCondition: BackendAssetCondition,
    val notes: String,
)

data class VerifyReturnInput(
    val acceptedQuantity: Int,
    val finalCondition: BackendAssetCondition,
    val notes: String,
)

data class BorrowingQuery(
    val search: String?,
    val requestStatus: BackendBorrowRequestStatus?,
    val borrowingStatus: BackendBorrowingStatus?,
    val borrowerId: UUID?,
    val page: Int,
    val pageSize: Int,
)

data class AssetInventoryRecord(
    val id: UUID,
    val name: String,
    val assetCode: String,
    val totalQuantity: Int,
    val availableQuantity: Int,
    val condition: BackendAssetCondition,
)

data class NotificationRecord(
    val id: UUID,
    val userId: UUID,
    val type: BackendNotificationType,
    val title: String,
    val message: String,
    val relatedAssetId: UUID?,
    val relatedBorrowingId: UUID?,
    val readAt: String?,
    val createdAt: String,
)

data class NotificationInput(
    val userId: UUID,
    val type: BackendNotificationType,
    val title: String,
    val message: String,
    val relatedAssetId: UUID? = null,
    val relatedBorrowingId: UUID? = null,
)

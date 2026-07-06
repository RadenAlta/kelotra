package com.kelotra.app.server.dto

data class BorrowingRequestDto(
    val assetId: String? = null,
    val borrowerContact: String? = null,
    val eventName: String? = null,
    val quantity: Int? = null,
    val borrowDate: String? = null,
    val dueDate: String? = null,
    val notes: String? = null,
)

data class RejectBorrowingRequestDto(
    val reason: String? = null,
)

data class ReturnRequestCreateDto(
    val returnDate: String? = null,
    val returnedQuantity: Int? = null,
    val returnCondition: String? = null,
    val notes: String? = null,
)

data class VerifyReturnRequestDto(
    val acceptedQuantity: Int? = null,
    val finalCondition: String? = null,
    val notes: String? = null,
)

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
    val borrowingStatus: String?,
    val notes: String,
    val rejectionReason: String?,
    val approvedBy: String?,
    val approvedAt: String?,
    val rejectedBy: String?,
    val rejectedAt: String?,
    val createdAt: String,
    val updatedAt: String,
    val returnRequest: ReturnRequestResponseDto?,
)

data class ReturnRequestResponseDto(
    val id: String,
    val borrowingId: String,
    val requestedBy: String,
    val returnDate: String,
    val returnedQuantity: Int,
    val returnCondition: String,
    val notes: String,
    val status: String,
    val verifiedBy: String?,
    val verifiedAt: String?,
    val acceptedQuantity: Int?,
    val finalCondition: String?,
    val verificationNotes: String?,
    val createdAt: String,
    val updatedAt: String,
)

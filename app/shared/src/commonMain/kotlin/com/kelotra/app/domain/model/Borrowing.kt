package com.kelotra.app.domain.model

data class Borrowing(
    val id: String,
    val assetId: String,
    val assetName: String,
    val borrowerId: String,
    val borrowerName: String,
    val borrowerContact: String,
    val eventName: String,
    val quantity: Int,
    val borrowDate: String,
    val dueDate: String,
    val returnDate: String?,
    val requestStatus: BorrowRequestStatus,
    val borrowingStatus: BorrowingStatus,
    val returnCondition: AssetCondition?,
    val notes: String,
    val rejectionReason: String?,
)

enum class BorrowRequestStatus(val label: String) {
    PENDING("Menunggu Persetujuan"),
    APPROVED("Disetujui"),
    REJECTED("Ditolak"),
}

enum class BorrowingStatus(val label: String) {
    BORROWED("Dipinjam"),
    RETURN_REQUESTED("Menunggu Verifikasi Pengembalian"),
    RETURNED("Dikembalikan"),
    OVERDUE("Terlambat"),
}

data class BorrowingRequestFormData(
    val borrowerId: String,
    val borrowerName: String,
    val borrowerContact: String,
    val eventName: String,
    val assetId: String,
    val quantity: Int?,
    val borrowDate: String,
    val dueDate: String,
    val notes: String,
)

data class ReturnRequestFormData(
    val returnDate: String,
    val returnedQuantity: Int?,
    val returnCondition: AssetCondition,
    val notes: String,
)

data class ReturnVerificationFormData(
    val acceptedQuantity: Int?,
    val returnCondition: AssetCondition,
    val notes: String,
)

data class MemberNotification(
    val id: String,
    val title: String,
    val description: String,
    val timestamp: String,
)

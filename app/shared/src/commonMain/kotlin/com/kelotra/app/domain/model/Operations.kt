package com.kelotra.app.domain.model

data class InventoryActivity(
    val id: String,
    val title: String,
    val description: String,
    val timestamp: String,
    val type: ActivityType,
)

enum class ActivityType(val label: String) {
    ASSET_CREATED("Aset baru"),
    ASSET_DELETED("Aset dihapus"),
    BORROWED("Peminjaman"),
    BORROW_APPROVED("Peminjaman disetujui"),
    BORROW_REJECTED("Peminjaman ditolak"),
    RETURNED("Pengembalian"),
    RETURN_VERIFIED("Pengembalian diverifikasi"),
    MAINTENANCE("Perawatan"),
    UPDATED("Pembaruan"),
    ASSET_FLAGGED("Aset ditandai"),
}

data class LoanRecord(
    val id: String,
    val assetName: String,
    val borrowerName: String,
    val unit: String,
    val borrowedAt: String,
    val dueAt: String,
    val status: LoanStatus,
)

enum class LoanStatus(val label: String) {
    ACTIVE("Berjalan"),
    DUE_SOON("Segera jatuh tempo"),
    OVERDUE("Terlambat"),
    COMPLETED("Selesai"),
}

data class ReturnRecord(
    val id: String,
    val assetName: String,
    val borrowerName: String,
    val returnedAt: String,
    val condition: AssetCondition,
    val note: String,
)

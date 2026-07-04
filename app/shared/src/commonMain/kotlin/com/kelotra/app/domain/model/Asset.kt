package com.kelotra.app.domain.model

data class Asset(
    val id: String,
    val code: String,
    val name: String,
    val category: AssetCategory,
    val location: String,
    val custodian: String,
    val status: AssetStatus,
    val condition: AssetCondition,
)

data class AssetCategory(
    val id: String,
    val name: String,
    val description: String,
)

enum class AssetStatus(val label: String) {
    AVAILABLE("Tersedia"),
    BORROWED("Dipinjam"),
    MAINTENANCE("Perawatan"),
    DAMAGED("Rusak"),
}

enum class AssetCondition(val label: String) {
    GOOD("Baik"),
    MINOR_DAMAGE("Kerusakan ringan"),
    DAMAGED("Rusak"),
}

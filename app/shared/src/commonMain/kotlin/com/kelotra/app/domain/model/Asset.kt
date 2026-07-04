package com.kelotra.app.domain.model

data class Asset(
    val id: String,
    val name: String,
    val assetCode: String,
    val categoryId: String,
    val categoryName: String,
    val quantity: Int,
    val availableQuantity: Int,
    val condition: AssetCondition,
    val location: String,
    val description: String,
    val createdAt: String,
    val updatedAt: String,
)

data class Category(
    val id: String,
    val name: String,
    val description: String,
    val iconName: String,
    val createdAt: String,
)

typealias AssetCategory = Category

enum class AssetCondition(val label: String) {
    GOOD("Baik"),
    DAMAGED("Rusak"),
    LOST("Hilang"),
}

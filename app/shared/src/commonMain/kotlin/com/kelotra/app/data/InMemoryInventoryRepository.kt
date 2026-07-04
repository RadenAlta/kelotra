package com.kelotra.app.data

import com.kelotra.app.domain.model.Asset
import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.Category
import com.kelotra.app.domain.validation.AssetFormData
import com.kelotra.app.domain.validation.AssetFormValidator
import com.kelotra.app.domain.validation.CategoryFormData
import com.kelotra.app.domain.validation.CategoryFormValidator

sealed class RepositoryResult<out T> {
    data class Success<T>(val data: T) : RepositoryResult<T>()
    data class Error(val message: String) : RepositoryResult<Nothing>()
}

class InMemoryInventoryRepository(
    initialAssets: List<Asset> = defaultAssets,
    initialCategories: List<Category> = defaultCategories,
    private val now: () -> String = { "5 Juli 2026" },
) {
    private val assets = initialAssets.toMutableList()
    private val categories = initialCategories.toMutableList()
    private var nextAssetIndex = initialAssets.size + 1
    private var nextCategoryIndex = initialCategories.size + 1

    fun getAssets(): List<Asset> = assets.toList()

    fun getCategories(): List<Category> = categories.toList()

    fun findAssetById(id: String): Asset? =
        assets.firstOrNull { it.id == id }

    fun countAssetsInCategory(categoryId: String): Int =
        assets.count { it.categoryId == categoryId }

    fun createAsset(form: AssetFormData): RepositoryResult<Asset> {
        val preparedForm = form.withResolvedCategoryName()
        val validation = AssetFormValidator.validate(preparedForm)
        if (!validation.isValid) {
            return RepositoryResult.Error("Form aset belum valid.")
        }

        if (assets.any { it.assetCode.equals(preparedForm.assetCode.trim(), ignoreCase = true) }) {
            return RepositoryResult.Error("Kode aset sudah digunakan.")
        }

        val timestamp = now()
        val asset = Asset(
            id = nextAssetId(),
            name = preparedForm.name.trim(),
            assetCode = preparedForm.assetCode.trim(),
            categoryId = preparedForm.categoryId,
            categoryName = preparedForm.categoryName.trim(),
            quantity = preparedForm.quantity ?: 0,
            availableQuantity = preparedForm.availableQuantity ?: 0,
            condition = preparedForm.condition,
            location = preparedForm.location.trim(),
            description = preparedForm.description.trim(),
            createdAt = timestamp,
            updatedAt = timestamp,
        )

        assets.add(asset)
        return RepositoryResult.Success(asset)
    }

    fun updateAsset(assetId: String, form: AssetFormData): RepositoryResult<Asset> {
        val index = assets.indexOfFirst { it.id == assetId }
        if (index == -1) {
            return RepositoryResult.Error("Aset tidak ditemukan.")
        }

        val preparedForm = form.withResolvedCategoryName()
        val validation = AssetFormValidator.validate(preparedForm)
        if (!validation.isValid) {
            return RepositoryResult.Error("Form aset belum valid.")
        }

        if (assets.any { it.id != assetId && it.assetCode.equals(preparedForm.assetCode.trim(), ignoreCase = true) }) {
            return RepositoryResult.Error("Kode aset sudah digunakan.")
        }

        val previous = assets[index]
        val updated = previous.copy(
            name = preparedForm.name.trim(),
            assetCode = preparedForm.assetCode.trim(),
            categoryId = preparedForm.categoryId,
            categoryName = preparedForm.categoryName.trim(),
            quantity = preparedForm.quantity ?: previous.quantity,
            availableQuantity = preparedForm.availableQuantity ?: previous.availableQuantity,
            condition = preparedForm.condition,
            location = preparedForm.location.trim(),
            description = preparedForm.description.trim(),
            updatedAt = now(),
        )

        assets[index] = updated
        return RepositoryResult.Success(updated)
    }

    fun deleteAsset(assetId: String): RepositoryResult<Unit> {
        val removed = assets.removeAll { it.id == assetId }
        return if (removed) {
            RepositoryResult.Success(Unit)
        } else {
            RepositoryResult.Error("Aset tidak ditemukan.")
        }
    }

    fun createCategory(form: CategoryFormData): RepositoryResult<Category> {
        val validation = CategoryFormValidator.validate(form)
        if (!validation.isValid) {
            return RepositoryResult.Error("Form kategori belum valid.")
        }
        if (categories.any { it.name.equals(form.name.trim(), ignoreCase = true) }) {
            return RepositoryResult.Error("Nama kategori sudah digunakan.")
        }

        val category = Category(
            id = nextCategoryId(),
            name = form.name.trim(),
            description = form.description.trim(),
            iconName = form.iconName.ifBlank { "category" }.trim(),
            createdAt = now(),
        )

        categories.add(category)
        return RepositoryResult.Success(category)
    }

    fun updateCategory(categoryId: String, form: CategoryFormData): RepositoryResult<Category> {
        val index = categories.indexOfFirst { it.id == categoryId }
        if (index == -1) {
            return RepositoryResult.Error("Kategori tidak ditemukan.")
        }

        val validation = CategoryFormValidator.validate(form)
        if (!validation.isValid) {
            return RepositoryResult.Error("Form kategori belum valid.")
        }
        if (categories.any { it.id != categoryId && it.name.equals(form.name.trim(), ignoreCase = true) }) {
            return RepositoryResult.Error("Nama kategori sudah digunakan.")
        }

        val updated = categories[index].copy(
            name = form.name.trim(),
            description = form.description.trim(),
            iconName = form.iconName.ifBlank { "category" }.trim(),
        )
        categories[index] = updated

        for (assetIndex in assets.indices) {
            val asset = assets[assetIndex]
            if (asset.categoryId == categoryId) {
                assets[assetIndex] = asset.copy(
                    categoryName = updated.name,
                    updatedAt = now(),
                )
            }
        }

        return RepositoryResult.Success(updated)
    }

    fun deleteCategory(categoryId: String): RepositoryResult<Unit> {
        if (assets.any { it.categoryId == categoryId }) {
            return RepositoryResult.Error("Kategori masih dipakai oleh aset.")
        }

        val removed = categories.removeAll { it.id == categoryId }
        return if (removed) {
            RepositoryResult.Success(Unit)
        } else {
            RepositoryResult.Error("Kategori tidak ditemukan.")
        }
    }

    private fun AssetFormData.withResolvedCategoryName(): AssetFormData {
        val category = categories.firstOrNull { it.id == categoryId }
        return if (category == null) {
            copy(categoryName = categoryName)
        } else {
            copy(categoryName = category.name)
        }
    }

    private fun nextAssetId(): String =
        "asset-${nextAssetIndex++}"

    private fun nextCategoryId(): String =
        "cat-${nextCategoryIndex++}"

    companion object {
        val defaultCategories = listOf(
            Category(
                id = "cat-audio",
                name = "Audio",
                description = "Perangkat audio dan kelengkapan suara.",
                iconName = "audio",
                createdAt = "1 Juli 2026",
            ),
            Category(
                id = "cat-electronics",
                name = "Elektronik",
                description = "Perangkat elektronik pendukung kegiatan.",
                iconName = "electronics",
                createdAt = "1 Juli 2026",
            ),
            Category(
                id = "cat-event",
                name = "Perlengkapan Acara",
                description = "Inventaris untuk kebutuhan acara dan kepanitiaan.",
                iconName = "event",
                createdAt = "1 Juli 2026",
            ),
            Category(
                id = "cat-promo",
                name = "Promosi",
                description = "Media publikasi dan kebutuhan promosi.",
                iconName = "campaign",
                createdAt = "1 Juli 2026",
            ),
        )

        val defaultAssets = listOf(
            Asset(
                id = "asset-001",
                name = "Stand Mic",
                assetCode = "AST-001",
                categoryId = "cat-audio",
                categoryName = "Audio",
                quantity = 12,
                availableQuantity = 8,
                condition = AssetCondition.GOOD,
                location = "Gudang Event",
                description = "Stand microphone untuk panggung dan seminar.",
                createdAt = "1 Juli 2026",
                updatedAt = "5 Juli 2026",
            ),
            Asset(
                id = "asset-002",
                name = "Kabel Roll",
                assetCode = "AST-002",
                categoryId = "cat-electronics",
                categoryName = "Elektronik",
                quantity = 20,
                availableQuantity = 14,
                condition = AssetCondition.GOOD,
                location = "Gudang Fakultas",
                description = "Kabel roll untuk kebutuhan listrik acara.",
                createdAt = "1 Juli 2026",
                updatedAt = "5 Juli 2026",
            ),
            Asset(
                id = "asset-003",
                name = "Proyektor Epson",
                assetCode = "AST-003",
                categoryId = "cat-electronics",
                categoryName = "Elektronik",
                quantity = 4,
                availableQuantity = 2,
                condition = AssetCondition.GOOD,
                location = "Ruang Multimedia",
                description = "Proyektor untuk presentasi kelas, rapat, dan seminar.",
                createdAt = "1 Juli 2026",
                updatedAt = "5 Juli 2026",
            ),
            Asset(
                id = "asset-004",
                name = "Kursi Lipat",
                assetCode = "AST-004",
                categoryId = "cat-event",
                categoryName = "Perlengkapan Acara",
                quantity = 50,
                availableQuantity = 42,
                condition = AssetCondition.DAMAGED,
                location = "Aula Utama",
                description = "Sebagian kursi perlu pengecekan engsel sebelum dipakai.",
                createdAt = "1 Juli 2026",
                updatedAt = "5 Juli 2026",
            ),
            Asset(
                id = "asset-005",
                name = "Banner Event",
                assetCode = "AST-005",
                categoryId = "cat-promo",
                categoryName = "Promosi",
                quantity = 6,
                availableQuantity = 5,
                condition = AssetCondition.GOOD,
                location = "Sekretariat Media",
                description = "Banner reusable untuk booth dan area registrasi.",
                createdAt = "1 Juli 2026",
                updatedAt = "5 Juli 2026",
            ),
        )
    }
}

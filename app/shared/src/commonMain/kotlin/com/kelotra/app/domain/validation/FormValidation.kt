package com.kelotra.app.domain.validation

import com.kelotra.app.domain.model.AssetCondition

data class ValidationResult(
    val errors: Map<String, String>,
) {
    val isValid: Boolean = errors.isEmpty()
}

data class AssetFormData(
    val name: String,
    val assetCode: String,
    val categoryId: String,
    val categoryName: String,
    val quantity: Int?,
    val availableQuantity: Int?,
    val condition: AssetCondition,
    val location: String,
    val description: String,
)

data class CategoryFormData(
    val name: String,
    val description: String,
    val iconName: String,
)

object AssetFormValidator {
    const val FIELD_NAME = "name"
    const val FIELD_ASSET_CODE = "assetCode"
    const val FIELD_CATEGORY = "categoryId"
    const val FIELD_QUANTITY = "quantity"
    const val FIELD_AVAILABLE_QUANTITY = "availableQuantity"
    const val FIELD_LOCATION = "location"

    fun validate(form: AssetFormData): ValidationResult {
        val errors = mutableMapOf<String, String>()

        if (form.name.isBlank()) {
            errors[FIELD_NAME] = "Nama aset wajib diisi."
        }
        if (form.assetCode.isBlank()) {
            errors[FIELD_ASSET_CODE] = "Kode aset wajib diisi."
        }
        if (form.categoryId.isBlank()) {
            errors[FIELD_CATEGORY] = "Kategori wajib dipilih."
        }
        if (form.location.isBlank()) {
            errors[FIELD_LOCATION] = "Lokasi wajib diisi."
        }

        val quantity = form.quantity
        val availableQuantity = form.availableQuantity

        if (quantity == null || quantity <= 0) {
            errors[FIELD_QUANTITY] = "Jumlah total harus lebih dari 0."
        }
        if (availableQuantity == null || availableQuantity < 0) {
            errors[FIELD_AVAILABLE_QUANTITY] = "Jumlah tersedia tidak boleh negatif."
        }
        if (quantity != null && availableQuantity != null && availableQuantity > quantity) {
            errors[FIELD_AVAILABLE_QUANTITY] = "Jumlah tersedia tidak boleh melebihi total."
        }

        return ValidationResult(errors)
    }
}

object CategoryFormValidator {
    const val FIELD_NAME = "name"

    fun validate(form: CategoryFormData): ValidationResult {
        val errors = mutableMapOf<String, String>()

        if (form.name.isBlank()) {
            errors[FIELD_NAME] = "Nama kategori wajib diisi."
        }

        return ValidationResult(errors)
    }
}

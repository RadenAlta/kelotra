package com.kelotra.app.domain.validation

import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.BorrowingRequestFormData
import com.kelotra.app.domain.model.ReturnRequestFormData
import com.kelotra.app.domain.model.ReturnVerificationFormData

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

object BorrowingFormValidator {
    const val FIELD_BORROWER_NAME = "borrowerName"
    const val FIELD_BORROWER_CONTACT = "borrowerContact"
    const val FIELD_EVENT_NAME = "eventName"
    const val FIELD_ASSET = "assetId"
    const val FIELD_QUANTITY = "quantity"
    const val FIELD_BORROW_DATE = "borrowDate"
    const val FIELD_DUE_DATE = "dueDate"

    fun validate(form: BorrowingRequestFormData, availableQuantity: Int): ValidationResult {
        val errors = mutableMapOf<String, String>()

        if (form.borrowerName.isBlank()) {
            errors[FIELD_BORROWER_NAME] = "Nama peminjam wajib diisi."
        }
        if (form.borrowerContact.isBlank()) {
            errors[FIELD_BORROWER_CONTACT] = "Nomor WhatsApp wajib diisi."
        }
        if (form.eventName.isBlank()) {
            errors[FIELD_EVENT_NAME] = "Nama kegiatan wajib diisi."
        }
        if (form.assetId.isBlank()) {
            errors[FIELD_ASSET] = "Aset wajib dipilih."
        }
        val borrowDate = form.borrowDate.trim()
        val dueDate = form.dueDate.trim()

        if (borrowDate.isBlank()) {
            errors[FIELD_BORROW_DATE] = "Tanggal pinjam wajib diisi."
        } else if (!borrowDate.isIsoDateLike()) {
            errors[FIELD_BORROW_DATE] = "Tanggal pinjam harus berformat yyyy-MM-dd."
        }
        if (dueDate.isBlank()) {
            errors[FIELD_DUE_DATE] = "Batas pengembalian wajib diisi."
        } else if (!dueDate.isIsoDateLike()) {
            errors[FIELD_DUE_DATE] = "Batas pengembalian harus berformat yyyy-MM-dd."
        }
        if (borrowDate.isIsoDateLike() && dueDate.isIsoDateLike() && dueDate < borrowDate) {
            errors[FIELD_DUE_DATE] = "Batas pengembalian tidak boleh sebelum tanggal pinjam."
        }

        val quantity = form.quantity
        if (quantity == null || quantity <= 0) {
            errors[FIELD_QUANTITY] = "Jumlah pinjam harus lebih dari 0."
        } else if (quantity > availableQuantity) {
            errors[FIELD_QUANTITY] = "Jumlah pinjam melebihi stok tersedia."
        }

        return ValidationResult(errors)
    }
}

object ReturnFormValidator {
    const val FIELD_RETURN_DATE = "returnDate"
    const val FIELD_QUANTITY = "returnedQuantity"
    const val FIELD_ACCEPTED_QUANTITY = "acceptedQuantity"

    fun validateRequest(form: ReturnRequestFormData, borrowedQuantity: Int): ValidationResult {
        val errors = mutableMapOf<String, String>()

        val returnDate = form.returnDate.trim()
        if (returnDate.isBlank()) {
            errors[FIELD_RETURN_DATE] = "Tanggal pengembalian wajib diisi."
        } else if (!returnDate.isIsoDateLike()) {
            errors[FIELD_RETURN_DATE] = "Tanggal pengembalian harus berformat yyyy-MM-dd."
        }
        val returnedQuantity = form.returnedQuantity
        if (returnedQuantity == null || returnedQuantity <= 0) {
            errors[FIELD_QUANTITY] = "Jumlah dikembalikan harus lebih dari 0."
        } else if (returnedQuantity > borrowedQuantity) {
            errors[FIELD_QUANTITY] = "Jumlah dikembalikan tidak boleh melebihi jumlah pinjam."
        }

        return ValidationResult(errors)
    }

    fun validateVerification(form: ReturnVerificationFormData, borrowedQuantity: Int): ValidationResult {
        val errors = mutableMapOf<String, String>()

        val acceptedQuantity = form.acceptedQuantity
        if (acceptedQuantity == null || acceptedQuantity <= 0) {
            errors[FIELD_ACCEPTED_QUANTITY] = "Jumlah diterima harus lebih dari 0."
        } else if (acceptedQuantity > borrowedQuantity) {
            errors[FIELD_ACCEPTED_QUANTITY] = "Jumlah diterima tidak boleh melebihi jumlah pinjam."
        }

        return ValidationResult(errors)
    }
}

private fun String.isIsoDateLike(): Boolean {
    val value = trim()
    if (value.length != 10 || value[4] != '-' || value[7] != '-') {
        return false
    }

    val year = value.substring(0, 4)
    val month = value.substring(5, 7).toIntOrNull() ?: return false
    val day = value.substring(8, 10).toIntOrNull() ?: return false

    return year.all { it.isDigit() } &&
        month in 1..12 &&
        day in 1..31
}

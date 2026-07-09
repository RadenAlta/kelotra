package com.kelotra.app.presentation.remote

import com.kelotra.app.core.date.isValidIsoDate
import com.kelotra.app.domain.model.BorrowingRequestFormData
import com.kelotra.app.domain.model.ReturnRequestFormData
import com.kelotra.app.domain.model.ReturnVerificationFormData
import com.kelotra.app.domain.validation.AssetFormData
import com.kelotra.app.domain.validation.AssetFormValidator
import com.kelotra.app.domain.validation.BorrowingFormValidator
import com.kelotra.app.domain.validation.CategoryFormData
import com.kelotra.app.domain.validation.CategoryFormValidator
import com.kelotra.app.domain.validation.ReturnFormValidator
import com.kelotra.app.domain.validation.ValidationResult

object RemoteMutationValidator {
    const val FIELD_REJECTION_REASON = "reason"

    fun validateCategory(form: CategoryFormData): ValidationResult =
        CategoryFormValidator.validate(form)

    fun validateAsset(form: AssetFormData): ValidationResult =
        AssetFormValidator.validate(form)

    fun validateBorrowing(
        form: BorrowingRequestFormData,
        availableQuantity: Int,
    ): ValidationResult =
        BorrowingFormValidator.validate(form, availableQuantity)

    fun validateReject(reason: String): ValidationResult =
        ValidationResult(
            errors = if (reason.isBlank()) {
                mapOf(FIELD_REJECTION_REASON to "Alasan penolakan wajib diisi.")
            } else {
                emptyMap()
            },
        )

    fun validateReturnRequest(
        form: ReturnRequestFormData,
        borrowedQuantity: Int,
        borrowDate: String,
    ): ValidationResult {
        val errors = ReturnFormValidator.validateRequest(form, borrowedQuantity).errors.toMutableMap()
        val returnDate = form.returnDate.trim()
        val normalizedBorrowDate = borrowDate.trim()

        if (
            isValidIsoDate(returnDate) &&
            isValidIsoDate(normalizedBorrowDate) &&
            returnDate < normalizedBorrowDate
        ) {
            errors[ReturnFormValidator.FIELD_RETURN_DATE] = "Tanggal pengembalian tidak boleh sebelum tanggal pinjam."
        }

        val returnedQuantity = form.returnedQuantity
        if (returnedQuantity != null && returnedQuantity > 0 && returnedQuantity != borrowedQuantity) {
            errors[ReturnFormValidator.FIELD_QUANTITY] = "Jumlah dikembalikan harus sama dengan jumlah pinjam."
        }

        return ValidationResult(errors)
    }

    fun validateReturnVerification(
        form: ReturnVerificationFormData,
        borrowedQuantity: Int,
    ): ValidationResult {
        val errors = ReturnFormValidator.validateVerification(form, borrowedQuantity).errors.toMutableMap()
        val acceptedQuantity = form.acceptedQuantity
        if (acceptedQuantity != null && acceptedQuantity > 0 && acceptedQuantity != borrowedQuantity) {
            errors[ReturnFormValidator.FIELD_ACCEPTED_QUANTITY] = "Jumlah diterima harus sama dengan jumlah pinjam."
        }
        return ValidationResult(errors)
    }
}

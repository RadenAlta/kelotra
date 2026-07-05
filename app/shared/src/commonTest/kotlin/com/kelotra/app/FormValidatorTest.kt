package com.kelotra.app

import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.BorrowingRequestFormData
import com.kelotra.app.domain.model.ReturnRequestFormData
import com.kelotra.app.domain.validation.AssetFormData
import com.kelotra.app.domain.validation.AssetFormValidator
import com.kelotra.app.domain.validation.BorrowingFormValidator
import com.kelotra.app.domain.validation.CategoryFormData
import com.kelotra.app.domain.validation.CategoryFormValidator
import com.kelotra.app.domain.validation.ReturnFormValidator
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FormValidatorTest {
    @Test
    fun assetFormRejectsBlankRequiredFields() {
        val result = AssetFormValidator.validate(
            AssetFormData(
                name = "",
                assetCode = "",
                categoryId = "",
                categoryName = "",
                quantity = null,
                availableQuantity = null,
                condition = AssetCondition.GOOD,
                location = "",
                description = "",
            ),
        )

        assertFalse(result.isValid)
        assertTrue(AssetFormValidator.FIELD_NAME in result.errors)
        assertTrue(AssetFormValidator.FIELD_ASSET_CODE in result.errors)
        assertTrue(AssetFormValidator.FIELD_CATEGORY in result.errors)
        assertTrue(AssetFormValidator.FIELD_QUANTITY in result.errors)
        assertTrue(AssetFormValidator.FIELD_AVAILABLE_QUANTITY in result.errors)
        assertTrue(AssetFormValidator.FIELD_LOCATION in result.errors)
    }

    @Test
    fun assetFormRejectsAvailableQuantityAboveTotal() {
        val result = AssetFormValidator.validate(
            AssetFormData(
                name = "Stand Mic",
                assetCode = "AST-001",
                categoryId = "cat-audio",
                categoryName = "Audio",
                quantity = 5,
                availableQuantity = 6,
                condition = AssetCondition.GOOD,
                location = "Gudang",
                description = "",
            ),
        )

        assertFalse(result.isValid)
        assertTrue(AssetFormValidator.FIELD_AVAILABLE_QUANTITY in result.errors)
    }

    @Test
    fun assetFormAcceptsValidInput() {
        val result = AssetFormValidator.validate(
            AssetFormData(
                name = "Stand Mic",
                assetCode = "AST-001",
                categoryId = "cat-audio",
                categoryName = "Audio",
                quantity = 12,
                availableQuantity = 8,
                condition = AssetCondition.GOOD,
                location = "Gudang",
                description = "Stand microphone.",
            ),
        )

        assertTrue(result.isValid)
    }

    @Test
    fun categoryFormRequiresName() {
        val result = CategoryFormValidator.validate(
            CategoryFormData(
                name = "",
                description = "Kategori tanpa nama.",
                iconName = "category",
            ),
        )

        assertFalse(result.isValid)
        assertTrue(CategoryFormValidator.FIELD_NAME in result.errors)
    }

    @Test
    fun categoryFormAcceptsValidInput() {
        val result = CategoryFormValidator.validate(
            CategoryFormData(
                name = "Audio",
                description = "Perangkat audio.",
                iconName = "audio",
            ),
        )

        assertTrue(result.isValid)
    }

    @Test
    fun borrowingFormRequiresIsoDatesAndDueDateAfterBorrowDate() {
        val invalidDateResult = BorrowingFormValidator.validate(
            BorrowingRequestFormData(
                borrowerId = "user-member",
                borrowerName = "Nadia Putri",
                borrowerContact = "0812-3456-7890",
                eventName = "Seminar Nasional",
                assetId = "asset-1",
                quantity = 1,
                borrowDate = "05/07/2026",
                dueDate = "2026-07-08",
                notes = "",
            ),
            availableQuantity = 2,
        )
        val chronologyResult = BorrowingFormValidator.validate(
            BorrowingRequestFormData(
                borrowerId = "user-member",
                borrowerName = "Nadia Putri",
                borrowerContact = "0812-3456-7890",
                eventName = "Seminar Nasional",
                assetId = "asset-1",
                quantity = 1,
                borrowDate = "2026-07-05",
                dueDate = "2026-07-01",
                notes = "",
            ),
            availableQuantity = 2,
        )

        assertFalse(invalidDateResult.isValid)
        assertTrue(BorrowingFormValidator.FIELD_BORROW_DATE in invalidDateResult.errors)
        assertFalse(chronologyResult.isValid)
        assertTrue(BorrowingFormValidator.FIELD_DUE_DATE in chronologyResult.errors)
    }

    @Test
    fun returnFormRequiresIsoDate() {
        val result = ReturnFormValidator.validateRequest(
            ReturnRequestFormData(
                returnDate = "07/07/2026",
                returnedQuantity = 1,
                returnCondition = AssetCondition.GOOD,
                notes = "",
            ),
            borrowedQuantity = 1,
        )

        assertFalse(result.isValid)
        assertTrue(ReturnFormValidator.FIELD_RETURN_DATE in result.errors)
    }
}

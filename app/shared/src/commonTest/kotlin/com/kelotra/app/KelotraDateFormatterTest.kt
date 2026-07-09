package com.kelotra.app

import com.kelotra.app.core.date.displayDateValidationError
import com.kelotra.app.core.date.formatIsoDateToDisplay
import com.kelotra.app.core.date.isValidDisplayDate
import com.kelotra.app.core.date.parseDisplayDateToIso
import com.kelotra.app.domain.model.BorrowingRequestFormData
import com.kelotra.app.domain.validation.BorrowingFormValidator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class KelotraDateFormatterTest {
    @Test
    fun displayDateConvertsToIso() {
        assertEquals("2026-07-09", parseDisplayDateToIso("09-07-2026"))
    }

    @Test
    fun isoDateFormatsForIndonesianDisplay() {
        assertEquals("09-07-2026", formatIsoDateToDisplay("2026-07-09"))
    }

    @Test
    fun impossibleCalendarDateIsInvalid() {
        assertFalse(isValidDisplayDate("31-02-2026"))
        assertEquals(
            "Tanggal tidak valid.",
            displayDateValidationError("31-02-2026", "Tanggal wajib diisi."),
        )
    }

    @Test
    fun isoPatternIsInvalidAsManualDisplayInput() {
        assertFalse(isValidDisplayDate("2026-07-09"))
        assertEquals(
            "Format tanggal harus dd-MM-yyyy.",
            displayDateValidationError("2026-07-09", "Tanggal wajib diisi."),
        )
    }

    @Test
    fun dueDateBeforeBorrowDateIsRejectedAfterDisplayConversion() {
        val form = BorrowingRequestFormData(
            borrowerId = "member-1",
            borrowerName = "Nadia",
            borrowerContact = "081234567890",
            eventName = "Seminar",
            assetId = "asset-1",
            quantity = 1,
            borrowDate = parseDisplayDateToIso("09-07-2026").orEmpty(),
            dueDate = parseDisplayDateToIso("08-07-2026").orEmpty(),
            notes = "",
        )

        val validation = BorrowingFormValidator.validate(form, availableQuantity = 2)

        assertFalse(validation.isValid)
        assertEquals(
            "Batas pengembalian tidak boleh sebelum tanggal pinjam.",
            validation.errors[BorrowingFormValidator.FIELD_DUE_DATE],
        )
    }
}

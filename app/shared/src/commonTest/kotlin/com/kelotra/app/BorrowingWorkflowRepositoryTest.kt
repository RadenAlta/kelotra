package com.kelotra.app

import com.kelotra.app.data.InMemoryInventoryRepository
import com.kelotra.app.data.RepositoryResult
import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.BorrowingRequestFormData
import com.kelotra.app.domain.model.BorrowingStatus
import com.kelotra.app.domain.model.ReturnRequestFormData
import com.kelotra.app.domain.model.ReturnVerificationFormData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class BorrowingWorkflowRepositoryTest {
    @Test
    fun cannotBorrowMoreThanAvailableStock() {
        val repository = cleanRepository()
        val asset = repository.getAssets().first()

        val result = repository.requestBorrowing(
            validBorrowingForm(
                assetId = asset.id,
                quantity = asset.availableQuantity + 1,
            ),
        )

        assertIs<RepositoryResult.Error>(result)
    }

    @Test
    fun approvalReducesAvailableStock() {
        val repository = cleanRepository()
        val asset = repository.getAssets().first()
        val request = repository.requestBorrowing(validBorrowingForm(assetId = asset.id, quantity = 2))
        assertIs<RepositoryResult.Success<*>>(request)

        val borrowing = repository.getBorrowings().first()
        val approval = repository.approveBorrowing(borrowing.id)

        assertIs<RepositoryResult.Success<*>>(approval)
        assertEquals(asset.availableQuantity - 2, repository.findAssetById(asset.id)?.availableQuantity)
    }

    @Test
    fun goodReturnIncreasesAvailableStock() {
        val repository = cleanRepository()
        val asset = repository.getAssets().first()
        val request = repository.requestBorrowing(validBorrowingForm(assetId = asset.id, quantity = 2))
        assertIs<RepositoryResult.Success<*>>(request)
        val borrowing = repository.getBorrowings().first()
        assertIs<RepositoryResult.Success<*>>(repository.approveBorrowing(borrowing.id))
        assertIs<RepositoryResult.Success<*>>(
            repository.requestReturn(
                borrowing.id,
                ReturnRequestFormData(
                    returnDate = "2026-07-06",
                    returnedQuantity = 2,
                    returnCondition = AssetCondition.GOOD,
                    notes = "Lengkap.",
                ),
            ),
        )

        val verification = repository.verifyReturn(
            borrowing.id,
            ReturnVerificationFormData(
                acceptedQuantity = 2,
                returnCondition = AssetCondition.GOOD,
                notes = "Diterima baik.",
            ),
        )

        assertIs<RepositoryResult.Success<*>>(verification)
        assertEquals(asset.availableQuantity, repository.findAssetById(asset.id)?.availableQuantity)
        assertEquals(BorrowingStatus.RETURNED, repository.getBorrowings().first().borrowingStatus)
    }

    @Test
    fun cannotRequestReturnTwiceBeforeVerification() {
        val repository = cleanRepository()
        val asset = repository.getAssets().first()
        val request = repository.requestBorrowing(validBorrowingForm(assetId = asset.id, quantity = 1))
        assertIs<RepositoryResult.Success<*>>(request)
        val borrowing = repository.getBorrowings().first()
        assertIs<RepositoryResult.Success<*>>(repository.approveBorrowing(borrowing.id))
        assertIs<RepositoryResult.Success<*>>(
            repository.requestReturn(
                borrowing.id,
                ReturnRequestFormData(
                    returnDate = "2026-07-06",
                    returnedQuantity = 1,
                    returnCondition = AssetCondition.GOOD,
                    notes = "Pengembalian pertama.",
                ),
            ),
        )

        val secondRequest = repository.requestReturn(
            borrowing.id,
            ReturnRequestFormData(
                returnDate = "2026-07-06",
                returnedQuantity = 1,
                returnCondition = AssetCondition.GOOD,
                notes = "Pengembalian kedua.",
            ),
        )

        assertIs<RepositoryResult.Error>(secondRequest)
    }

    @Test
    fun cannotDeleteAssetWithActiveBorrowing() {
        val repository = cleanRepository()
        val asset = repository.getAssets().first()
        val request = repository.requestBorrowing(validBorrowingForm(assetId = asset.id, quantity = 1))
        assertIs<RepositoryResult.Success<*>>(request)
        val borrowing = repository.getBorrowings().first()
        assertIs<RepositoryResult.Success<*>>(repository.approveBorrowing(borrowing.id))

        val delete = repository.deleteAsset(asset.id)

        assertIs<RepositoryResult.Error>(delete)
        assertEquals(asset.id, repository.getAssets().first().id)
    }

    @Test
    fun overdueStatusIsAppliedAfterDueDate() {
        val repository = cleanRepository()
        val asset = repository.getAssets().first()
        val request = repository.requestBorrowing(
            validBorrowingForm(
                assetId = asset.id,
                quantity = 1,
                borrowDate = "2026-07-01",
                dueDate = "2026-07-02",
            ),
        )
        assertIs<RepositoryResult.Success<*>>(request)
        val borrowing = repository.getBorrowings().first()
        assertIs<RepositoryResult.Success<*>>(repository.approveBorrowing(borrowing.id))

        repository.updateOverdueStatuses("2026-07-05")

        assertEquals(BorrowingStatus.OVERDUE, repository.getBorrowings().first().borrowingStatus)
    }

    @Test
    fun damagedOrLostReturnUpdatesAssetCondition() {
        val repository = cleanRepository()
        val asset = repository.getAssets().first()
        val request = repository.requestBorrowing(validBorrowingForm(assetId = asset.id, quantity = 1))
        assertIs<RepositoryResult.Success<*>>(request)
        val borrowing = repository.getBorrowings().first()
        assertIs<RepositoryResult.Success<*>>(repository.approveBorrowing(borrowing.id))
        assertIs<RepositoryResult.Success<*>>(
            repository.requestReturn(
                borrowing.id,
                ReturnRequestFormData(
                    returnDate = "2026-07-06",
                    returnedQuantity = 1,
                    returnCondition = AssetCondition.DAMAGED,
                    notes = "Ada kerusakan.",
                ),
            ),
        )

        val verification = repository.verifyReturn(
            borrowing.id,
            ReturnVerificationFormData(
                acceptedQuantity = 1,
                returnCondition = AssetCondition.DAMAGED,
                notes = "Perlu diperbaiki.",
            ),
        )

        assertIs<RepositoryResult.Success<*>>(verification)
        assertEquals(AssetCondition.DAMAGED, repository.findAssetById(asset.id)?.condition)
    }

    private fun cleanRepository(): InMemoryInventoryRepository =
        InMemoryInventoryRepository(
            initialAssets = InMemoryInventoryRepository.defaultAssets.take(1),
            initialCategories = InMemoryInventoryRepository.defaultCategories.take(1),
            initialBorrowings = emptyList(),
            initialActivities = emptyList(),
            now = { "2026-07-05" },
        )

    private fun validBorrowingForm(
        assetId: String,
        quantity: Int,
        borrowDate: String = "2026-07-05",
        dueDate: String = "2026-07-08",
    ): BorrowingRequestFormData =
        BorrowingRequestFormData(
            borrowerId = "user-member",
            borrowerName = "Nadia Putri",
            borrowerContact = "0812-3456-7890",
            eventName = "Seminar Nasional",
            assetId = assetId,
            quantity = quantity,
            borrowDate = borrowDate,
            dueDate = dueDate,
            notes = "Untuk acara.",
        )
}

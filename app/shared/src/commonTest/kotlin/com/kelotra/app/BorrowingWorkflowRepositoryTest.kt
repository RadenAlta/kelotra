package com.kelotra.app

import com.kelotra.app.data.InMemoryInventoryRepository
import com.kelotra.app.data.RepositoryResult
import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.BorrowRequestStatus
import com.kelotra.app.domain.model.BorrowingRequestFormData
import com.kelotra.app.domain.model.BorrowingStatus
import com.kelotra.app.domain.model.ReturnRequestFormData
import com.kelotra.app.domain.model.ReturnVerificationFormData
import com.kelotra.app.domain.model.UserRole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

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
    fun memberRequestAppearsInAdminBorrowingData() {
        val repository = cleanRepository()
        val asset = repository.getAssets().first()

        val request = repository.requestBorrowing(validBorrowingForm(assetId = asset.id, quantity = 1))

        assertIs<RepositoryResult.Success<*>>(request)
        assertEquals(1, repository.getBorrowings().size)
        assertEquals(1, repository.state.value.borrowings.size)
        assertEquals("user-member", repository.getBorrowings().first().borrowerId)
    }

    @Test
    fun adminApprovalChangesMemberBorrowingStatus() {
        val repository = cleanRepository()
        val asset = repository.getAssets().first()
        val request = repository.requestBorrowing(validBorrowingForm(assetId = asset.id, quantity = 1))
        assertIs<RepositoryResult.Success<*>>(request)
        val borrowing = repository.getBorrowings().first()

        val approval = repository.approveBorrowing(borrowing.id)

        assertIs<RepositoryResult.Success<*>>(approval)
        val memberBorrowing = repository.getBorrowingsForUser("user-member").first()
        assertEquals(BorrowingStatus.BORROWED, memberBorrowing.borrowingStatus)
        assertEquals(BorrowRequestStatus.APPROVED, memberBorrowing.requestStatus)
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
        assertTrue(
            repository.getNotificationsForUser("user-member")
                .any { it.title == "Pengembalian berhasil dikonfirmasi" },
        )
        assertTrue(
            repository.getActivityHistory()
                .any { it.title == "Pengembalian diverifikasi" },
        )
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
    fun duplicateBorrowingRequestForActiveAssetIsRejected() {
        val repository = cleanRepository()
        val asset = repository.getAssets().first()
        val firstRequest = repository.requestBorrowing(validBorrowingForm(assetId = asset.id, quantity = 1))
        assertIs<RepositoryResult.Success<*>>(firstRequest)

        val duplicateRequest = repository.requestBorrowing(
            validBorrowingForm(
                assetId = asset.id,
                quantity = 1,
                borrowDate = "2026-07-06",
                dueDate = "2026-07-09",
            ),
        )

        assertIs<RepositoryResult.Error>(duplicateRequest)
        assertEquals(
            "Kamu masih memiliki pengajuan atau peminjaman aktif untuk aset ini.",
            duplicateRequest.message,
        )
        assertEquals(1, repository.getBorrowingsForUser("user-member").size)
    }

    @Test
    fun memberCanBorrowDifferentAssetWhenOtherAssetIsActive() {
        val repository = cleanRepository(assetCount = 2)
        val firstAsset = repository.getAssets()[0]
        val secondAsset = repository.getAssets()[1]
        val firstRequest = repository.requestBorrowing(validBorrowingForm(assetId = firstAsset.id, quantity = 1))
        assertIs<RepositoryResult.Success<*>>(firstRequest)

        val secondRequest = repository.requestBorrowing(
            validBorrowingForm(
                assetId = secondAsset.id,
                quantity = 1,
                borrowDate = "2026-07-06",
                dueDate = "2026-07-09",
            ),
        )

        assertIs<RepositoryResult.Success<*>>(secondRequest)
        assertEquals(2, repository.getBorrowingsForUser("user-member").size)
    }

    @Test
    fun borrowingRequestCreatesMemberNotificationAndAdminActivity() {
        val repository = cleanRepository()
        val asset = repository.getAssets().first()

        val request = repository.requestBorrowing(validBorrowingForm(assetId = asset.id, quantity = 1))

        assertIs<RepositoryResult.Success<*>>(request)
        assertTrue(
            repository.getNotificationsForUser("user-member")
                .any { it.title == "Pengajuan dikirim" },
        )
        assertTrue(
            repository.getActivityHistory()
                .any { it.title == "Pengajuan peminjaman dibuat" },
        )
    }

    @Test
    fun logoutClearsActiveSessionWithoutDeletingRepositoryData() {
        val repository = cleanRepository()
        val asset = repository.getAssets().first()
        repository.setCurrentUserRole(UserRole.MEMBER)
        val request = repository.requestBorrowing(validBorrowingForm(assetId = asset.id, quantity = 1))
        assertIs<RepositoryResult.Success<*>>(request)

        repository.setCurrentUserRole(null)

        assertEquals(null, repository.getCurrentUserRole())
        assertEquals(1, repository.getBorrowings().size)
        assertEquals(1, repository.getAssets().size)
    }

    @Test
    fun adminRejectChangesMemberStatusAndStoresReason() {
        val repository = cleanRepository()
        val asset = repository.getAssets().first()
        val request = repository.requestBorrowing(validBorrowingForm(assetId = asset.id, quantity = 1))
        assertIs<RepositoryResult.Success<*>>(request)
        val borrowing = repository.getBorrowings().first()

        val rejection = repository.rejectBorrowing(borrowing.id, "Bentrok dengan jadwal pemakaian lain.")

        assertIs<RepositoryResult.Success<*>>(rejection)
        val memberBorrowing = repository.getBorrowingsForUser("user-member").first()
        assertEquals(BorrowRequestStatus.REJECTED, memberBorrowing.requestStatus)
        assertEquals("Bentrok dengan jadwal pemakaian lain.", memberBorrowing.rejectionReason)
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

    private fun cleanRepository(assetCount: Int = 1): InMemoryInventoryRepository =
        InMemoryInventoryRepository(
            initialAssets = InMemoryInventoryRepository.defaultAssets.take(assetCount),
            initialCategories = InMemoryInventoryRepository.defaultCategories,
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

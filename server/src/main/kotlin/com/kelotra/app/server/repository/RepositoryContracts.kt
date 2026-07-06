package com.kelotra.app.server.repository

import com.kelotra.app.server.model.AssetInput
import com.kelotra.app.server.model.AssetInventoryRecord
import com.kelotra.app.server.model.AssetQuery
import com.kelotra.app.server.model.AssetRecord
import com.kelotra.app.server.model.ActivityLogRecord
import com.kelotra.app.server.model.AssetsByCategoryRecord
import com.kelotra.app.server.model.BackendActivityType
import com.kelotra.app.server.model.BorrowingInput
import com.kelotra.app.server.model.BorrowingQuery
import com.kelotra.app.server.model.BorrowingRecord
import com.kelotra.app.server.model.CategoryInput
import com.kelotra.app.server.model.CategoryRecord
import com.kelotra.app.server.model.NotificationInput
import com.kelotra.app.server.model.NotificationRecord
import com.kelotra.app.server.model.PagedResult
import com.kelotra.app.server.model.InventoryReportQuery
import com.kelotra.app.server.model.InventorySummaryRecord
import com.kelotra.app.server.model.ReturnRequestInput
import com.kelotra.app.server.model.ReturnRequestRecord
import com.kelotra.app.server.model.UserCredentialsRecord
import com.kelotra.app.server.model.UserRecord
import com.kelotra.app.server.model.VerifyReturnInput
import java.time.LocalDate
import java.util.UUID

interface TransactionRunner {
    suspend fun <T> run(block: suspend () -> T): T
}

interface UserRepository {
    suspend fun findActiveById(id: UUID): UserRecord?
    suspend fun findActiveByEmail(email: String): UserCredentialsRecord?
    suspend fun findActiveAdmins(): List<UserRecord>
}

interface CategoryRepository {
    suspend fun findAllActiveWithAssetCount(): List<CategoryRecord>
    suspend fun findActiveById(id: UUID): CategoryRecord?
    suspend fun existsActiveName(name: String, excludeId: UUID? = null): Boolean
    suspend fun countActiveAssets(categoryId: UUID): Int
    suspend fun create(input: CategoryInput, actorId: UUID): CategoryRecord
    suspend fun update(id: UUID, input: CategoryInput, actorId: UUID): CategoryRecord?
    suspend fun softDelete(id: UUID, actorId: UUID): Boolean
}

interface AssetRepository {
    suspend fun findPage(query: AssetQuery): PagedResult<AssetRecord>
    suspend fun findActiveById(id: UUID): AssetRecord?
    suspend fun existsAssetCode(assetCode: String, excludeId: UUID? = null): Boolean
    suspend fun create(input: AssetInput, actorId: UUID): AssetRecord
    suspend fun update(id: UUID, input: AssetInput, actorId: UUID): AssetRecord?
    suspend fun softDelete(id: UUID, actorId: UUID): Boolean
    suspend fun hasActiveBorrowing(assetId: UUID): Boolean
    suspend fun findInventoryForUpdate(assetId: UUID): AssetInventoryRecord?
    suspend fun decrementAvailableQuantity(assetId: UUID, quantity: Int): Boolean
    suspend fun applyReturnedGood(assetId: UUID, quantity: Int): Boolean
    suspend fun applyReturnedDamaged(assetId: UUID): Boolean
    suspend fun applyReturnedLost(assetId: UUID, quantity: Int): Boolean
}

interface BorrowingRepository {
    suspend fun refreshOverdue(today: LocalDate): Int
    suspend fun findPage(query: BorrowingQuery): PagedResult<BorrowingRecord>
    suspend fun findById(id: UUID): BorrowingRecord?
    suspend fun findByIdForUpdate(id: UUID): BorrowingRecord?
    suspend fun hasActiveBorrowing(assetId: UUID, borrowerId: UUID): Boolean
    suspend fun create(input: BorrowingInput, borrower: UserRecord): BorrowingRecord
    suspend fun approve(id: UUID, actorId: UUID): Boolean
    suspend fun reject(id: UUID, actorId: UUID, reason: String): Boolean
    suspend fun createReturnRequest(
        borrowingId: UUID,
        requestedBy: UUID,
        input: ReturnRequestInput,
    ): ReturnRequestRecord
    suspend fun findPendingReturnRequestForUpdate(borrowingId: UUID): ReturnRequestRecord?
    suspend fun markReturnRequested(borrowingId: UUID): Boolean
    suspend fun verifyReturn(
        returnRequestId: UUID,
        actorId: UUID,
        input: VerifyReturnInput,
    ): Boolean
    suspend fun markReturned(borrowingId: UUID): Boolean
}

interface NotificationRepository {
    suspend fun create(input: NotificationInput): NotificationRecord
    suspend fun createMany(inputs: List<NotificationInput>)
    suspend fun findPage(userId: UUID, page: Int, pageSize: Int): PagedResult<NotificationRecord>
    suspend fun findById(id: UUID): NotificationRecord?
    suspend fun markRead(id: UUID, userId: UUID): Boolean
}

interface ActivityLogRepository {
    suspend fun create(
        actorId: UUID,
        type: BackendActivityType,
        description: String,
        relatedAssetId: UUID? = null,
        relatedBorrowingId: UUID? = null,
    )

    suspend fun findRecent(limit: Int): List<ActivityLogRecord>
}

interface ReportRepository {
    suspend fun totalAssetQuantity(): Int
    suspend fun availableAssetQuantity(): Int
    suspend fun borrowedAssetQuantity(): Int
    suspend fun damagedAssetQuantity(): Int
    suspend fun lostAssetQuantity(): Int
    suspend fun activeCategoryCount(): Int
    suspend fun pendingBorrowingCount(): Int
    suspend fun activeBorrowingCount(): Int
    suspend fun pendingReturnCount(): Int
    suspend fun overdueBorrowingCount(): Int
    suspend fun assetsByCategory(query: InventoryReportQuery? = null): List<AssetsByCategoryRecord>
    suspend fun inventorySummary(query: InventoryReportQuery): InventorySummaryRecord
}

package com.kelotra.app

import com.kelotra.app.server.auth.DevelopmentActorProvider
import com.kelotra.app.server.config.ServerConfig
import com.kelotra.app.server.config.ServerDependencies
import com.kelotra.app.server.database.DatabaseReadinessChecker
import com.kelotra.app.server.model.AssetInput
import com.kelotra.app.server.model.AssetInventoryRecord
import com.kelotra.app.server.model.AssetQuery
import com.kelotra.app.server.model.AssetRecord
import com.kelotra.app.server.model.BackendActivityType
import com.kelotra.app.server.model.BackendAssetAvailability
import com.kelotra.app.server.model.BackendAssetCondition
import com.kelotra.app.server.model.BackendBorrowRequestStatus
import com.kelotra.app.server.model.BackendBorrowingStatus
import com.kelotra.app.server.model.BackendNotificationType
import com.kelotra.app.server.model.BackendReturnRequestStatus
import com.kelotra.app.server.model.BackendUserRole
import com.kelotra.app.server.model.BorrowingInput
import com.kelotra.app.server.model.BorrowingQuery
import com.kelotra.app.server.model.BorrowingRecord
import com.kelotra.app.server.model.CategoryInput
import com.kelotra.app.server.model.CategoryRecord
import com.kelotra.app.server.model.NotificationInput
import com.kelotra.app.server.model.NotificationRecord
import com.kelotra.app.server.model.PagedResult
import com.kelotra.app.server.model.ReturnRequestInput
import com.kelotra.app.server.model.ReturnRequestRecord
import com.kelotra.app.server.model.UserRecord
import com.kelotra.app.server.model.VerifyReturnInput
import com.kelotra.app.server.repository.ActivityLogRepository
import com.kelotra.app.server.repository.AssetRepository
import com.kelotra.app.server.repository.BorrowingRepository
import com.kelotra.app.server.repository.CategoryRepository
import com.kelotra.app.server.repository.NotificationRepository
import com.kelotra.app.server.repository.TransactionRunner
import com.kelotra.app.server.repository.UserRepository
import com.kelotra.app.server.service.ActivityLogService
import com.kelotra.app.server.service.AssetService
import com.kelotra.app.server.service.BorrowingService
import com.kelotra.app.server.service.BorrowingStatusPolicy
import com.kelotra.app.server.service.CategoryService
import com.kelotra.app.server.service.NotificationService
import com.kelotra.app.server.service.OverdueService
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import java.time.LocalDate
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ApplicationTest {
    @Test
    fun healthAndReadEndpointsStillSucceed() = testApplication {
        val fixture = TestFixture()
        application { configureKelotraServer(fixture.dependencies()) }

        assertEquals(HttpStatusCode.OK, client.get("/health").status)
        assertEquals(HttpStatusCode.OK, client.get("/health/db").status)
        assertEquals(HttpStatusCode.OK, client.get("/api/v1/categories") { memberActor() }.status)
        assertEquals(HttpStatusCode.OK, client.get("/api/v1/assets") { memberActor() }.status)
    }

    @Test
    fun memberCreatesPendingBorrowingWithoutReducingStockAndDuplicateReturns409() = testApplication {
        val fixture = TestFixture()
        application { configureKelotraServer(fixture.dependencies()) }

        val response = client.post("/api/v1/borrowings") {
            memberActor()
            jsonBody(borrowingJson(quantity = 2))
        }

        assertEquals(HttpStatusCode.Created, response.status)
        assertTrue(response.bodyAsText().contains("PENDING"))
        assertTrue(response.bodyAsText().contains(""""borrowingStatus":null"""))
        assertEquals(8, fixture.assets.available(TestFixture.STAND_MIC_ASSET_ID))

        val duplicate = client.post("/api/v1/borrowings") {
            memberActor()
            jsonBody(borrowingJson(quantity = 1))
        }
        assertEquals(HttpStatusCode.Conflict, duplicate.status)
        assertTrue(duplicate.bodyAsText().contains("ACTIVE_BORROWING_EXISTS"))
        assertTrue(fixture.notifications.hasFor(TestFixture.MEMBER_ID, BackendNotificationType.BORROWING_REQUESTED))
        assertTrue(fixture.notifications.hasFor(TestFixture.ADMIN_ID, BackendNotificationType.BORROWING_REQUESTED))
        assertTrue(fixture.activityLogs.has(BackendActivityType.BORROWING_REQUESTED))
    }

    @Test
    fun memberCannotBorrowMoreThanAvailableStock() = testApplication {
        val fixture = TestFixture()
        application { configureKelotraServer(fixture.dependencies()) }

        val response = client.post("/api/v1/borrowings") {
            memberActor()
            jsonBody(borrowingJson(quantity = 99))
        }

        assertEquals(HttpStatusCode.UnprocessableEntity, response.status)
        assertTrue(response.bodyAsText().contains("INSUFFICIENT_STOCK"))
    }

    @Test
    fun adminApprovalReducesStockOnceAndSecondApprovalReturns409() = testApplication {
        val fixture = TestFixture()
        application { configureKelotraServer(fixture.dependencies()) }

        val borrowingId = createBorrowing()
        val approved = client.post("/api/v1/borrowings/$borrowingId/approve") { adminActor() }

        assertEquals(HttpStatusCode.OK, approved.status)
        assertTrue(approved.bodyAsText().contains("BORROWED"))
        assertEquals(6, fixture.assets.available(TestFixture.STAND_MIC_ASSET_ID))

        val secondApproval = client.post("/api/v1/borrowings/$borrowingId/approve") { adminActor() }
        assertEquals(HttpStatusCode.Conflict, secondApproval.status)
        assertEquals(6, fixture.assets.available(TestFixture.STAND_MIC_ASSET_ID))
        assertTrue(fixture.activityLogs.has(BackendActivityType.BORROWING_APPROVED))
    }

    @Test
    fun rejectionRequiresReasonDoesNotChangeStockAndAllowsNewBorrowing() = testApplication {
        val fixture = TestFixture()
        application { configureKelotraServer(fixture.dependencies()) }

        val borrowingId = createBorrowing()
        val badReject = client.post("/api/v1/borrowings/$borrowingId/reject") {
            adminActor()
            jsonBody("""{"reason":""}""")
        }
        assertEquals(HttpStatusCode.BadRequest, badReject.status)

        val rejected = client.post("/api/v1/borrowings/$borrowingId/reject") {
            adminActor()
            jsonBody("""{"reason":"Bentrok jadwal."}""")
        }
        assertEquals(HttpStatusCode.OK, rejected.status)
        assertTrue(rejected.bodyAsText().contains("REJECTED"))
        assertEquals(8, fixture.assets.available(TestFixture.STAND_MIC_ASSET_ID))

        val next = client.post("/api/v1/borrowings") {
            memberActor()
            jsonBody(borrowingJson(quantity = 1, eventName = "Acara Setelah Ditolak"))
        }
        assertEquals(HttpStatusCode.Created, next.status)
        assertTrue(fixture.activityLogs.has(BackendActivityType.BORROWING_REJECTED))
    }

    @Test
    fun memberCannotReadOtherMemberBorrowingButAdminCanListAll() = testApplication {
        val fixture = TestFixture()
        application { configureKelotraServer(fixture.dependencies()) }

        val borrowingId = createBorrowing()
        val otherMemberDetail = client.get("/api/v1/borrowings/$borrowingId") { secondMemberActor() }
        assertEquals(HttpStatusCode.Forbidden, otherMemberDetail.status)

        val adminList = client.get("/api/v1/borrowings") { adminActor() }
        assertEquals(HttpStatusCode.OK, adminList.status)
        assertTrue(adminList.bodyAsText().contains("Seminar Nasional"))
    }

    @Test
    fun overdueRefreshReturnRequestAndDuplicateReturnAreHandled() = testApplication {
        val fixture = TestFixture()
        application { configureKelotraServer(fixture.dependencies()) }

        val borrowingId = createBorrowing(
            body = borrowingJson(
                quantity = 2,
                borrowDate = "2026-01-01",
                dueDate = "2026-01-02",
            ),
        )
        client.post("/api/v1/borrowings/$borrowingId/approve") { adminActor() }

        val mine = client.get("/api/v1/borrowings/me") { memberActor() }
        assertEquals(HttpStatusCode.OK, mine.status)
        assertTrue(mine.bodyAsText().contains("OVERDUE"))

        val returned = client.post("/api/v1/borrowings/$borrowingId/return-request") {
            memberActor()
            jsonBody(returnRequestJson(quantity = 2, returnDate = "2026-01-03"))
        }
        assertEquals(HttpStatusCode.Created, returned.status)
        assertTrue(returned.bodyAsText().contains("RETURN_REQUESTED"))

        val duplicate = client.post("/api/v1/borrowings/$borrowingId/return-request") {
            memberActor()
            jsonBody(returnRequestJson(quantity = 2, returnDate = "2026-01-03"))
        }
        assertEquals(HttpStatusCode.Conflict, duplicate.status)
        assertTrue(duplicate.bodyAsText().contains("ACTIVE_RETURN_EXISTS"))
        assertTrue(fixture.activityLogs.has(BackendActivityType.RETURN_REQUESTED))
    }

    @Test
    fun verifyGoodAddsAvailableQuantityAndSecondVerifyReturns409() = testApplication {
        val fixture = TestFixture()
        application { configureKelotraServer(fixture.dependencies()) }

        val borrowingId = approvedReturnedBorrowing(quantity = 2)
        val verified = client.post("/api/v1/borrowings/$borrowingId/verify-return") {
            adminActor()
            jsonBody(verifyReturnJson(quantity = 2, condition = "GOOD"))
        }

        assertEquals(HttpStatusCode.OK, verified.status)
        assertTrue(verified.bodyAsText().contains("RETURNED"))
        assertEquals(8, fixture.assets.available(TestFixture.STAND_MIC_ASSET_ID))

        val second = client.post("/api/v1/borrowings/$borrowingId/verify-return") {
            adminActor()
            jsonBody(verifyReturnJson(quantity = 2, condition = "GOOD"))
        }
        assertEquals(HttpStatusCode.Conflict, second.status)
        assertTrue(fixture.activityLogs.has(BackendActivityType.RETURN_VERIFIED))
    }

    @Test
    fun verifyDamagedAndLostUpdateAssetState() = testApplication {
        val damagedFixture = TestFixture()
        application { configureKelotraServer(damagedFixture.dependencies()) }

        val damagedId = approvedReturnedBorrowing(quantity = 2)
        val damaged = client.post("/api/v1/borrowings/$damagedId/verify-return") {
            adminActor()
            jsonBody(verifyReturnJson(quantity = 2, condition = "DAMAGED"))
        }
        assertEquals(HttpStatusCode.OK, damaged.status)
        assertEquals(6, damagedFixture.assets.available(TestFixture.STAND_MIC_ASSET_ID))
        assertEquals(BackendAssetCondition.DAMAGED, damagedFixture.assets.condition(TestFixture.STAND_MIC_ASSET_ID))
    }

    @Test
    fun verifyLostReducesTotalQuantity() = testApplication {
        val fixture = TestFixture()
        application { configureKelotraServer(fixture.dependencies()) }

        val borrowingId = approvedReturnedBorrowing(quantity = 2)
        val lost = client.post("/api/v1/borrowings/$borrowingId/verify-return") {
            adminActor()
            jsonBody(verifyReturnJson(quantity = 2, condition = "LOST"))
        }
        assertEquals(HttpStatusCode.OK, lost.status)
        assertEquals(10, fixture.assets.total(TestFixture.STAND_MIC_ASSET_ID))
        assertEquals(6, fixture.assets.available(TestFixture.STAND_MIC_ASSET_ID))
        assertEquals(BackendAssetCondition.LOST, fixture.assets.condition(TestFixture.STAND_MIC_ASSET_ID))
    }

    @Test
    fun deleteAssetWithActiveBorrowingReturns409AndNotificationReadIsIdempotent() = testApplication {
        val fixture = TestFixture()
        application { configureKelotraServer(fixture.dependencies()) }

        createBorrowing()
        val delete = client.delete("/api/v1/assets/${TestFixture.STAND_MIC_ASSET_ID}") { adminActor() }
        assertEquals(HttpStatusCode.Conflict, delete.status)
        assertTrue(delete.bodyAsText().contains("Aset masih memiliki pengajuan atau peminjaman aktif"))

        val notifications = client.get("/api/v1/notifications") { memberActor() }
        assertEquals(HttpStatusCode.OK, notifications.status)
        val notificationId = notifications.bodyAsText().extractFirstId()

        val read = client.post("/api/v1/notifications/$notificationId/read") { memberActor() }
        val readAgain = client.post("/api/v1/notifications/$notificationId/read") { memberActor() }
        assertEquals(HttpStatusCode.OK, read.status)
        assertEquals(HttpStatusCode.OK, readAgain.status)
        assertTrue(read.bodyAsText().contains(""""read":true"""))
    }

    private suspend fun io.ktor.server.testing.ApplicationTestBuilder.createBorrowing(
        body: String = borrowingJson(quantity = 2),
    ): String {
        val response = client.post("/api/v1/borrowings") {
            memberActor()
            jsonBody(body)
        }
        assertEquals(HttpStatusCode.Created, response.status)
        return response.bodyAsText().extractFirstId()
    }

    private suspend fun io.ktor.server.testing.ApplicationTestBuilder.approvedReturnedBorrowing(quantity: Int): String {
        val borrowingId = createBorrowing(body = borrowingJson(quantity = quantity))
        assertEquals(HttpStatusCode.OK, client.post("/api/v1/borrowings/$borrowingId/approve") { adminActor() }.status)
        assertEquals(
            HttpStatusCode.Created,
            client.post("/api/v1/borrowings/$borrowingId/return-request") {
                memberActor()
                jsonBody(returnRequestJson(quantity = quantity))
            }.status,
        )
        return borrowingId
    }

    private fun io.ktor.client.request.HttpRequestBuilder.adminActor() {
        header(DevelopmentActorProvider.DEV_USER_ID_HEADER, TestFixture.ADMIN_ID.toString())
    }

    private fun io.ktor.client.request.HttpRequestBuilder.memberActor() {
        header(DevelopmentActorProvider.DEV_USER_ID_HEADER, TestFixture.MEMBER_ID.toString())
    }

    private fun io.ktor.client.request.HttpRequestBuilder.secondMemberActor() {
        header(DevelopmentActorProvider.DEV_USER_ID_HEADER, TestFixture.SECOND_MEMBER_ID.toString())
    }

    private fun io.ktor.client.request.HttpRequestBuilder.jsonBody(value: String) {
        contentType(ContentType.Application.Json)
        setBody(value)
    }

    private fun borrowingJson(
        quantity: Int,
        eventName: String = "Seminar Nasional",
        borrowDate: String = "2026-07-06",
        dueDate: String = "2026-07-08",
    ): String =
        """
        {
          "assetId": "${TestFixture.STAND_MIC_ASSET_ID}",
          "borrowerContact": "0812-3456-7890",
          "eventName": "$eventName",
          "quantity": $quantity,
          "borrowDate": "$borrowDate",
          "dueDate": "$dueDate",
          "notes": "Untuk panggung utama."
        }
        """.trimIndent()

    private fun returnRequestJson(
        quantity: Int,
        returnDate: String = "2026-07-08",
        condition: String = "GOOD",
    ): String =
        """
        {
          "returnDate": "$returnDate",
          "returnedQuantity": $quantity,
          "returnCondition": "$condition",
          "notes": "Barang lengkap."
        }
        """.trimIndent()

    private fun verifyReturnJson(quantity: Int, condition: String): String =
        """
        {
          "acceptedQuantity": $quantity,
          "finalCondition": "$condition",
          "notes": "Diterima."
        }
        """.trimIndent()
}

private class TestFixture {
    val activityLogs = FakeActivityLogRepository()
    val notifications = FakeNotificationRepository()
    val users = FakeUserRepository()
    val categories = FakeCategoryRepository()
    val assets = FakeAssetRepository(categories)
    val borrowings = FakeBorrowingRepository()
    private val transactionRunner = ImmediateTransactionRunner

    init {
        categories.assetCounter = { categoryId -> assets.countActiveByCategory(categoryId) }
        assets.activeBorrowingChecker = { assetId -> borrowings.hasActiveForAsset(assetId) }
    }

    fun dependencies(): ServerDependencies {
        val activityLogService = ActivityLogService(activityLogs)
        val notificationService = NotificationService(transactionRunner, notifications, users)
        val overdueService = OverdueService(borrowings)
        val config = ServerConfig(host = "0.0.0.0", port = 0, environment = "development")
        return ServerDependencies(
            config = config,
            dataSource = null,
            databaseHealthChecker = FakeDatabaseReadinessChecker,
            actorProvider = DevelopmentActorProvider(config, transactionRunner, users),
            categoryService = CategoryService(transactionRunner, categories, activityLogService),
            assetService = AssetService(transactionRunner, assets, categories, activityLogService),
            borrowingService = BorrowingService(
                transactionRunner = transactionRunner,
                borrowingRepository = borrowings,
                assetRepository = assets,
                userRepository = users,
                notificationService = notificationService,
                activityLogService = activityLogService,
                overdueService = overdueService,
            ),
            notificationService = notificationService,
        )
    }

    companion object {
        val ADMIN_ID: UUID = UUID.fromString("00000000-0000-0000-0000-000000000001")
        val MEMBER_ID: UUID = UUID.fromString("00000000-0000-0000-0000-000000000002")
        val SECOND_MEMBER_ID: UUID = UUID.fromString("00000000-0000-0000-0000-000000000003")
        val AUDIO_CATEGORY_ID: UUID = UUID.fromString("10000000-0000-0000-0000-000000000001")
        val ELECTRONIC_CATEGORY_ID: UUID = UUID.fromString("10000000-0000-0000-0000-000000000002")
        val STAND_MIC_ASSET_ID: UUID = UUID.fromString("20000000-0000-0000-0000-000000000001")
    }
}

private object ImmediateTransactionRunner : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> T): T = block()
}

private object FakeDatabaseReadinessChecker : DatabaseReadinessChecker {
    override fun isConnected(): Boolean = true
}

private class FakeUserRepository : UserRepository {
    private val users = mapOf(
        TestFixture.ADMIN_ID to UserRecord(TestFixture.ADMIN_ID, "Dimas Arya", "admin@kelotra.local", BackendUserRole.ADMIN),
        TestFixture.MEMBER_ID to UserRecord(TestFixture.MEMBER_ID, "Nadia Putri", "nadia@kelotra.local", BackendUserRole.MEMBER),
        TestFixture.SECOND_MEMBER_ID to UserRecord(TestFixture.SECOND_MEMBER_ID, "Raka Pratama", "raka@kelotra.local", BackendUserRole.MEMBER),
    )

    override suspend fun findActiveById(id: UUID): UserRecord? = users[id]
    override suspend fun findActiveAdmins(): List<UserRecord> = users.values.filter { it.role == BackendUserRole.ADMIN }
}

private class FakeCategoryRepository : CategoryRepository {
    var assetCounter: (UUID) -> Int = { 0 }
    private val categories = linkedMapOf(
        TestFixture.AUDIO_CATEGORY_ID to MutableCategory(
            CategoryRecord(TestFixture.AUDIO_CATEGORY_ID, "Audio", "Perangkat audio", "audio", NOW, NOW, 0),
        ),
        TestFixture.ELECTRONIC_CATEGORY_ID to MutableCategory(
            CategoryRecord(TestFixture.ELECTRONIC_CATEGORY_ID, "Elektronik", "Perangkat elektronik", "electronics", NOW, NOW, 0),
        ),
    )

    override suspend fun findAllActiveWithAssetCount(): List<CategoryRecord> =
        categories.values.filterNot { it.deleted }.map { it.record.copy(assetCount = assetCounter(it.record.id)) }

    override suspend fun findActiveById(id: UUID): CategoryRecord? =
        categories[id]?.takeUnless { it.deleted }?.let { it.record.copy(assetCount = assetCounter(id)) }

    override suspend fun existsActiveName(name: String, excludeId: UUID?): Boolean =
        categories.values.any { !it.deleted && it.record.name.equals(name, true) && it.record.id != excludeId }

    override suspend fun countActiveAssets(categoryId: UUID): Int = assetCounter(categoryId)

    override suspend fun create(input: CategoryInput, actorId: UUID): CategoryRecord {
        val id = UUID.randomUUID()
        val record = CategoryRecord(id, input.name, input.description, input.iconName, NOW, NOW, 0)
        categories[id] = MutableCategory(record)
        return record
    }

    override suspend fun update(id: UUID, input: CategoryInput, actorId: UUID): CategoryRecord? {
        val existing = categories[id]?.takeUnless { it.deleted } ?: return null
        val updated = existing.record.copy(name = input.name, description = input.description, iconName = input.iconName)
        categories[id] = MutableCategory(updated)
        return updated
    }

    override suspend fun softDelete(id: UUID, actorId: UUID): Boolean {
        val existing = categories[id]?.takeUnless { it.deleted } ?: return false
        existing.deleted = true
        return true
    }

    private data class MutableCategory(val record: CategoryRecord, var deleted: Boolean = false)
}

private class FakeAssetRepository(
    private val categoryRepository: FakeCategoryRepository,
) : AssetRepository {
    var activeBorrowingChecker: (UUID) -> Boolean = { false }
    private val assets = linkedMapOf(
        TestFixture.STAND_MIC_ASSET_ID to MutableAsset(
            AssetRecord(
                TestFixture.STAND_MIC_ASSET_ID,
                "Stand Mic",
                "AST-001",
                TestFixture.AUDIO_CATEGORY_ID,
                "Audio",
                12,
                8,
                BackendAssetCondition.GOOD,
                "Gudang Event",
                "Stand microphone",
                NOW,
                NOW,
            ),
        ),
    )

    override suspend fun findPage(query: AssetQuery): PagedResult<AssetRecord> {
        val rows = assets.values.filterNot { it.deleted }.map { it.record }
        return PagedResult(rows, query.page, query.pageSize, rows.size)
    }

    override suspend fun findActiveById(id: UUID): AssetRecord? =
        assets[id]?.takeUnless { it.deleted }?.record

    override suspend fun existsAssetCode(assetCode: String, excludeId: UUID?): Boolean =
        assets.values.any { it.record.assetCode.equals(assetCode, true) && it.record.id != excludeId }

    override suspend fun create(input: AssetInput, actorId: UUID): AssetRecord {
        val category = requireNotNull(categoryRepository.findActiveById(input.categoryId))
        val record = input.toRecord(UUID.randomUUID(), category.name)
        assets[record.id] = MutableAsset(record)
        return record
    }

    override suspend fun update(id: UUID, input: AssetInput, actorId: UUID): AssetRecord? {
        assets[id]?.takeUnless { it.deleted } ?: return null
        val category = requireNotNull(categoryRepository.findActiveById(input.categoryId))
        val record = input.toRecord(id, category.name)
        assets[id] = MutableAsset(record)
        return record
    }

    override suspend fun softDelete(id: UUID, actorId: UUID): Boolean {
        val existing = assets[id]?.takeUnless { it.deleted } ?: return false
        existing.deleted = true
        return true
    }

    override suspend fun hasActiveBorrowing(assetId: UUID): Boolean = activeBorrowingChecker(assetId)

    override suspend fun findInventoryForUpdate(assetId: UUID): AssetInventoryRecord? =
        findActiveById(assetId)?.let {
            AssetInventoryRecord(it.id, it.name, it.assetCode, it.totalQuantity, it.availableQuantity, it.condition)
        }

    override suspend fun decrementAvailableQuantity(assetId: UUID, quantity: Int): Boolean =
        updateAsset(assetId) { it.takeIf { it.availableQuantity >= quantity }?.copy(availableQuantity = it.availableQuantity - quantity) }

    override suspend fun applyReturnedGood(assetId: UUID, quantity: Int): Boolean =
        updateAsset(assetId) {
            it.takeIf { it.availableQuantity + quantity <= it.totalQuantity }
                ?.copy(availableQuantity = it.availableQuantity + quantity, condition = BackendAssetCondition.GOOD)
        }

    override suspend fun applyReturnedDamaged(assetId: UUID): Boolean =
        updateAsset(assetId) { it.copy(condition = BackendAssetCondition.DAMAGED) }

    override suspend fun applyReturnedLost(assetId: UUID, quantity: Int): Boolean =
        updateAsset(assetId) {
            val newTotal = it.totalQuantity - quantity
            it.takeIf { newTotal >= 0 && it.availableQuantity <= newTotal }
                ?.copy(totalQuantity = newTotal, condition = BackendAssetCondition.LOST)
        }

    fun countActiveByCategory(categoryId: UUID): Int =
        assets.values.count { !it.deleted && it.record.categoryId == categoryId }

    fun available(assetId: UUID): Int = requireNotNull(assets[assetId]).record.availableQuantity
    fun total(assetId: UUID): Int = requireNotNull(assets[assetId]).record.totalQuantity
    fun condition(assetId: UUID): BackendAssetCondition = requireNotNull(assets[assetId]).record.condition

    private fun updateAsset(assetId: UUID, update: (AssetRecord) -> AssetRecord?): Boolean {
        val existing = assets[assetId]?.takeUnless { it.deleted } ?: return false
        val updated = update(existing.record) ?: return false
        assets[assetId] = MutableAsset(updated)
        return true
    }

    private fun AssetInput.toRecord(id: UUID, categoryName: String): AssetRecord =
        AssetRecord(id, name, assetCode, categoryId, categoryName, totalQuantity, availableQuantity, condition, location, description, NOW, NOW)

    private data class MutableAsset(val record: AssetRecord, var deleted: Boolean = false)
}

private class FakeBorrowingRepository : BorrowingRepository {
    private val borrowings = linkedMapOf<UUID, BorrowingRecord>()
    private val returns = linkedMapOf<UUID, ReturnRequestRecord>()

    override suspend fun refreshOverdue(today: LocalDate): Int {
        var count = 0
        borrowings.replaceAll { _, borrowing ->
            if (
                borrowing.requestStatus == BackendBorrowRequestStatus.APPROVED &&
                borrowing.borrowingStatus == BackendBorrowingStatus.BORROWED &&
                borrowing.dueDate < today
            ) {
                count += 1
                borrowing.copy(borrowingStatus = BackendBorrowingStatus.OVERDUE)
            } else {
                borrowing
            }
        }
        return count
    }

    override suspend fun findPage(query: BorrowingQuery): PagedResult<BorrowingRecord> {
        val rows = borrowings.values
            .filter { query.borrowerId == null || it.borrowerId == query.borrowerId }
            .filter { query.requestStatus == null || it.requestStatus == query.requestStatus }
            .filter { query.borrowingStatus == null || it.borrowingStatus == query.borrowingStatus }
            .filter {
                query.search.isNullOrBlank() ||
                    it.borrowerName.contains(query.search, true) ||
                    it.eventName.contains(query.search, true) ||
                    it.assetName.contains(query.search, true) ||
                    it.assetCode.contains(query.search, true)
            }
            .map { it.withReturn() }
            .sortedByDescending { it.createdAt }
        return PagedResult(rows.drop((query.page - 1) * query.pageSize).take(query.pageSize), query.page, query.pageSize, rows.size)
    }

    override suspend fun findById(id: UUID): BorrowingRecord? = borrowings[id]?.withReturn()
    override suspend fun findByIdForUpdate(id: UUID): BorrowingRecord? = findById(id)

    override suspend fun hasActiveBorrowing(assetId: UUID, borrowerId: UUID): Boolean =
        borrowings.values.any {
            it.assetId == assetId &&
                it.borrowerId == borrowerId &&
                BorrowingStatusPolicy.isActive(it.requestStatus, it.borrowingStatus)
        }

    fun hasActiveForAsset(assetId: UUID): Boolean =
        borrowings.values.any { it.assetId == assetId && BorrowingStatusPolicy.isActive(it.requestStatus, it.borrowingStatus) }

    override suspend fun create(input: BorrowingInput, borrower: UserRecord): BorrowingRecord {
        val id = UUID.randomUUID()
        val record = BorrowingRecord(
            id = id,
            assetId = input.assetId,
            assetName = "Stand Mic",
            assetCode = "AST-001",
            borrowerId = borrower.id,
            borrowerName = borrower.name,
            borrowerContact = input.borrowerContact,
            eventName = input.eventName,
            quantity = input.quantity,
            borrowDate = input.borrowDate,
            dueDate = input.dueDate,
            requestStatus = BackendBorrowRequestStatus.PENDING,
            borrowingStatus = null,
            notes = input.notes,
            rejectionReason = null,
            approvedBy = null,
            approvedAt = null,
            rejectedBy = null,
            rejectedAt = null,
            createdAt = NOW,
            updatedAt = NOW,
        )
        borrowings[id] = record
        return record
    }

    override suspend fun approve(id: UUID, actorId: UUID): Boolean =
        updateBorrowing(id) {
            it.takeIf { it.requestStatus == BackendBorrowRequestStatus.PENDING }
                ?.copy(requestStatus = BackendBorrowRequestStatus.APPROVED, borrowingStatus = BackendBorrowingStatus.BORROWED, approvedBy = actorId, approvedAt = NOW)
        }

    override suspend fun reject(id: UUID, actorId: UUID, reason: String): Boolean =
        updateBorrowing(id) {
            it.takeIf { it.requestStatus == BackendBorrowRequestStatus.PENDING }
                ?.copy(requestStatus = BackendBorrowRequestStatus.REJECTED, borrowingStatus = null, rejectionReason = reason, rejectedBy = actorId, rejectedAt = NOW)
        }

    override suspend fun createReturnRequest(borrowingId: UUID, requestedBy: UUID, input: ReturnRequestInput): ReturnRequestRecord {
        val id = UUID.randomUUID()
        val record = ReturnRequestRecord(
            id = id,
            borrowingId = borrowingId,
            requestedBy = requestedBy,
            returnDate = input.returnDate,
            returnedQuantity = input.returnedQuantity,
            returnCondition = input.returnCondition,
            notes = input.notes,
            status = BackendReturnRequestStatus.PENDING,
            verifiedBy = null,
            verifiedAt = null,
            acceptedQuantity = null,
            finalCondition = null,
            verificationNotes = null,
            createdAt = NOW,
            updatedAt = NOW,
        )
        returns[id] = record
        return record
    }

    override suspend fun findPendingReturnRequestForUpdate(borrowingId: UUID): ReturnRequestRecord? =
        returns.values.firstOrNull { it.borrowingId == borrowingId && it.status == BackendReturnRequestStatus.PENDING }

    override suspend fun markReturnRequested(borrowingId: UUID): Boolean =
        updateBorrowing(borrowingId) {
            it.takeIf {
                it.requestStatus == BackendBorrowRequestStatus.APPROVED &&
                    it.borrowingStatus in setOf(BackendBorrowingStatus.BORROWED, BackendBorrowingStatus.OVERDUE)
            }?.copy(borrowingStatus = BackendBorrowingStatus.RETURN_REQUESTED)
        }

    override suspend fun verifyReturn(returnRequestId: UUID, actorId: UUID, input: VerifyReturnInput): Boolean {
        val existing = returns[returnRequestId]?.takeIf { it.status == BackendReturnRequestStatus.PENDING } ?: return false
        returns[returnRequestId] = existing.copy(
            status = BackendReturnRequestStatus.VERIFIED,
            verifiedBy = actorId,
            verifiedAt = NOW,
            acceptedQuantity = input.acceptedQuantity,
            finalCondition = input.finalCondition,
            verificationNotes = input.notes,
        )
        return true
    }

    override suspend fun markReturned(borrowingId: UUID): Boolean =
        updateBorrowing(borrowingId) {
            it.takeIf { it.requestStatus == BackendBorrowRequestStatus.APPROVED && it.borrowingStatus == BackendBorrowingStatus.RETURN_REQUESTED }
                ?.copy(borrowingStatus = BackendBorrowingStatus.RETURNED)
        }

    private fun BorrowingRecord.withReturn(): BorrowingRecord =
        copy(returnRequest = returns.values.firstOrNull { it.borrowingId == id })

    private fun updateBorrowing(id: UUID, update: (BorrowingRecord) -> BorrowingRecord?): Boolean {
        val updated = update(borrowings[id] ?: return false) ?: return false
        borrowings[id] = updated
        return true
    }
}

private class FakeNotificationRepository : NotificationRepository {
    private val notifications = linkedMapOf<UUID, NotificationRecord>()

    override suspend fun create(input: NotificationInput): NotificationRecord {
        val id = UUID.randomUUID()
        val record = NotificationRecord(id, input.userId, input.type, input.title, input.message, input.relatedAssetId, input.relatedBorrowingId, null, NOW)
        notifications[id] = record
        return record
    }

    override suspend fun createMany(inputs: List<NotificationInput>) {
        inputs.forEach { create(it) }
    }

    override suspend fun findPage(userId: UUID, page: Int, pageSize: Int): PagedResult<NotificationRecord> {
        val rows = notifications.values.filter { it.userId == userId }.toList()
        return PagedResult(rows.drop((page - 1) * pageSize).take(pageSize), page, pageSize, rows.size)
    }

    override suspend fun findById(id: UUID): NotificationRecord? = notifications[id]

    override suspend fun markRead(id: UUID, userId: UUID): Boolean {
        val existing = notifications[id]?.takeIf { it.userId == userId } ?: return false
        notifications[id] = existing.copy(readAt = existing.readAt ?: NOW)
        return true
    }

    fun hasFor(userId: UUID, type: BackendNotificationType): Boolean =
        notifications.values.any { it.userId == userId && it.type == type }
}

private class FakeActivityLogRepository : ActivityLogRepository {
    private val entries = mutableListOf<BackendActivityType>()

    override suspend fun create(
        actorId: UUID,
        type: BackendActivityType,
        description: String,
        relatedAssetId: UUID?,
        relatedBorrowingId: UUID?,
    ) {
        entries += type
    }

    fun has(type: BackendActivityType): Boolean = type in entries
}

private fun String.extractFirstId(): String =
    requireNotNull(Regex(""""id":"([^"]+)"""").find(this)).groupValues[1]

private const val NOW = "2026-07-06T00:00:00Z"

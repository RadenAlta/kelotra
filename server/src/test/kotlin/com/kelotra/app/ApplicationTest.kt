package com.kelotra.app

import com.kelotra.app.server.auth.DevelopmentActorProvider
import com.kelotra.app.server.config.ServerConfig
import com.kelotra.app.server.config.ServerDependencies
import com.kelotra.app.server.database.DatabaseReadinessChecker
import com.kelotra.app.server.model.AssetInput
import com.kelotra.app.server.model.AssetQuery
import com.kelotra.app.server.model.AssetRecord
import com.kelotra.app.server.model.BackendActivityType
import com.kelotra.app.server.model.BackendAssetAvailability
import com.kelotra.app.server.model.BackendAssetCondition
import com.kelotra.app.server.model.BackendUserRole
import com.kelotra.app.server.model.CategoryInput
import com.kelotra.app.server.model.CategoryRecord
import com.kelotra.app.server.model.PagedResult
import com.kelotra.app.server.model.UserRecord
import com.kelotra.app.server.repository.ActivityLogRepository
import com.kelotra.app.server.repository.AssetRepository
import com.kelotra.app.server.repository.CategoryRepository
import com.kelotra.app.server.repository.TransactionRunner
import com.kelotra.app.server.repository.UserRepository
import com.kelotra.app.server.service.ActivityLogService
import com.kelotra.app.server.service.AssetService
import com.kelotra.app.server.service.CategoryService
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ApplicationTest {
    @Test
    fun rootAndHealthSucceed() = testApplication {
        val fixture = TestFixture()
        application {
            configureKelotraServer(fixture.dependencies())
        }

        val root = client.get("/")
        assertEquals(HttpStatusCode.OK, root.status)
        assertEquals("Hello, Ktor!", root.bodyAsText())

        val health = client.get("/health")
        assertEquals(HttpStatusCode.OK, health.status)
        assertEquals("""{"status":"ok","service":"kelotra-server"}""", health.bodyAsText())
    }

    @Test
    fun databaseHealthSucceedsWhenCheckerIsConnected() = testApplication {
        val fixture = TestFixture()
        application {
            configureKelotraServer(fixture.dependencies())
        }

        val response = client.get("/health/db")
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("""{"status":"ok","database":"connected"}""", response.bodyAsText())
    }

    @Test
    fun memberCanReadCategoriesAndAssets() = testApplication {
        val fixture = TestFixture()
        application {
            configureKelotraServer(fixture.dependencies())
        }

        val categories = client.get("/api/v1/categories") {
            memberActor()
        }
        assertEquals(HttpStatusCode.OK, categories.status)
        assertTrue(categories.bodyAsText().contains("Audio"))

        val assets = client.get("/api/v1/assets") {
            memberActor()
        }
        assertEquals(HttpStatusCode.OK, assets.status)
        assertTrue(assets.bodyAsText().contains("Stand Mic"))
    }

    @Test
    fun memberCannotCreateCategoryOrAsset() = testApplication {
        val fixture = TestFixture()
        application {
            configureKelotraServer(fixture.dependencies())
        }

        val categoryResponse = client.post("/api/v1/categories") {
            memberActor()
            jsonBody("""{"name":"Dokumentasi"}""")
        }
        assertEquals(HttpStatusCode.Forbidden, categoryResponse.status)

        val assetResponse = client.post("/api/v1/assets") {
            memberActor()
            jsonBody(validAssetJson(assetCode = "AST-900"))
        }
        assertEquals(HttpStatusCode.Forbidden, assetResponse.status)
    }

    @Test
    fun adminCanCreateCategoryAndDuplicateNameReturnsConflict() = testApplication {
        val fixture = TestFixture()
        application {
            configureKelotraServer(fixture.dependencies())
        }

        val created = client.post("/api/v1/categories") {
            adminActor()
            jsonBody("""{"name":"Dokumentasi","description":"Peralatan dokumentasi","iconName":"camera"}""")
        }
        assertEquals(HttpStatusCode.Created, created.status)
        assertTrue(created.bodyAsText().contains("Dokumentasi"))

        val duplicate = client.post("/api/v1/categories") {
            adminActor()
            jsonBody("""{"name":"dokumentasi"}""")
        }
        assertEquals(HttpStatusCode.Conflict, duplicate.status)
        assertTrue(fixture.activityLogs.has(BackendActivityType.CATEGORY_CREATED))
    }

    @Test
    fun adminCanCreateAssetAndDuplicateCodeReturnsConflict() = testApplication {
        val fixture = TestFixture()
        application {
            configureKelotraServer(fixture.dependencies())
        }

        val created = client.post("/api/v1/assets") {
            adminActor()
            jsonBody(validAssetJson(assetCode = "AST-901"))
        }
        assertEquals(HttpStatusCode.Created, created.status)
        assertTrue(created.bodyAsText().contains("Kamera Sony"))

        val duplicate = client.post("/api/v1/assets") {
            adminActor()
            jsonBody(validAssetJson(assetCode = "AST-901"))
        }
        assertEquals(HttpStatusCode.Conflict, duplicate.status)
        assertTrue(fixture.activityLogs.has(BackendActivityType.ASSET_CREATED))
    }

    @Test
    fun assetAvailableQuantityCannotExceedTotalQuantity() = testApplication {
        val fixture = TestFixture()
        application {
            configureKelotraServer(fixture.dependencies())
        }

        val response = client.post("/api/v1/assets") {
            adminActor()
            jsonBody(validAssetJson(assetCode = "AST-902", totalQuantity = 2, availableQuantity = 3))
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertTrue(response.bodyAsText().contains("VALIDATION_ERROR"))
    }

    @Test
    fun categoryInUseCannotBeDeleted() = testApplication {
        val fixture = TestFixture()
        application {
            configureKelotraServer(fixture.dependencies())
        }

        val response = client.delete("/api/v1/categories/${TestFixture.AUDIO_CATEGORY_ID}") {
            adminActor()
        }

        assertEquals(HttpStatusCode.Conflict, response.status)
        assertTrue(response.bodyAsText().contains("assetCount"))
    }

    @Test
    fun softDeletedAssetDoesNotAppearInList() = testApplication {
        val fixture = TestFixture()
        application {
            configureKelotraServer(fixture.dependencies())
        }

        val deleteResponse = client.delete("/api/v1/assets/${TestFixture.STAND_MIC_ASSET_ID}") {
            adminActor()
        }
        assertEquals(HttpStatusCode.OK, deleteResponse.status)

        val assets = client.get("/api/v1/assets") {
            adminActor()
        }
        assertFalse(assets.bodyAsText().contains("Stand Mic"))
        assertTrue(fixture.activityLogs.has(BackendActivityType.ASSET_DELETED))
    }

    @Test
    fun activityLogIsCreatedForCategoryAndAssetUpdateDelete() = testApplication {
        val fixture = TestFixture()
        application {
            configureKelotraServer(fixture.dependencies())
        }

        val categoryId = TestFixture.ELECTRONIC_CATEGORY_ID
        val categoryUpdate = client.put("/api/v1/categories/$categoryId") {
            adminActor()
            jsonBody("""{"name":"Elektronik","description":"Updated","iconName":"electronics"}""")
        }
        assertEquals(HttpStatusCode.OK, categoryUpdate.status)

        val categoryDelete = client.delete("/api/v1/categories/$categoryId") {
            adminActor()
        }
        assertEquals(HttpStatusCode.OK, categoryDelete.status)

        val assetId = TestFixture.STAND_MIC_ASSET_ID
        val assetUpdate = client.put("/api/v1/assets/$assetId") {
            adminActor()
            jsonBody(validAssetJson(assetCode = "AST-001", name = "Stand Mic Pro"))
        }
        assertEquals(HttpStatusCode.OK, assetUpdate.status)

        val assetDelete = client.delete("/api/v1/assets/$assetId") {
            adminActor()
        }
        assertEquals(HttpStatusCode.OK, assetDelete.status)

        assertTrue(fixture.activityLogs.has(BackendActivityType.CATEGORY_UPDATED))
        assertTrue(fixture.activityLogs.has(BackendActivityType.CATEGORY_DELETED))
        assertTrue(fixture.activityLogs.has(BackendActivityType.ASSET_UPDATED))
        assertTrue(fixture.activityLogs.has(BackendActivityType.ASSET_DELETED))
    }

    private fun io.ktor.client.request.HttpRequestBuilder.adminActor() {
        header(DevelopmentActorProvider.DEV_USER_ID_HEADER, TestFixture.ADMIN_ID.toString())
    }

    private fun io.ktor.client.request.HttpRequestBuilder.memberActor() {
        header(DevelopmentActorProvider.DEV_USER_ID_HEADER, TestFixture.MEMBER_ID.toString())
    }

    private fun io.ktor.client.request.HttpRequestBuilder.jsonBody(value: String) {
        contentType(ContentType.Application.Json)
        setBody(value)
    }

    private fun validAssetJson(
        assetCode: String,
        name: String = "Kamera Sony",
        totalQuantity: Int = 5,
        availableQuantity: Int = 5,
    ): String =
        """
        {
          "name": "$name",
          "assetCode": "$assetCode",
          "categoryId": "${TestFixture.AUDIO_CATEGORY_ID}",
          "totalQuantity": $totalQuantity,
          "availableQuantity": $availableQuantity,
          "condition": "GOOD",
          "location": "Ruang Media",
          "description": "Kamera untuk dokumentasi"
        }
        """.trimIndent()
}

private class TestFixture {
    val activityLogs = FakeActivityLogRepository()
    private val transactionRunner = ImmediateTransactionRunner
    private val users = FakeUserRepository()
    private val categories = FakeCategoryRepository()
    private val assets = FakeAssetRepository(categories)

    init {
        categories.assetCounter = { categoryId -> assets.countActiveByCategory(categoryId) }
    }

    fun dependencies(): ServerDependencies {
        val activityLogService = ActivityLogService(activityLogs)
        val config = ServerConfig(host = "0.0.0.0", port = 0, environment = "development")
        return ServerDependencies(
            config = config,
            dataSource = null,
            databaseHealthChecker = FakeDatabaseReadinessChecker,
            actorProvider = DevelopmentActorProvider(config, transactionRunner, users),
            categoryService = CategoryService(transactionRunner, categories, activityLogService),
            assetService = AssetService(transactionRunner, assets, categories, activityLogService),
        )
    }

    companion object {
        val ADMIN_ID: UUID = UUID.fromString("00000000-0000-0000-0000-000000000001")
        val MEMBER_ID: UUID = UUID.fromString("00000000-0000-0000-0000-000000000002")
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
        TestFixture.ADMIN_ID to UserRecord(
            id = TestFixture.ADMIN_ID,
            name = "Dimas Arya",
            email = "admin@kelotra.local",
            role = BackendUserRole.ADMIN,
        ),
        TestFixture.MEMBER_ID to UserRecord(
            id = TestFixture.MEMBER_ID,
            name = "Nadia Putri",
            email = "nadia@kelotra.local",
            role = BackendUserRole.MEMBER,
        ),
    )

    override suspend fun findActiveById(id: UUID): UserRecord? = users[id]
}

private class FakeCategoryRepository : CategoryRepository {
    var assetCounter: (UUID) -> Int = { 0 }
    private val categories = linkedMapOf(
        TestFixture.AUDIO_CATEGORY_ID to MutableCategory(
            CategoryRecord(
                id = TestFixture.AUDIO_CATEGORY_ID,
                name = "Audio",
                description = "Perangkat audio",
                iconName = "audio",
                createdAt = NOW,
                updatedAt = NOW,
                assetCount = 0,
            ),
        ),
        TestFixture.ELECTRONIC_CATEGORY_ID to MutableCategory(
            CategoryRecord(
                id = TestFixture.ELECTRONIC_CATEGORY_ID,
                name = "Elektronik",
                description = "Perangkat elektronik",
                iconName = "electronics",
                createdAt = NOW,
                updatedAt = NOW,
                assetCount = 0,
            ),
        ),
    )

    override suspend fun findAllActiveWithAssetCount(): List<CategoryRecord> =
        categories.values
            .filterNot { it.deleted }
            .map { it.record.copy(assetCount = assetCounter(it.record.id)) }
            .sortedBy { it.name.lowercase() }

    override suspend fun findActiveById(id: UUID): CategoryRecord? =
        categories[id]
            ?.takeUnless { it.deleted }
            ?.let { it.record.copy(assetCount = assetCounter(id)) }

    override suspend fun existsActiveName(name: String, excludeId: UUID?): Boolean =
        categories.values.any {
            !it.deleted &&
                it.record.name.equals(name, ignoreCase = true) &&
                it.record.id != excludeId
        }

    override suspend fun countActiveAssets(categoryId: UUID): Int = assetCounter(categoryId)

    override suspend fun create(input: CategoryInput, actorId: UUID): CategoryRecord {
        val id = UUID.nameUUIDFromBytes(input.name.lowercase().toByteArray())
        val record = CategoryRecord(
            id = id,
            name = input.name,
            description = input.description,
            iconName = input.iconName,
            createdAt = NOW,
            updatedAt = NOW,
            assetCount = 0,
        )
        categories[id] = MutableCategory(record)
        return record
    }

    override suspend fun update(id: UUID, input: CategoryInput, actorId: UUID): CategoryRecord? {
        val existing = categories[id]?.takeUnless { it.deleted } ?: return null
        val updated = existing.record.copy(
            name = input.name,
            description = input.description,
            iconName = input.iconName,
            updatedAt = NOW,
            assetCount = assetCounter(id),
        )
        categories[id] = MutableCategory(updated)
        return updated
    }

    override suspend fun softDelete(id: UUID, actorId: UUID): Boolean {
        val existing = categories[id]?.takeUnless { it.deleted } ?: return false
        existing.deleted = true
        return true
    }

    private data class MutableCategory(
        val record: CategoryRecord,
        var deleted: Boolean = false,
    )
}

private class FakeAssetRepository(
    private val categoryRepository: FakeCategoryRepository,
) : AssetRepository {
    private val assets = linkedMapOf(
        TestFixture.STAND_MIC_ASSET_ID to MutableAsset(
            AssetRecord(
                id = TestFixture.STAND_MIC_ASSET_ID,
                name = "Stand Mic",
                assetCode = "AST-001",
                categoryId = TestFixture.AUDIO_CATEGORY_ID,
                categoryName = "Audio",
                totalQuantity = 12,
                availableQuantity = 8,
                condition = BackendAssetCondition.GOOD,
                location = "Gudang Event",
                description = "Stand microphone",
                createdAt = NOW,
                updatedAt = NOW,
            ),
        ),
    )

    override suspend fun findPage(query: AssetQuery): PagedResult<AssetRecord> {
        val filtered = assets.values
            .filterNot { it.deleted }
            .map { it.record }
            .filter { asset ->
                query.search.isNullOrBlank() ||
                    asset.name.contains(query.search, ignoreCase = true) ||
                    asset.assetCode.contains(query.search, ignoreCase = true)
            }
            .filter { query.categoryId == null || it.categoryId == query.categoryId }
            .filter { query.condition == null || it.condition == query.condition }
            .filter {
                when (query.availability) {
                    BackendAssetAvailability.ALL -> true
                    BackendAssetAvailability.AVAILABLE -> it.availableQuantity > 0
                    BackendAssetAvailability.UNAVAILABLE -> it.availableQuantity == 0
                }
            }
        val pageItems = filtered.drop((query.page - 1) * query.pageSize).take(query.pageSize)
        return PagedResult(pageItems, query.page, query.pageSize, filtered.size)
    }

    override suspend fun findActiveById(id: UUID): AssetRecord? =
        assets[id]?.takeUnless { it.deleted }?.record

    override suspend fun existsAssetCode(assetCode: String, excludeId: UUID?): Boolean =
        assets.values.any {
            it.record.assetCode.equals(assetCode, ignoreCase = true) &&
                it.record.id != excludeId
        }

    override suspend fun create(input: AssetInput, actorId: UUID): AssetRecord {
        val id = UUID.nameUUIDFromBytes(input.assetCode.lowercase().toByteArray())
        val category = requireNotNull(categoryRepository.findActiveById(input.categoryId))
        val record = input.toRecord(id, category.name)
        assets[id] = MutableAsset(record)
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

    override suspend fun hasActiveBorrowing(assetId: UUID): Boolean = false

    fun countActiveByCategory(categoryId: UUID): Int =
        assets.values.count { !it.deleted && it.record.categoryId == categoryId }

    private fun AssetInput.toRecord(id: UUID, categoryName: String): AssetRecord =
        AssetRecord(
            id = id,
            name = name,
            assetCode = assetCode,
            categoryId = categoryId,
            categoryName = categoryName,
            totalQuantity = totalQuantity,
            availableQuantity = availableQuantity,
            condition = condition,
            location = location,
            description = description,
            createdAt = NOW,
            updatedAt = NOW,
        )

    private data class MutableAsset(
        val record: AssetRecord,
        var deleted: Boolean = false,
    )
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

private const val NOW = "2026-07-06T00:00:00Z"

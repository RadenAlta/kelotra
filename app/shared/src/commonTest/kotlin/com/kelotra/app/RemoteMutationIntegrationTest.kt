package com.kelotra.app

import com.kelotra.app.core.config.ApiConfig
import com.kelotra.app.core.date.parseDisplayDateToIso
import com.kelotra.app.data.InMemoryInventoryRepository
import com.kelotra.app.data.RepositoryResult
import com.kelotra.app.data.persistence.NoOpKelotraPersistence
import com.kelotra.app.data.remote.network.ApiError
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.network.KelotraApiClient
import com.kelotra.app.data.remote.network.KelotraHttpClientFactory
import com.kelotra.app.data.remote.repository.ApiAssetRepository
import com.kelotra.app.data.remote.repository.ApiBorrowingRepository
import com.kelotra.app.data.remote.repository.ApiCategoryRepository
import com.kelotra.app.data.remote.repository.ApiNotificationRepository
import com.kelotra.app.data.remote.session.ApiSession
import com.kelotra.app.data.remote.session.ApiSessionStorage
import com.kelotra.app.data.remote.session.ApiSessionUser
import com.kelotra.app.data.remote.session.InMemoryApiSessionStorage
import com.kelotra.app.data.remote.source.ApiAssetDataSource
import com.kelotra.app.data.remote.source.ApiBorrowingDataSource
import com.kelotra.app.data.remote.source.ApiCategoryDataSource
import com.kelotra.app.data.remote.source.ApiNotificationDataSource
import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.BorrowingRequestFormData
import com.kelotra.app.domain.model.ReturnRequestFormData
import com.kelotra.app.domain.model.ReturnVerificationFormData
import com.kelotra.app.domain.model.UserRole
import com.kelotra.app.domain.validation.AssetFormData
import com.kelotra.app.domain.validation.CategoryFormData
import com.kelotra.app.presentation.remote.RemoteMutationValidator
import com.kelotra.app.presentation.remote.toRemoteUserMessage
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.http.content.OutgoingContent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RemoteMutationIntegrationTest {
    @Test
    fun adminCreateCategoryCallsEndpointAndCanRefreshCategories() = runTest {
        val calls = mutableListOf<Pair<HttpMethod, String>>()
        val repository = ApiCategoryRepository(
            ApiCategoryDataSource(
                mockClient { request ->
                    calls += request.method to request.url.encodedPath
                    when (request.url.encodedPath) {
                        "/api/v1/categories" -> if (request.method == HttpMethod.Post) {
                            respondJson(categoryJson("cat-new", "Dokumentasi"))
                        } else {
                            respondJson(categoriesJson())
                        }
                        else -> respondNotFound()
                    }
                },
            ),
        )

        assertIs<ApiResult.Success<*>>(repository.createCategory(CategoryFormData("Dokumentasi", "Arsip", "folder")))
        assertIs<ApiResult.Success<*>>(repository.getCategories())

        assertEquals(
            listOf(
                HttpMethod.Post to "/api/v1/categories",
                HttpMethod.Get to "/api/v1/categories",
            ),
            calls,
        )
    }

    @Test
    fun memberCreateCategoryForbiddenMapsToAccessDenied() = runTest {
        val repository = ApiCategoryRepository(
            ApiCategoryDataSource(
                mockClient {
                    respondError(HttpStatusCode.Forbidden, "FORBIDDEN")
                },
            ),
        )

        val result = repository.createCategory(CategoryFormData("Rahasia", "", "lock"))

        val error = assertIs<ApiResult.Failure>(result).error
        assertIs<ApiError.Forbidden>(error)
        assertEquals("Akses tidak diizinkan.", error.toRemoteUserMessage().message)
    }

    @Test
    fun adminCreateAssetCallsEndpointAndCanRefreshAssets() = runTest {
        val calls = mutableListOf<Pair<HttpMethod, String>>()
        val repository = ApiAssetRepository(
            ApiAssetDataSource(
                mockClient { request ->
                    calls += request.method to request.url.encodedPath
                    when (request.url.encodedPath) {
                        "/api/v1/assets" -> if (request.method == HttpMethod.Post) {
                            respondJson(assetJson("asset-new", "AST-999"))
                        } else {
                            respondJson(assetsPageJson())
                        }
                        else -> respondNotFound()
                    }
                },
            ),
        )

        assertIs<ApiResult.Success<*>>(repository.createAsset(validAssetForm()))
        assertIs<ApiResult.Success<*>>(repository.getAssets())

        assertEquals(
            listOf(
                HttpMethod.Post to "/api/v1/assets",
                HttpMethod.Get to "/api/v1/assets",
            ),
            calls,
        )
    }

    @Test
    fun assetValidationRejectsAvailableQuantityGreaterThanTotal() {
        val form = validAssetForm().copy(
            quantity = 2,
            availableQuantity = 3,
        )

        val result = RemoteMutationValidator.validateAsset(form)

        assertFalse(result.isValid)
        assertEquals("Jumlah tersedia tidak boleh melebihi total.", result.errors["availableQuantity"])
    }

    @Test
    fun deleteAssetConflictMapsToPopupMessage() = runTest {
        val repository = ApiAssetRepository(
            ApiAssetDataSource(
                mockClient {
                    respondError(HttpStatusCode.Conflict, "ACTIVE_BORROWING_EXISTS")
                },
            ),
        )

        val result = repository.deleteAsset("asset-1")

        val message = assertIs<ApiResult.Failure>(result).error.toRemoteUserMessage()
        assertEquals("Anda masih memiliki pengajuan atau peminjaman aktif untuk aset ini.", message.message)
    }

    @Test
    fun memberCreateBorrowingCallsEndpointAndCanRefreshMyBorrowings() = runTest {
        val calls = mutableListOf<Pair<HttpMethod, String>>()
        var requestBody = ""
        val repository = ApiBorrowingRepository(
            ApiBorrowingDataSource(
                mockClient { request ->
                    calls += request.method to request.url.encodedPath
                    when (request.url.encodedPath) {
                        "/api/v1/borrowings" -> {
                            requestBody = request.bodyText()
                            respondJson(borrowingJson())
                        }
                        "/api/v1/borrowings/me" -> respondJson(borrowingsPageJson())
                        else -> respondNotFound()
                    }
                },
            ),
        )

        val form = validBorrowingForm().copy(
            borrowDate = parseDisplayDateToIso("09-07-2026").orEmpty(),
            dueDate = parseDisplayDateToIso("11-07-2026").orEmpty(),
        )
        assertIs<ApiResult.Success<*>>(repository.createBorrowing(form))
        assertIs<ApiResult.Success<*>>(repository.getMyBorrowings())

        assertEquals(
            listOf(
                HttpMethod.Post to "/api/v1/borrowings",
                HttpMethod.Get to "/api/v1/borrowings/me",
            ),
            calls,
        )
        assertTrue(requestBody.contains("\"borrowDate\":\"2026-07-09\""))
        assertTrue(requestBody.contains("\"dueDate\":\"2026-07-11\""))
    }

    @Test
    fun duplicateBorrowingAndInsufficientStockErrorsMapToRequiredMessages() {
        val duplicate = ApiError.ActiveBorrowingExists("duplicate", 409, "ACTIVE_BORROWING_EXISTS").toRemoteUserMessage()
        val insufficient = ApiError.InsufficientStock("stock", 422, "INSUFFICIENT_STOCK").toRemoteUserMessage()

        assertEquals("Anda masih memiliki pengajuan atau peminjaman aktif untuk aset ini.", duplicate.message)
        assertEquals("Stok aset tidak mencukupi.", insufficient.message)
    }

    @Test
    fun approveBorrowingCallsEndpointAndRefreshesRelatedReads() = runTest {
        val calls = mutableListOf<Pair<HttpMethod, String>>()
        val borrowingRepository = ApiBorrowingRepository(ApiBorrowingDataSource(mockClientForBorrowingAndReads(calls)))
        val assetRepository = ApiAssetRepository(ApiAssetDataSource(mockClientForBorrowingAndReads(calls)))

        assertIs<ApiResult.Success<*>>(borrowingRepository.approveBorrowing("borrowing-1"))
        assertIs<ApiResult.Success<*>>(borrowingRepository.getAdminBorrowings())
        assertIs<ApiResult.Success<*>>(assetRepository.getAssets())

        assertTrue(calls.contains(HttpMethod.Post to "/api/v1/borrowings/borrowing-1/approve"))
        assertTrue(calls.contains(HttpMethod.Get to "/api/v1/borrowings"))
        assertTrue(calls.contains(HttpMethod.Get to "/api/v1/assets"))
    }

    @Test
    fun rejectBorrowingRequiresReason() {
        val result = RemoteMutationValidator.validateReject("")

        assertFalse(result.isValid)
        assertEquals("Alasan penolakan wajib diisi.", result.errors[RemoteMutationValidator.FIELD_REJECTION_REASON])
    }

    @Test
    fun returnRequestCallsEndpointAndDuplicateReturnMapsCorrectly() = runTest {
        val calls = mutableListOf<Pair<HttpMethod, String>>()
        var requestBody = ""
        val repository = ApiBorrowingRepository(
            ApiBorrowingDataSource(
                mockClient { request ->
                    calls += request.method to request.url.encodedPath
                    when (request.url.encodedPath) {
                        "/api/v1/borrowings/borrowing-1/return-request" -> {
                            requestBody = request.bodyText()
                            respondJson(borrowingJson(borrowingStatus = "RETURN_REQUESTED"))
                        }
                        "/api/v1/borrowings/me" -> respondJson(borrowingsPageJson())
                        else -> respondNotFound()
                    }
                },
            ),
        )

        val form = validReturnRequest().copy(
            returnDate = parseDisplayDateToIso("10-07-2026").orEmpty(),
        )
        assertIs<ApiResult.Success<*>>(repository.createReturnRequest("borrowing-1", form))
        assertIs<ApiResult.Success<*>>(repository.getMyBorrowings())

        val duplicate = ApiError.ActiveReturnExists("duplicate", 409, "ACTIVE_RETURN_EXISTS").toRemoteUserMessage()
        assertEquals("Pengajuan pengembalian untuk peminjaman ini sudah ada.", duplicate.message)
        assertTrue(calls.contains(HttpMethod.Post to "/api/v1/borrowings/borrowing-1/return-request"))
        assertTrue(requestBody.contains("\"returnDate\":\"2026-07-10\""))
    }

    @Test
    fun verifyReturnGoodDamagedLostCallsEndpointAndCanRefreshAssets() = runTest {
        val calls = mutableListOf<Pair<HttpMethod, String>>()
        val requestBodies = mutableListOf<String>()
        val borrowingRepository = ApiBorrowingRepository(
            ApiBorrowingDataSource(mockClientForBorrowingAndReads(calls, requestBodies)),
        )
        val assetRepository = ApiAssetRepository(ApiAssetDataSource(mockClientForBorrowingAndReads(calls)))

        listOf(AssetCondition.GOOD, AssetCondition.DAMAGED, AssetCondition.LOST).forEach { condition ->
            assertIs<ApiResult.Success<*>>(
                borrowingRepository.verifyReturn(
                    "borrowing-1",
                    ReturnVerificationFormData(
                        acceptedQuantity = 2,
                        returnCondition = condition,
                        notes = "Verifikasi ${condition.name}",
                    ),
                ),
            )
        }
        assertIs<ApiResult.Success<*>>(assetRepository.getAssets())

        assertEquals(3, calls.count { it == HttpMethod.Post to "/api/v1/borrowings/borrowing-1/verify-return" })
        assertTrue(calls.contains(HttpMethod.Get to "/api/v1/assets"))
        assertEquals(
            listOf("GOOD", "DAMAGED", "LOST"),
            requestBodies.map { body ->
                when {
                    body.contains("\"finalCondition\":\"GOOD\"") -> "GOOD"
                    body.contains("\"finalCondition\":\"DAMAGED\"") -> "DAMAGED"
                    body.contains("\"finalCondition\":\"LOST\"") -> "LOST"
                    else -> "UNKNOWN"
                }
            },
        )
    }

    @Test
    fun markNotificationReadCallsEndpoint() = runTest {
        val calls = mutableListOf<Pair<HttpMethod, String>>()
        val repository = ApiNotificationRepository(
            ApiNotificationDataSource(
                mockClient { request ->
                    calls += request.method to request.url.encodedPath
                    respondJson("""{"read": true}""")
                },
            ),
        )

        val result = repository.markNotificationRead("notification-1")

        assertIs<ApiResult.Success<*>>(result)
        assertEquals(listOf(HttpMethod.Post to "/api/v1/notifications/notification-1/read"), calls)
    }

    @Test
    fun tokenExpiredMutationErrorRequestsSessionExpiredFlow() {
        val message = ApiError.TokenExpired("expired", 401, "TOKEN_EXPIRED").toRemoteUserMessage()

        assertTrue(message.sessionExpired)
        assertEquals("Silakan masuk kembali untuk melanjutkan.", message.message)
    }

    @Test
    fun localDemoMutationStillUsesInMemoryRepository() {
        val repository = InMemoryInventoryRepository(
            persistence = NoOpKelotraPersistence,
            loadPersistedState = false,
        )

        val result = repository.createCategory(CategoryFormData("Dokumen", "Arsip kegiatan", "folder"))

        assertIs<RepositoryResult.Success<*>>(result)
        assertTrue(repository.getCategories().any { it.name == "Dokumen" })
    }

    @Test
    fun serverMutationDoesNotTouchLocalDemoRoleOrPersistence() = runTest {
        val localRepository = InMemoryInventoryRepository(
            persistence = NoOpKelotraPersistence,
            loadPersistedState = false,
        )
        localRepository.setCurrentUserRole(UserRole.ADMIN)
        val remoteRepository = ApiAssetRepository(
            ApiAssetDataSource(
                mockClient {
                    respondJson(assetJson("asset-remote", "AST-777"))
                },
            ),
        )

        val result = remoteRepository.createAsset(validAssetForm(assetCode = "AST-777"))

        assertIs<ApiResult.Success<*>>(result)
        assertEquals(UserRole.ADMIN, localRepository.getCurrentUserRole())
    }

    @Test
    fun doubleSubmitGuardPatternPreventsSecondRequestWhileSubmitting() {
        var isSubmitting = false
        var requestCount = 0

        fun submitOnce() {
            if (isSubmitting) return
            isSubmitting = true
            requestCount += 1
        }

        submitOnce()
        submitOnce()

        assertEquals(1, requestCount)
    }

    private fun mockClientForBorrowingAndReads(
        calls: MutableList<Pair<HttpMethod, String>>,
        requestBodies: MutableList<String> = mutableListOf(),
    ): KelotraApiClient =
        mockClient { request ->
            calls += request.method to request.url.encodedPath
            when (request.url.encodedPath) {
                "/api/v1/borrowings/borrowing-1/approve" -> respondJson(borrowingJson())
                "/api/v1/borrowings/borrowing-1/verify-return" -> {
                    requestBodies += request.bodyText()
                    respondJson(borrowingJson(borrowingStatus = "RETURNED"))
                }
                "/api/v1/borrowings" -> respondJson(borrowingsPageJson())
                "/api/v1/assets" -> respondJson(assetsPageJson())
                else -> respondNotFound()
            }
        }

    private fun validAssetForm(assetCode: String = "AST-999"): AssetFormData =
        AssetFormData(
            name = "Speaker Portable",
            assetCode = assetCode,
            categoryId = "cat-audio",
            categoryName = "Audio",
            quantity = 5,
            availableQuantity = 5,
            condition = AssetCondition.GOOD,
            location = "Gudang Utama",
            description = "Speaker untuk kegiatan.",
        )

    private fun validBorrowingForm(): BorrowingRequestFormData =
        BorrowingRequestFormData(
            borrowerId = "user-member",
            borrowerName = "Nadia Putri",
            borrowerContact = "081234567890",
            eventName = "Seminar",
            assetId = "asset-1",
            quantity = 2,
            borrowDate = "2026-07-08",
            dueDate = "2026-07-10",
            notes = "Untuk panggung.",
        )

    private fun validReturnRequest(): ReturnRequestFormData =
        ReturnRequestFormData(
            returnDate = "2026-07-10",
            returnedQuantity = 2,
            returnCondition = AssetCondition.GOOD,
            notes = "Selesai digunakan.",
        )

    private fun mockClient(
        storage: ApiSessionStorage = InMemoryApiSessionStorage(activeSession()),
        handler: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): KelotraApiClient {
        val config = ApiConfig(
            baseUrl = "http://127.0.0.1:8091",
            connectTimeoutMillis = 0,
            requestTimeoutMillis = 0,
        )
        val engine = MockEngine(handler)
        return KelotraApiClient(
            config = config,
            sessionStorage = storage,
            httpClient = KelotraHttpClientFactory.create(engine, config),
        )
    }

    private fun MockRequestHandleScope.respondJson(
        content: String,
        statusCode: HttpStatusCode = HttpStatusCode.OK,
        headers: Headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
    ): HttpResponseData =
        respond(content.trimIndent(), statusCode, headers)

    private fun MockRequestHandleScope.respondError(
        statusCode: HttpStatusCode,
        code: String,
    ): HttpResponseData =
        respondJson(
            """
            {
              "error": {
                "code": "$code",
                "message": "Request gagal.",
                "details": {}
              }
            }
            """,
            statusCode = statusCode,
        )

    private fun MockRequestHandleScope.respondNotFound(): HttpResponseData =
        respondError(HttpStatusCode.NotFound, "NOT_FOUND")

    private fun HttpRequestData.bodyText(): String =
        (body as OutgoingContent.ByteArrayContent).bytes().decodeToString()

    private fun categoryJson(id: String, name: String): String =
        """
        {
          "id": "$id",
          "name": "$name",
          "description": "Kategori server",
          "iconName": "category",
          "assetCount": 0,
          "createdAt": "2026-07-08T08:00:00Z",
          "updatedAt": "2026-07-08T08:00:00Z"
        }
        """

    private fun categoriesJson(): String =
        """
        [
          ${categoryJson("cat-audio", "Audio")}
        ]
        """

    private fun assetJson(id: String = "asset-1", code: String = "AST-001"): String =
        """
        {
          "id": "$id",
          "name": "Stand Mic",
          "assetCode": "$code",
          "categoryId": "cat-audio",
          "categoryName": "Audio",
          "totalQuantity": 12,
          "availableQuantity": 8,
          "condition": "GOOD",
          "location": "Gudang Utama",
          "description": "Stand mic acara",
          "createdAt": "2026-07-08T08:00:00Z",
          "updatedAt": "2026-07-08T08:00:00Z"
        }
        """

    private fun assetsPageJson(): String =
        """
        {
          "items": [${assetJson()}],
          "pagination": {
            "page": 1,
            "pageSize": 20,
            "totalItems": 1,
            "totalPages": 1
          }
        }
        """

    private fun borrowingJson(
        requestStatus: String = "APPROVED",
        borrowingStatus: String = "BORROWED",
    ): String =
        """
        {
          "id": "borrowing-1",
          "assetId": "asset-1",
          "assetName": "Stand Mic",
          "assetCode": "AST-001",
          "borrowerId": "user-member",
          "borrowerName": "Nadia Putri",
          "borrowerContact": "081234567890",
          "eventName": "Seminar",
          "quantity": 2,
          "borrowDate": "2026-07-08",
          "dueDate": "2026-07-10",
          "requestStatus": "$requestStatus",
          "borrowingStatus": "$borrowingStatus",
          "notes": "Untuk panggung.",
          "rejectionReason": null,
          "approvedBy": "user-admin",
          "approvedAt": "2026-07-08T09:00:00Z",
          "rejectedBy": null,
          "rejectedAt": null,
          "createdAt": "2026-07-08T08:00:00Z",
          "updatedAt": "2026-07-08T09:00:00Z",
          "returnRequest": null
        }
        """

    private fun borrowingsPageJson(): String =
        """
        {
          "items": [${borrowingJson()}],
          "pagination": {
            "page": 1,
            "pageSize": 20,
            "totalItems": 1,
            "totalPages": 1
          }
        }
        """

    private fun activeSession(): ApiSession =
        ApiSession(
            token = "active-token",
            tokenType = "Bearer",
            expiresAtEpochMillis = 4_102_444_800_000,
            user = ApiSessionUser(
                id = "user-member",
                name = "Nadia Putri",
                email = "nadia@kelotra.local",
                role = "MEMBER",
                unit = "Kepanitiaan",
                contact = "081234567890",
            ),
        )
}

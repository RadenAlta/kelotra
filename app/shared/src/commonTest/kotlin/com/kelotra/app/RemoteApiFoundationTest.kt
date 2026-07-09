package com.kelotra.app

import com.kelotra.app.core.config.ApiConfig
import com.kelotra.app.core.config.KelotraDataMode
import com.kelotra.app.data.InMemoryInventoryRepository
import com.kelotra.app.data.KelotraAppContainer
import com.kelotra.app.data.KelotraRepositoryState
import com.kelotra.app.data.persistence.KelotraPersistence
import com.kelotra.app.data.persistence.NoOpKelotraPersistence
import com.kelotra.app.data.remote.dto.BorrowingResponseDto
import com.kelotra.app.data.remote.dto.DashboardReportDto
import com.kelotra.app.data.remote.dto.LoginRequestDto
import com.kelotra.app.data.remote.dto.PagedResponseDto
import com.kelotra.app.data.remote.network.ApiError
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.network.KelotraApiClient
import com.kelotra.app.data.remote.network.KelotraHttpClientFactory
import com.kelotra.app.data.remote.repository.ApiAssetRepository
import com.kelotra.app.data.remote.repository.ApiAuthRepository
import com.kelotra.app.data.remote.repository.ApiBorrowingRepository
import com.kelotra.app.data.remote.repository.ApiCategoryRepository
import com.kelotra.app.data.remote.repository.ApiNotificationRepository
import com.kelotra.app.data.remote.repository.ApiReportsRepository
import com.kelotra.app.data.remote.session.ApiSession
import com.kelotra.app.data.remote.session.ApiSessionStorage
import com.kelotra.app.data.remote.session.ApiSessionUser
import com.kelotra.app.data.remote.session.InMemoryApiSessionStorage
import com.kelotra.app.data.remote.source.ApiAssetDataSource
import com.kelotra.app.data.remote.source.ApiAuthDataSource
import com.kelotra.app.data.remote.source.ApiBorrowingDataSource
import com.kelotra.app.data.remote.source.ApiCategoryDataSource
import com.kelotra.app.data.remote.source.ApiNotificationDataSource
import com.kelotra.app.data.remote.source.ApiReportsDataSource
import com.kelotra.app.data.remote.source.RemoteAssetAvailability
import com.kelotra.app.data.remote.source.RemoteAssetQuery
import com.kelotra.app.domain.model.Asset
import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.Category
import com.kelotra.app.domain.model.MemberNotification
import com.kelotra.app.domain.model.UserRole
import com.kelotra.app.navigation.KelotraDestination
import com.kelotra.app.presentation.remote.serverStartDestinationFor
import com.kelotra.app.presentation.remote.toRemoteUserMessage
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RemoteApiFoundationTest {
    @Test
    fun loginSavesSessionAndDoesNotSendBearerHeader() = runTest {
        val storage = InMemoryApiSessionStorage()
        val authHeaders = mutableListOf<String?>()
        val client = mockClient(storage) { request ->
            authHeaders += request.headers[HttpHeaders.Authorization]
            respondJson(
                """
                {
                  "token": "demo-token",
                  "tokenType": "Bearer",
                  "expiresInMinutes": 60,
                  "user": {
                    "id": "user-admin",
                    "name": "Admin Kelotra",
                    "email": "admin@kelotra.test",
                    "role": "ADMIN",
                    "unit": "Logistik"
                  }
                }
                """,
            )
        }
        val repository = ApiAuthRepository(
            dataSource = ApiAuthDataSource(client),
            sessionStorage = storage,
            nowEpochMillis = { 1_000 },
        )

        val result = repository.login("admin@kelotra.test", "password-demo")

        val session = assertIs<ApiResult.Success<ApiSession>>(result).data
        assertEquals("demo-token", session.token)
        assertEquals(UserRole.ADMIN, session.user.role.let { UserRole.valueOf(it) })
        assertEquals(session, storage.load())
        assertNull(authHeaders.single())
    }

    @Test
    fun protectedRequestSendsBearerHeader() = runTest {
        val storage = InMemoryApiSessionStorage(activeSession(token = "secret-token"))
        var observedAuthorization: String? = null
        val client = mockClient(storage) { request ->
            observedAuthorization = request.headers[HttpHeaders.Authorization]
            respondJson(
                """
                [
                  {
                    "id": "cat-audio",
                    "name": "Audio",
                    "description": "Peralatan audio",
                    "iconName": "mic",
                    "assetCount": 1,
                    "createdAt": "2026-07-06T08:00:00Z",
                    "updatedAt": "2026-07-06T08:00:00Z"
                  }
                ]
                """,
            )
        }
        val repository = ApiCategoryRepository(ApiCategoryDataSource(client))

        val result = repository.getCategories()

        assertIs<ApiResult.Success<*>>(result)
        assertEquals("Bearer secret-token", observedAuthorization)
    }

    @Test
    fun logoutClearsSavedSession() = runTest {
        val storage = InMemoryApiSessionStorage(activeSession())
        val client = mockClient(storage) {
            respondJson("{}")
        }
        val repository = ApiAuthRepository(
            dataSource = ApiAuthDataSource(client),
            sessionStorage = storage,
        )

        val result = repository.logout()

        assertIs<ApiResult.Success<*>>(result)
        assertNull(storage.load())
    }

    @Test
    fun categoriesMapToDomainModel() = runTest {
        val client = mockClient { _ ->
            respondJson(
                """
                [
                  {
                    "id": "cat-audio",
                    "name": "Audio",
                    "description": "Peralatan audio",
                    "iconName": "mic",
                    "assetCount": 3,
                    "createdAt": "2026-07-06T08:00:00Z",
                    "updatedAt": "2026-07-06T08:00:00Z"
                  }
                ]
                """,
            )
        }
        val repository = ApiCategoryRepository(ApiCategoryDataSource(client))

        val result = repository.getCategories()

        val categories = assertIs<ApiResult.Success<List<Category>>>(result).data
        assertEquals("cat-audio", categories.first().id)
        assertEquals("Audio", categories.first().name)
    }

    @Test
    fun assetsMapToDomainModelAndUseBaseUrlOverride() = runTest {
        var observedHost: String? = null
        var observedSearch: String? = null
        var observedCondition: String? = null
        val config = ApiConfig(
            baseUrl = "http://api.kelotra.local:8091",
            connectTimeoutMillis = 0,
            requestTimeoutMillis = 0,
        )
        val client = mockClient(config = config) { request ->
            observedHost = request.url.host
            observedSearch = request.url.parameters["search"]
            observedCondition = request.url.parameters["condition"]
            respondJson(
                """
                {
                  "items": [
                    {
                      "id": "asset-1",
                      "name": "Stand Mic",
                      "assetCode": "AST-001",
                      "categoryId": "cat-audio",
                      "categoryName": "Audio",
                      "totalQuantity": 12,
                      "availableQuantity": 8,
                      "condition": "GOOD",
                      "location": "Gudang Utama",
                      "description": "Stand mic acara",
                      "createdAt": "2026-07-06T08:00:00Z",
                      "updatedAt": "2026-07-06T08:00:00Z"
                    }
                  ],
                  "pagination": {
                    "page": 1,
                    "pageSize": 20,
                    "totalItems": 1,
                    "totalPages": 1
                  }
                }
                """,
            )
        }
        val repository = ApiAssetRepository(ApiAssetDataSource(client))

        val result = repository.getAssets(
            RemoteAssetQuery(
                search = "Stand",
                condition = AssetCondition.GOOD,
                availability = RemoteAssetAvailability.AVAILABLE,
            ),
        )

        val assets = assertIs<ApiResult.Success<List<Asset>>>(result).data
        val asset = assets.first()
        assertEquals("api.kelotra.local", observedHost)
        assertEquals("Stand", observedSearch)
        assertEquals("GOOD", observedCondition)
        assertEquals("Stand Mic", asset.name)
        assertEquals(12, asset.quantity)
        assertEquals(8, asset.availableQuantity)
        assertEquals(AssetCondition.GOOD, asset.condition)
    }

    @Test
    fun backendErrorCodesMapToTypedErrors() = runTest {
        val invalidCredentials = apiErrorResult(
            statusCode = HttpStatusCode.Unauthorized,
            code = "INVALID_CREDENTIALS",
        )
        val tokenExpired = apiErrorResult(
            statusCode = HttpStatusCode.Unauthorized,
            code = "TOKEN_EXPIRED",
        )
        val insufficientStock = apiErrorResult(
            statusCode = HttpStatusCode.UnprocessableEntity,
            code = "INSUFFICIENT_STOCK",
        )
        val activeBorrowing = apiErrorResult(
            statusCode = HttpStatusCode.Conflict,
            code = "ACTIVE_BORROWING_EXISTS",
        )
        val activeReturn = apiErrorResult(
            statusCode = HttpStatusCode.Conflict,
            code = "ACTIVE_RETURN_EXISTS",
        )

        assertEquals("INVALID_CREDENTIALS", assertIs<ApiError.InvalidCredentials>(invalidCredentials).code)
        assertEquals("TOKEN_EXPIRED", assertIs<ApiError.TokenExpired>(tokenExpired).code)
        assertEquals("INSUFFICIENT_STOCK", assertIs<ApiError.InsufficientStock>(insufficientStock).code)
        assertEquals("ACTIVE_BORROWING_EXISTS", assertIs<ApiError.ActiveBorrowingExists>(activeBorrowing).code)
        assertEquals("ACTIVE_RETURN_EXISTS", assertIs<ApiError.ActiveReturnExists>(activeReturn).code)
    }

    @Test
    fun localDemoModeDoesNotRequireServerApi() {
        assertEquals(KelotraDataMode.LOCAL_DEMO, KelotraAppContainer.dataMode)
    }

    @Test
    fun serverApiRoleRoutingUsesBackendRole() {
        assertEquals(KelotraDestination.ADMIN_DASHBOARD, serverStartDestinationFor(UserRole.ADMIN))
        assertEquals(KelotraDestination.MEMBER_HOME, serverStartDestinationFor(UserRole.MEMBER))
    }

    @Test
    fun loginAndSessionErrorsMapToExpectedUserMessages() {
        val invalidCredentials = ApiError.InvalidCredentials(
            message = "Email atau kata sandi tidak valid.",
            statusCode = 401,
            code = "INVALID_CREDENTIALS",
        ).toRemoteUserMessage()
        val tokenExpired = ApiError.TokenExpired(
            message = "Token kedaluwarsa.",
            statusCode = 401,
            code = "TOKEN_EXPIRED",
        ).toRemoteUserMessage()

        assertEquals("Login gagal", invalidCredentials.title)
        assertFalse(invalidCredentials.sessionExpired)
        assertEquals("Sesi Berakhir", tokenExpired.title)
        assertTrue(tokenExpired.sessionExpired)
    }

    @Test
    fun expiredSessionRestoreClearsApiSession() = runTest {
        val storage = InMemoryApiSessionStorage(
            activeSession().copy(expiresAtEpochMillis = 999),
        )
        val client = mockClient(storage) {
            respondJson("{}")
        }
        val repository = ApiAuthRepository(
            dataSource = ApiAuthDataSource(client),
            sessionStorage = storage,
            nowEpochMillis = { 1_000 },
        )

        val result = repository.restoreSession()

        assertIs<ApiResult.Failure>(result)
        assertNull(storage.load())
    }

    @Test
    fun tokenExpiredMutationFlowClearsApiSession() = runTest {
        val storage = InMemoryApiSessionStorage(activeSession(token = "expired-token"))
        val client = mockClient(storage) {
            respondJson("{}")
        }
        val authRepository = ApiAuthRepository(
            dataSource = ApiAuthDataSource(client),
            sessionStorage = storage,
        )
        val error = ApiError.TokenExpired(
            message = "Token kedaluwarsa.",
            statusCode = 401,
            code = "TOKEN_EXPIRED",
        )

        if (error.toRemoteUserMessage().sessionExpired) {
            authRepository.logout()
        }

        assertNull(storage.load())
    }

    @Test
    fun localLogoutAndResetDoNotClearApiSession() = runTest {
        val storage = InMemoryApiSessionStorage(activeSession(token = "server-token"))
        val localRepository = InMemoryInventoryRepository(
            persistence = NoOpKelotraPersistence,
            loadPersistedState = false,
        )

        localRepository.setCurrentUserRole(UserRole.ADMIN)
        localRepository.setCurrentUserRole(null)
        assertEquals("server-token", storage.load()?.token)

        localRepository.setCurrentUserRole(UserRole.MEMBER)
        localRepository.resetDemoData()
        assertEquals("server-token", storage.load()?.token)
    }

    @Test
    fun serverLogoutDoesNotClearLocalDemoRole() = runTest {
        val persistence = RecordingKelotraPersistence()
        val localRepository = InMemoryInventoryRepository(
            persistence = persistence,
            loadPersistedState = false,
        )
        localRepository.setCurrentUserRole(UserRole.ADMIN)
        val storage = InMemoryApiSessionStorage(activeSession(token = "server-token"))
        val client = mockClient(storage) {
            respondJson("{}")
        }
        val authRepository = ApiAuthRepository(
            dataSource = ApiAuthDataSource(client),
            sessionStorage = storage,
        )

        val result = authRepository.logout()

        assertIs<ApiResult.Success<*>>(result)
        assertNull(storage.load())
        assertEquals(UserRole.ADMIN, localRepository.getCurrentUserRole())
        assertEquals(UserRole.ADMIN, persistence.load()?.currentUserRole)
    }

    @Test
    fun readOnlyRemoteRepositoriesLoadDashboardBorrowingsAndNotifications() = runTest {
        val observedPaths = mutableListOf<String>()
        val client = mockClient { request ->
            observedPaths += request.url.encodedPath
            when (request.url.encodedPath) {
                "/api/v1/reports/dashboard" -> respondJson(dashboardReportJson())
                "/api/v1/borrowings" -> respondJson(borrowingsPageJson("Admin Kelotra"))
                "/api/v1/borrowings/me" -> respondJson(borrowingsPageJson("Nadia Putri"))
                "/api/v1/notifications" -> respondJson(notificationsPageJson())
                else -> respondJson(
                    """
                    {
                      "error": {
                        "code": "NOT_FOUND",
                        "message": "Endpoint tidak ditemukan.",
                        "details": {}
                      }
                    }
                    """,
                    statusCode = HttpStatusCode.NotFound,
                )
            }
        }
        val reportsRepository = ApiReportsRepository(ApiReportsDataSource(client))
        val borrowingRepository = ApiBorrowingRepository(ApiBorrowingDataSource(client))
        val notificationRepository = ApiNotificationRepository(ApiNotificationDataSource(client))

        val dashboard = assertIs<ApiResult.Success<DashboardReportDto>>(reportsRepository.getDashboardReport())
        val adminBorrowings =
            assertIs<ApiResult.Success<PagedResponseDto<BorrowingResponseDto>>>(borrowingRepository.getAdminBorrowings())
        val memberBorrowings =
            assertIs<ApiResult.Success<PagedResponseDto<BorrowingResponseDto>>>(borrowingRepository.getMyBorrowings())
        val notifications =
            assertIs<ApiResult.Success<PagedResponseDto<MemberNotification>>>(notificationRepository.getNotifications())

        assertEquals(18, dashboard.data.totalAssets)
        assertEquals(1, adminBorrowings.data.items.size)
        assertEquals(1, memberBorrowings.data.items.size)
        assertEquals(1, notifications.data.items.size)
        assertEquals(
            listOf(
                "/api/v1/reports/dashboard",
                "/api/v1/borrowings",
                "/api/v1/borrowings/me",
                "/api/v1/notifications",
            ),
            observedPaths,
        )
    }

    @Test
    fun sessionStringRedactsToken() {
        val session = activeSession(token = "very-sensitive-token")
        val request = LoginRequestDto(
            email = "admin@kelotra.test",
            password = "very-sensitive-password",
        )

        assertFalse(session.toString().contains("very-sensitive-token"))
        assertFalse(request.toString().contains("very-sensitive-password"))
    }

    private suspend fun apiErrorResult(
        statusCode: HttpStatusCode,
        code: String,
    ): ApiError {
        val client = mockClient { _ ->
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
        }
        val result = client.getJson("/api/v1/assets")
        return assertIs<ApiResult.Failure>(result).error
    }

    private fun mockClient(
        storage: ApiSessionStorage = InMemoryApiSessionStorage(activeSession()),
        config: ApiConfig = ApiConfig(
            baseUrl = "http://127.0.0.1:8091",
            connectTimeoutMillis = 0,
            requestTimeoutMillis = 0,
        ),
        handler: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): KelotraApiClient {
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
        respond(
            content = content.trimIndent(),
            status = statusCode,
            headers = headers,
        )

    private fun dashboardReportJson(): String =
        """
        {
          "totalAssets": 18,
          "availableAssets": 14,
          "borrowedAssets": 3,
          "damagedAssets": 1,
          "lostAssets": 0,
          "pendingBorrowings": 1,
          "activeBorrowings": 2,
          "pendingReturns": 1,
          "overdueBorrowings": 0,
          "totalCategories": 2,
          "recentActivities": [
            {
              "id": "activity-1",
              "type": "BORROW_APPROVED",
              "description": "Peminjaman Stand Mic disetujui.",
              "actorName": "Admin Kelotra",
              "relatedAssetId": "asset-1",
              "relatedBorrowingId": "borrowing-1",
              "createdAt": "2026-07-08T10:00:00Z"
            }
          ],
          "assetsByCategory": [
            {
              "categoryId": "cat-audio",
              "categoryName": "Audio",
              "totalQuantity": 12,
              "availableQuantity": 8,
              "borrowedQuantity": 4,
              "damagedQuantity": 0,
              "lostQuantity": 0
            }
          ]
        }
        """

    private fun borrowingsPageJson(borrowerName: String): String =
        """
        {
          "items": [
            {
              "id": "borrowing-1",
              "assetId": "asset-1",
              "assetName": "Stand Mic",
              "assetCode": "AST-001",
              "borrowerId": "user-member",
              "borrowerName": "$borrowerName",
              "borrowerContact": "081234567890",
              "eventName": "Seminar Organisasi",
              "quantity": 2,
              "borrowDate": "2026-07-08",
              "dueDate": "2026-07-10",
              "requestStatus": "APPROVED",
              "borrowingStatus": "BORROWED",
              "notes": "Untuk panggung utama.",
              "rejectionReason": null,
              "approvedBy": "user-admin",
              "approvedAt": "2026-07-08T09:00:00Z",
              "rejectedBy": null,
              "rejectedAt": null,
              "createdAt": "2026-07-08T08:00:00Z",
              "updatedAt": "2026-07-08T09:00:00Z",
              "returnRequest": null
            }
          ],
          "pagination": {
            "page": 1,
            "pageSize": 20,
            "totalItems": 1,
            "totalPages": 1
          }
        }
        """

    private fun notificationsPageJson(): String =
        """
        {
          "items": [
            {
              "id": "notification-1",
              "title": "Pengajuan disetujui",
              "message": "Peminjaman Stand Mic sudah disetujui admin.",
              "type": "BORROWING_APPROVED",
              "relatedAssetId": "asset-1",
              "relatedBorrowingId": "borrowing-1",
              "readAt": null,
              "createdAt": "2026-07-08T10:00:00Z"
            }
          ],
          "pagination": {
            "page": 1,
            "pageSize": 20,
            "totalItems": 1,
            "totalPages": 1
          }
        }
        """

    private fun activeSession(token: String = "active-token"): ApiSession =
        ApiSession(
            token = token,
            tokenType = "Bearer",
            expiresAtEpochMillis = 4_102_444_800_000,
            user = ApiSessionUser(
                id = "user-member",
                name = "Anggota Kelotra",
                email = "anggota@kelotra.test",
                role = "MEMBER",
                unit = "Kepanitiaan",
                contact = "081234567890",
            ),
        )

    private class RecordingKelotraPersistence : KelotraPersistence {
        private var state: KelotraRepositoryState? = null

        override fun load(): KelotraRepositoryState? = state

        override fun save(state: KelotraRepositoryState) {
            this.state = state
        }

        override fun clear() {
            state = null
        }
    }
}

package com.kelotra.app

import com.kelotra.app.core.config.ApiConfig
import com.kelotra.app.core.config.KelotraDataMode
import com.kelotra.app.data.KelotraAppContainer
import com.kelotra.app.data.remote.dto.LoginRequestDto
import com.kelotra.app.data.remote.network.ApiError
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.network.KelotraApiClient
import com.kelotra.app.data.remote.network.KelotraHttpClientFactory
import com.kelotra.app.data.remote.repository.ApiAssetRepository
import com.kelotra.app.data.remote.repository.ApiAuthRepository
import com.kelotra.app.data.remote.repository.ApiCategoryRepository
import com.kelotra.app.data.remote.session.ApiSession
import com.kelotra.app.data.remote.session.ApiSessionStorage
import com.kelotra.app.data.remote.session.ApiSessionUser
import com.kelotra.app.data.remote.session.InMemoryApiSessionStorage
import com.kelotra.app.data.remote.source.ApiAssetDataSource
import com.kelotra.app.data.remote.source.ApiAuthDataSource
import com.kelotra.app.data.remote.source.ApiCategoryDataSource
import com.kelotra.app.data.remote.source.RemoteAssetAvailability
import com.kelotra.app.data.remote.source.RemoteAssetQuery
import com.kelotra.app.domain.model.Asset
import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.Category
import com.kelotra.app.domain.model.UserRole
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
}

package com.kelotra.app.data.remote.source

import com.kelotra.app.data.remote.dto.BorrowingResponseDto
import com.kelotra.app.data.remote.dto.BorrowingRequestDto
import com.kelotra.app.data.remote.dto.PagedResponseDto
import com.kelotra.app.data.remote.dto.RejectBorrowingRequestDto
import com.kelotra.app.data.remote.dto.ReturnRequestDto
import com.kelotra.app.data.remote.dto.VerifyReturnRequestDto
import com.kelotra.app.data.remote.dto.apiJson
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.network.KelotraApiClient
import com.kelotra.app.data.remote.network.mapCatching
import com.kelotra.app.domain.model.BorrowRequestStatus
import com.kelotra.app.domain.model.BorrowingStatus

data class RemoteBorrowingQuery(
    val search: String? = null,
    val requestStatus: BorrowRequestStatus? = null,
    val borrowingStatus: BorrowingStatus? = null,
    val page: Int = 1,
    val pageSize: Int = 20,
) {
    fun toQueryMap(): Map<String, String?> =
        mapOf(
            "search" to search,
            "requestStatus" to requestStatus?.name,
            "borrowingStatus" to borrowingStatus?.name,
            "page" to page.toString(),
            "pageSize" to pageSize.toString(),
        )
}

class ApiBorrowingDataSource(
    private val apiClient: KelotraApiClient,
) {
    suspend fun getAdminBorrowings(
        query: RemoteBorrowingQuery = RemoteBorrowingQuery(),
    ): ApiResult<PagedResponseDto<BorrowingResponseDto>> =
        getBorrowingPage("/api/v1/borrowings", query)

    suspend fun getMyBorrowings(
        query: RemoteBorrowingQuery = RemoteBorrowingQuery(),
    ): ApiResult<PagedResponseDto<BorrowingResponseDto>> =
        getBorrowingPage("/api/v1/borrowings/me", query)

    suspend fun getBorrowingDetail(id: String): ApiResult<BorrowingResponseDto> =
        apiClient.getJson("/api/v1/borrowings/$id")
            .mapCatching { raw ->
                apiJson.decodeFromString(BorrowingResponseDto.serializer(), raw)
            }

    suspend fun createBorrowing(request: BorrowingRequestDto): ApiResult<BorrowingResponseDto> =
        apiClient.postJson(
            path = "/api/v1/borrowings",
            body = apiJson.encodeToString(BorrowingRequestDto.serializer(), request),
        ).mapCatching { raw ->
            apiJson.decodeFromString(BorrowingResponseDto.serializer(), raw)
        }

    suspend fun approveBorrowing(id: String): ApiResult<BorrowingResponseDto> =
        apiClient.postJson(
            path = "/api/v1/borrowings/$id/approve",
            body = "{}",
        ).mapCatching { raw ->
            apiJson.decodeFromString(BorrowingResponseDto.serializer(), raw)
        }

    suspend fun rejectBorrowing(
        id: String,
        request: RejectBorrowingRequestDto,
    ): ApiResult<BorrowingResponseDto> =
        apiClient.postJson(
            path = "/api/v1/borrowings/$id/reject",
            body = apiJson.encodeToString(RejectBorrowingRequestDto.serializer(), request),
        ).mapCatching { raw ->
            apiJson.decodeFromString(BorrowingResponseDto.serializer(), raw)
        }

    suspend fun createReturnRequest(
        id: String,
        request: ReturnRequestDto,
    ): ApiResult<BorrowingResponseDto> =
        apiClient.postJson(
            path = "/api/v1/borrowings/$id/return-request",
            body = apiJson.encodeToString(ReturnRequestDto.serializer(), request),
        ).mapCatching { raw ->
            apiJson.decodeFromString(BorrowingResponseDto.serializer(), raw)
        }

    suspend fun verifyReturn(
        id: String,
        request: VerifyReturnRequestDto,
    ): ApiResult<BorrowingResponseDto> =
        apiClient.postJson(
            path = "/api/v1/borrowings/$id/verify-return",
            body = apiJson.encodeToString(VerifyReturnRequestDto.serializer(), request),
        ).mapCatching { raw ->
            apiJson.decodeFromString(BorrowingResponseDto.serializer(), raw)
        }

    private suspend fun getBorrowingPage(
        path: String,
        query: RemoteBorrowingQuery,
    ): ApiResult<PagedResponseDto<BorrowingResponseDto>> =
        apiClient.getJson(path = path, query = query.toQueryMap())
            .mapCatching { raw ->
                apiJson.decodeFromString(
                    PagedResponseDto.serializer(BorrowingResponseDto.serializer()),
                    raw,
                )
            }
}

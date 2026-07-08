package com.kelotra.app.data.remote.source

import com.kelotra.app.data.remote.dto.AssetResponseDto
import com.kelotra.app.data.remote.dto.CreateAssetRequestDto
import com.kelotra.app.data.remote.dto.PagedResponseDto
import com.kelotra.app.data.remote.dto.UpdateAssetRequestDto
import com.kelotra.app.data.remote.dto.apiJson
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.network.KelotraApiClient
import com.kelotra.app.data.remote.network.map
import com.kelotra.app.data.remote.network.mapCatching
import com.kelotra.app.domain.model.AssetCondition

enum class RemoteAssetAvailability {
    ALL,
    AVAILABLE,
    UNAVAILABLE,
}

data class RemoteAssetQuery(
    val search: String? = null,
    val categoryId: String? = null,
    val condition: AssetCondition? = null,
    val availability: RemoteAssetAvailability = RemoteAssetAvailability.ALL,
    val page: Int = 1,
    val pageSize: Int = 20,
) {
    fun toQueryMap(): Map<String, String?> =
        mapOf(
            "search" to search,
            "categoryId" to categoryId,
            "condition" to condition?.name,
            "availability" to availability.name,
            "page" to page.toString(),
            "pageSize" to pageSize.toString(),
        )
}

class ApiAssetDataSource(
    private val apiClient: KelotraApiClient,
) {
    suspend fun getAssets(query: RemoteAssetQuery = RemoteAssetQuery()): ApiResult<PagedResponseDto<AssetResponseDto>> =
        apiClient.getJson(
            path = "/api/v1/assets",
            query = query.toQueryMap(),
        ).mapCatching { raw ->
            apiJson.decodeFromString(
                PagedResponseDto.serializer(AssetResponseDto.serializer()),
                raw,
            )
        }

    suspend fun getAsset(id: String): ApiResult<AssetResponseDto> =
        apiClient.getJson("/api/v1/assets/$id")
            .mapCatching { raw ->
                apiJson.decodeFromString(AssetResponseDto.serializer(), raw)
            }

    suspend fun createAsset(request: CreateAssetRequestDto): ApiResult<AssetResponseDto> =
        apiClient.postJson(
            path = "/api/v1/assets",
            body = apiJson.encodeToString(CreateAssetRequestDto.serializer(), request),
        ).mapCatching { raw ->
            apiJson.decodeFromString(AssetResponseDto.serializer(), raw)
        }

    suspend fun updateAsset(
        id: String,
        request: UpdateAssetRequestDto,
    ): ApiResult<AssetResponseDto> =
        apiClient.putJson(
            path = "/api/v1/assets/$id",
            body = apiJson.encodeToString(UpdateAssetRequestDto.serializer(), request),
        ).mapCatching { raw ->
            apiJson.decodeFromString(AssetResponseDto.serializer(), raw)
        }

    suspend fun deleteAsset(id: String): ApiResult<Unit> =
        apiClient.deleteJson("/api/v1/assets/$id").map { }
}

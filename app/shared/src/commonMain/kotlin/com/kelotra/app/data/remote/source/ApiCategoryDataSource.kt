package com.kelotra.app.data.remote.source

import com.kelotra.app.data.remote.dto.CategoryResponseDto
import com.kelotra.app.data.remote.dto.CreateCategoryRequestDto
import com.kelotra.app.data.remote.dto.UpdateCategoryRequestDto
import com.kelotra.app.data.remote.dto.apiJson
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.network.KelotraApiClient
import com.kelotra.app.data.remote.network.map
import com.kelotra.app.data.remote.network.mapCatching
import kotlinx.serialization.builtins.ListSerializer

class ApiCategoryDataSource(
    private val apiClient: KelotraApiClient,
) {
    suspend fun getCategories(): ApiResult<List<CategoryResponseDto>> =
        apiClient.getJson("/api/v1/categories")
            .mapCatching { raw ->
                apiJson.decodeFromString(ListSerializer(CategoryResponseDto.serializer()), raw)
            }

    suspend fun createCategory(request: CreateCategoryRequestDto): ApiResult<CategoryResponseDto> =
        apiClient.postJson(
            path = "/api/v1/categories",
            body = apiJson.encodeToString(CreateCategoryRequestDto.serializer(), request),
        ).mapCatching { raw ->
            apiJson.decodeFromString(CategoryResponseDto.serializer(), raw)
        }

    suspend fun updateCategory(
        id: String,
        request: UpdateCategoryRequestDto,
    ): ApiResult<CategoryResponseDto> =
        apiClient.putJson(
            path = "/api/v1/categories/$id",
            body = apiJson.encodeToString(UpdateCategoryRequestDto.serializer(), request),
        ).mapCatching { raw ->
            apiJson.decodeFromString(CategoryResponseDto.serializer(), raw)
        }

    suspend fun deleteCategory(id: String): ApiResult<Unit> =
        apiClient.deleteJson("/api/v1/categories/$id").map { }
}

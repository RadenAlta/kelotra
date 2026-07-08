package com.kelotra.app.data.remote.source

import com.kelotra.app.data.remote.dto.CategoryResponseDto
import com.kelotra.app.data.remote.dto.apiJson
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.network.KelotraApiClient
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
}

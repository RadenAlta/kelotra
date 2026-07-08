package com.kelotra.app.data.remote.repository

import com.kelotra.app.data.remote.dto.CreateAssetRequestDto
import com.kelotra.app.data.remote.dto.UpdateAssetRequestDto
import com.kelotra.app.data.remote.mapper.toDomain
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.network.map
import com.kelotra.app.data.remote.source.ApiAssetDataSource
import com.kelotra.app.data.remote.source.RemoteAssetQuery
import com.kelotra.app.domain.model.Asset
import com.kelotra.app.domain.validation.AssetFormData

class ApiAssetRepository(
    private val dataSource: ApiAssetDataSource,
) {
    suspend fun getAssets(query: RemoteAssetQuery = RemoteAssetQuery()): ApiResult<List<Asset>> =
        dataSource.getAssets(query).map { page ->
            page.items.map { it.toDomain() }
        }

    suspend fun getAsset(id: String): ApiResult<Asset> =
        dataSource.getAsset(id).map { it.toDomain() }

    suspend fun createAsset(form: AssetFormData): ApiResult<Asset> =
        dataSource.createAsset(form.toCreateRequest()).map { it.toDomain() }

    suspend fun updateAsset(
        id: String,
        form: AssetFormData,
    ): ApiResult<Asset> =
        dataSource.updateAsset(id, form.toUpdateRequest()).map { it.toDomain() }

    suspend fun deleteAsset(id: String): ApiResult<Unit> =
        dataSource.deleteAsset(id)

    private fun AssetFormData.toCreateRequest(): CreateAssetRequestDto =
        CreateAssetRequestDto(
            name = name.trim(),
            assetCode = assetCode.trim(),
            categoryId = categoryId,
            totalQuantity = quantity,
            availableQuantity = availableQuantity,
            condition = condition.name,
            location = location.trim(),
            description = description.trim(),
        )

    private fun AssetFormData.toUpdateRequest(): UpdateAssetRequestDto =
        UpdateAssetRequestDto(
            name = name.trim(),
            assetCode = assetCode.trim(),
            categoryId = categoryId,
            totalQuantity = quantity,
            availableQuantity = availableQuantity,
            condition = condition.name,
            location = location.trim(),
            description = description.trim(),
        )
}

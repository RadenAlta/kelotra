package com.kelotra.app.data.remote.repository

import com.kelotra.app.data.remote.mapper.toDomain
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.network.map
import com.kelotra.app.data.remote.source.ApiAssetDataSource
import com.kelotra.app.data.remote.source.RemoteAssetQuery
import com.kelotra.app.domain.model.Asset

class ApiAssetRepository(
    private val dataSource: ApiAssetDataSource,
) {
    suspend fun getAssets(query: RemoteAssetQuery = RemoteAssetQuery()): ApiResult<List<Asset>> =
        dataSource.getAssets(query).map { page ->
            page.items.map { it.toDomain() }
        }

    suspend fun getAsset(id: String): ApiResult<Asset> =
        dataSource.getAsset(id).map { it.toDomain() }
}

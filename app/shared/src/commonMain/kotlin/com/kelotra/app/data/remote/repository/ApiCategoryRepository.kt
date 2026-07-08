package com.kelotra.app.data.remote.repository

import com.kelotra.app.data.remote.mapper.toDomain
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.network.map
import com.kelotra.app.data.remote.source.ApiCategoryDataSource
import com.kelotra.app.domain.model.Category

class ApiCategoryRepository(
    private val dataSource: ApiCategoryDataSource,
) {
    suspend fun getCategories(): ApiResult<List<Category>> =
        dataSource.getCategories().map { categories ->
            categories.map { it.toDomain() }
        }
}

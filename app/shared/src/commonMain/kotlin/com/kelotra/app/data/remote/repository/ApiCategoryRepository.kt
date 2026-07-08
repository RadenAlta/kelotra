package com.kelotra.app.data.remote.repository

import com.kelotra.app.data.remote.mapper.toDomain
import com.kelotra.app.data.remote.dto.CreateCategoryRequestDto
import com.kelotra.app.data.remote.dto.UpdateCategoryRequestDto
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.network.map
import com.kelotra.app.data.remote.source.ApiCategoryDataSource
import com.kelotra.app.domain.model.Category
import com.kelotra.app.domain.validation.CategoryFormData

data class RemoteCategorySummary(
    val category: Category,
    val assetCount: Int,
)

class ApiCategoryRepository(
    private val dataSource: ApiCategoryDataSource,
) {
    suspend fun getCategories(): ApiResult<List<Category>> =
        dataSource.getCategories().map { categories ->
            categories.map { it.toDomain() }
        }

    suspend fun getCategorySummaries(): ApiResult<List<RemoteCategorySummary>> =
        dataSource.getCategories().map { categories ->
            categories.map {
                RemoteCategorySummary(
                    category = it.toDomain(),
                    assetCount = it.assetCount,
                )
            }
        }

    suspend fun createCategory(form: CategoryFormData): ApiResult<Category> =
        dataSource.createCategory(
            CreateCategoryRequestDto(
                name = form.name.trim(),
                description = form.description.trim(),
                iconName = form.iconName.trim().ifBlank { "category" },
            ),
        ).map { it.toDomain() }

    suspend fun updateCategory(
        id: String,
        form: CategoryFormData,
    ): ApiResult<Category> =
        dataSource.updateCategory(
            id = id,
            request = UpdateCategoryRequestDto(
                name = form.name.trim(),
                description = form.description.trim(),
                iconName = form.iconName.trim().ifBlank { "category" },
            ),
        ).map { it.toDomain() }

    suspend fun deleteCategory(id: String): ApiResult<Unit> =
        dataSource.deleteCategory(id)
}

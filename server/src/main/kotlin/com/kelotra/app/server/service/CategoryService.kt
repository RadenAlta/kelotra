package com.kelotra.app.server.service

import com.kelotra.app.server.auth.AuthenticatedUser
import com.kelotra.app.server.dto.CategoryRequestDto
import com.kelotra.app.server.model.BackendActivityType
import com.kelotra.app.server.model.CategoryInput
import com.kelotra.app.server.model.CategoryRecord
import com.kelotra.app.server.repository.CategoryRepository
import com.kelotra.app.server.repository.TransactionRunner
import com.kelotra.app.server.route.conflict
import com.kelotra.app.server.route.notFound
import com.kelotra.app.server.route.validationError
import java.util.UUID

class CategoryService(
    private val transactionRunner: TransactionRunner,
    private val categoryRepository: CategoryRepository,
    private val activityLogService: ActivityLogService,
) {
    suspend fun list(): List<CategoryRecord> =
        transactionRunner.run {
            categoryRepository.findAllActiveWithAssetCount()
        }

    suspend fun create(actor: AuthenticatedUser, request: CategoryRequestDto): CategoryRecord =
        transactionRunner.run {
            val input = request.toInput()
            if (categoryRepository.existsActiveName(input.name)) {
                conflict(
                    message = "Kategori dengan nama yang sama sudah ada.",
                    details = mapOf("name" to "Nama kategori aktif harus unik."),
                )
            }

            val category = categoryRepository.create(input, actor.id)
            activityLogService.record(
                actor = actor,
                type = BackendActivityType.CATEGORY_CREATED,
                description = "Kategori ${category.name} dibuat.",
            )
            category
        }

    suspend fun update(actor: AuthenticatedUser, id: UUID, request: CategoryRequestDto): CategoryRecord =
        transactionRunner.run {
            categoryRepository.findActiveById(id)
                ?: notFound("Kategori tidak ditemukan.")

            val input = request.toInput()
            if (categoryRepository.existsActiveName(input.name, excludeId = id)) {
                conflict(
                    message = "Kategori dengan nama yang sama sudah ada.",
                    details = mapOf("name" to "Nama kategori aktif harus unik."),
                )
            }

            val category = categoryRepository.update(id, input, actor.id)
                ?: notFound("Kategori tidak ditemukan.")
            activityLogService.record(
                actor = actor,
                type = BackendActivityType.CATEGORY_UPDATED,
                description = "Kategori ${category.name} diperbarui.",
            )
            category
        }

    suspend fun delete(actor: AuthenticatedUser, id: UUID): Boolean =
        transactionRunner.run {
            val category = categoryRepository.findActiveById(id)
                ?: notFound("Kategori tidak ditemukan.")
            val activeAssetCount = categoryRepository.countActiveAssets(id)
            if (activeAssetCount > 0) {
                conflict(
                    message = "Kategori masih digunakan oleh aset aktif.",
                    details = mapOf("assetCount" to activeAssetCount.toString()),
                )
            }

            val deleted = categoryRepository.softDelete(id, actor.id)
            if (!deleted) notFound("Kategori tidak ditemukan.")
            activityLogService.record(
                actor = actor,
                type = BackendActivityType.CATEGORY_DELETED,
                description = "Kategori ${category.name} dihapus.",
            )
            true
        }

    private fun CategoryRequestDto.toInput(): CategoryInput {
        val normalizedName = name?.trim().orEmpty()
        if (normalizedName.isBlank()) {
            validationError(
                details = mapOf("name" to "Nama kategori wajib diisi."),
            )
        }

        return CategoryInput(
            name = normalizedName,
            description = description?.trim().orEmpty(),
            iconName = iconName?.trim().takeUnless { it.isNullOrBlank() } ?: "category",
        )
    }
}

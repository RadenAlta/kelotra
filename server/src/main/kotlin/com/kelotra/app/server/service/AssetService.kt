package com.kelotra.app.server.service

import com.kelotra.app.server.auth.AuthenticatedUser
import com.kelotra.app.server.dto.AssetRequestDto
import com.kelotra.app.server.model.AssetInput
import com.kelotra.app.server.model.AssetQuery
import com.kelotra.app.server.model.AssetRecord
import com.kelotra.app.server.model.BackendActivityType
import com.kelotra.app.server.model.BackendAssetCondition
import com.kelotra.app.server.model.PagedResult
import com.kelotra.app.server.repository.AssetRepository
import com.kelotra.app.server.repository.CategoryRepository
import com.kelotra.app.server.repository.TransactionRunner
import com.kelotra.app.server.route.conflict
import com.kelotra.app.server.route.notFound
import com.kelotra.app.server.route.validationError
import java.util.UUID

class AssetService(
    private val transactionRunner: TransactionRunner,
    private val assetRepository: AssetRepository,
    private val categoryRepository: CategoryRepository,
    private val activityLogService: ActivityLogService,
) {
    suspend fun list(query: AssetQuery): PagedResult<AssetRecord> =
        transactionRunner.run {
            assetRepository.findPage(query)
        }

    suspend fun detail(id: UUID): AssetRecord =
        transactionRunner.run {
            assetRepository.findActiveById(id)
                ?: notFound("Aset tidak ditemukan.")
        }

    suspend fun create(actor: AuthenticatedUser, request: AssetRequestDto): AssetRecord =
        transactionRunner.run {
            val input = request.toInput()
            ensureCategoryIsActive(input.categoryId)
            if (assetRepository.existsAssetCode(input.assetCode)) {
                conflict(
                    message = "Kode aset sudah digunakan.",
                    details = mapOf("assetCode" to "Kode aset harus unik."),
                )
            }

            val asset = assetRepository.create(input, actor.id)
            activityLogService.record(
                actor = actor,
                type = BackendActivityType.ASSET_CREATED,
                description = "Aset ${asset.name} dibuat.",
                relatedAssetId = asset.id,
            )
            asset
        }

    suspend fun update(actor: AuthenticatedUser, id: UUID, request: AssetRequestDto): AssetRecord =
        transactionRunner.run {
            assetRepository.findActiveById(id)
                ?: notFound("Aset tidak ditemukan.")

            val input = request.toInput()
            ensureCategoryIsActive(input.categoryId)
            if (assetRepository.existsAssetCode(input.assetCode, excludeId = id)) {
                conflict(
                    message = "Kode aset sudah digunakan.",
                    details = mapOf("assetCode" to "Kode aset harus unik."),
                )
            }

            val asset = assetRepository.update(id, input, actor.id)
                ?: notFound("Aset tidak ditemukan.")
            activityLogService.record(
                actor = actor,
                type = BackendActivityType.ASSET_UPDATED,
                description = "Aset ${asset.name} diperbarui.",
                relatedAssetId = asset.id,
            )
            asset
        }

    suspend fun delete(actor: AuthenticatedUser, id: UUID): Boolean =
        transactionRunner.run {
            val asset = assetRepository.findActiveById(id)
                ?: notFound("Aset tidak ditemukan.")
            if (assetRepository.hasActiveBorrowing(id)) {
                conflict("Aset masih memiliki pengajuan atau peminjaman aktif.")
            }
            val deleted = assetRepository.softDelete(id, actor.id)
            if (!deleted) notFound("Aset tidak ditemukan.")
            activityLogService.record(
                actor = actor,
                type = BackendActivityType.ASSET_DELETED,
                description = "Aset ${asset.name} dihapus.",
                relatedAssetId = asset.id,
            )
            true
        }

    private suspend fun ensureCategoryIsActive(categoryId: UUID) {
        categoryRepository.findActiveById(categoryId)
            ?: validationError(
                details = mapOf("categoryId" to "Kategori tidak ditemukan atau sudah dihapus."),
            )
    }

    private fun AssetRequestDto.toInput(): AssetInput {
        val errors = mutableMapOf<String, String>()
        val normalizedName = name?.trim().orEmpty()
        val normalizedAssetCode = assetCode?.trim().orEmpty()
        val parsedCategoryId = categoryId?.trim()?.let { value ->
            runCatching { UUID.fromString(value) }.getOrNull()
        }
        val parsedCondition = condition?.trim()?.uppercase()?.let { value ->
            runCatching { BackendAssetCondition.valueOf(value) }.getOrNull()
        } ?: BackendAssetCondition.GOOD

        if (normalizedName.isBlank()) errors["name"] = "Nama aset wajib diisi."
        if (normalizedAssetCode.isBlank()) errors["assetCode"] = "Kode aset wajib diisi."
        if (categoryId.isNullOrBlank()) {
            errors["categoryId"] = "Kategori wajib dipilih."
        } else if (parsedCategoryId == null) {
            errors["categoryId"] = "Format kategori tidak valid."
        }
        if (totalQuantity == null || totalQuantity <= 0) {
            errors["totalQuantity"] = "Jumlah total harus lebih besar dari 0."
        }
        if (availableQuantity == null || availableQuantity < 0) {
            errors["availableQuantity"] = "Jumlah tersedia tidak boleh negatif."
        }
        if (totalQuantity != null && availableQuantity != null && availableQuantity > totalQuantity) {
            errors["availableQuantity"] = "Jumlah tersedia tidak boleh lebih besar dari jumlah total."
        }
        if (!condition.isNullOrBlank() && parsedCondition.name != condition.trim().uppercase()) {
            errors["condition"] = "Kondisi aset harus GOOD, DAMAGED, atau LOST."
        }

        if (errors.isNotEmpty()) {
            validationError(details = errors)
        }

        return AssetInput(
            name = normalizedName,
            assetCode = normalizedAssetCode,
            categoryId = requireNotNull(parsedCategoryId),
            totalQuantity = requireNotNull(totalQuantity),
            availableQuantity = requireNotNull(availableQuantity),
            condition = parsedCondition,
            location = location?.trim().orEmpty(),
            description = description?.trim().orEmpty(),
        )
    }
}

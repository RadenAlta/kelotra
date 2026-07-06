package com.kelotra.app.server.repository

import com.kelotra.app.server.model.AssetInput
import com.kelotra.app.server.model.AssetQuery
import com.kelotra.app.server.model.AssetRecord
import com.kelotra.app.server.model.BackendActivityType
import com.kelotra.app.server.model.CategoryInput
import com.kelotra.app.server.model.CategoryRecord
import com.kelotra.app.server.model.PagedResult
import com.kelotra.app.server.model.UserRecord
import java.util.UUID

interface TransactionRunner {
    suspend fun <T> run(block: suspend () -> T): T
}

interface UserRepository {
    suspend fun findActiveById(id: UUID): UserRecord?
}

interface CategoryRepository {
    suspend fun findAllActiveWithAssetCount(): List<CategoryRecord>
    suspend fun findActiveById(id: UUID): CategoryRecord?
    suspend fun existsActiveName(name: String, excludeId: UUID? = null): Boolean
    suspend fun countActiveAssets(categoryId: UUID): Int
    suspend fun create(input: CategoryInput, actorId: UUID): CategoryRecord
    suspend fun update(id: UUID, input: CategoryInput, actorId: UUID): CategoryRecord?
    suspend fun softDelete(id: UUID, actorId: UUID): Boolean
}

interface AssetRepository {
    suspend fun findPage(query: AssetQuery): PagedResult<AssetRecord>
    suspend fun findActiveById(id: UUID): AssetRecord?
    suspend fun existsAssetCode(assetCode: String, excludeId: UUID? = null): Boolean
    suspend fun create(input: AssetInput, actorId: UUID): AssetRecord
    suspend fun update(id: UUID, input: AssetInput, actorId: UUID): AssetRecord?
    suspend fun softDelete(id: UUID, actorId: UUID): Boolean
    suspend fun hasActiveBorrowing(assetId: UUID): Boolean
}

interface ActivityLogRepository {
    suspend fun create(
        actorId: UUID,
        type: BackendActivityType,
        description: String,
        relatedAssetId: UUID? = null,
        relatedBorrowingId: UUID? = null,
    )
}

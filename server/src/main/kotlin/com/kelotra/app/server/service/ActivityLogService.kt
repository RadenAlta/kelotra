package com.kelotra.app.server.service

import com.kelotra.app.server.auth.AuthenticatedUser
import com.kelotra.app.server.model.BackendActivityType
import com.kelotra.app.server.repository.ActivityLogRepository
import java.util.UUID

class ActivityLogService(
    private val activityLogRepository: ActivityLogRepository,
) {
    suspend fun record(
        actor: AuthenticatedUser,
        type: BackendActivityType,
        description: String,
        relatedAssetId: UUID? = null,
        relatedBorrowingId: UUID? = null,
    ) {
        activityLogRepository.create(
            actorId = actor.id,
            type = type,
            description = description,
            relatedAssetId = relatedAssetId,
            relatedBorrowingId = relatedBorrowingId,
        )
    }
}

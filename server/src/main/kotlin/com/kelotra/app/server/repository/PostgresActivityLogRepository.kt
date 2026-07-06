package com.kelotra.app.server.repository

import com.kelotra.app.server.model.BackendActivityType
import java.util.UUID

class PostgresActivityLogRepository : ActivityLogRepository {
    override suspend fun create(
        actorId: UUID,
        type: BackendActivityType,
        description: String,
        relatedAssetId: UUID?,
        relatedBorrowingId: UUID?,
    ) {
        val sql = """
            INSERT INTO activity_logs (
                actor_user_id,
                type,
                description,
                related_asset_id,
                related_borrowing_id,
                metadata
            )
            VALUES (?::uuid, ?::activity_type, ?, ?::uuid, ?::uuid, '{}'::jsonb)
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, actorId.toString())
            statement.setString(2, type.name)
            statement.setString(3, description)
            statement.setString(4, relatedAssetId?.toString())
            statement.setString(5, relatedBorrowingId?.toString())
            statement.executeUpdate()
        }
    }
}

package com.kelotra.app.server.repository

import com.kelotra.app.server.model.ActivityLogRecord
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

    override suspend fun findRecent(limit: Int): List<ActivityLogRecord> {
        val sql = """
            SELECT
                al.id,
                al.type,
                al.description,
                COALESCE(NULLIF(u.name, ''), 'User tidak aktif') AS actor_name,
                al.related_asset_id,
                al.related_borrowing_id,
                al.created_at
            FROM activity_logs al
            LEFT JOIN users u
                ON u.id = al.actor_user_id
               AND u.deleted_at IS NULL
            ORDER BY al.created_at DESC
            LIMIT ?
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setInt(1, limit.coerceAtLeast(1))
            statement.executeQuery().use { resultSet ->
                val rows = mutableListOf<ActivityLogRecord>()
                while (resultSet.next()) {
                    rows += ActivityLogRecord(
                        id = resultSet.uuid("id"),
                        type = BackendActivityType.valueOf(resultSet.getString("type")),
                        description = resultSet.getString("description"),
                        actorName = resultSet.getString("actor_name"),
                        relatedAssetId = resultSet.nullableUuid("related_asset_id"),
                        relatedBorrowingId = resultSet.nullableUuid("related_borrowing_id"),
                        createdAt = resultSet.instantString("created_at"),
                    )
                }
                return rows
            }
        }
    }
}

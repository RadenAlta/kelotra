package com.kelotra.app.server.repository

import com.kelotra.app.server.model.BackendNotificationType
import com.kelotra.app.server.model.NotificationInput
import com.kelotra.app.server.model.NotificationRecord
import com.kelotra.app.server.model.PagedResult
import java.sql.ResultSet
import java.util.UUID

class PostgresNotificationRepository : NotificationRepository {
    override suspend fun create(input: NotificationInput): NotificationRecord {
        val sql = """
            INSERT INTO notifications (
                user_id,
                type,
                title,
                message,
                related_asset_id,
                related_borrowing_id
            )
            VALUES (?::uuid, ?::notification_type, ?, ?, ?::uuid, ?::uuid)
            RETURNING ${selectColumns()}
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, input.userId.toString())
            statement.setString(2, input.type.name)
            statement.setString(3, input.title)
            statement.setString(4, input.message)
            statement.setString(5, input.relatedAssetId?.toString())
            statement.setString(6, input.relatedBorrowingId?.toString())
            statement.executeQuery().use { resultSet ->
                resultSet.next()
                return resultSet.toNotificationRecord()
            }
        }
    }

    override suspend fun createMany(inputs: List<NotificationInput>) {
        inputs.forEach { create(it) }
    }

    override suspend fun findPage(userId: UUID, page: Int, pageSize: Int): PagedResult<NotificationRecord> {
        val countSql = """
            SELECT COUNT(*)::int AS total_items
            FROM notifications
            WHERE user_id = ?::uuid
        """.trimIndent()
        val listSql = """
            SELECT ${selectColumns()}
            FROM notifications
            WHERE user_id = ?::uuid
            ORDER BY created_at DESC, id DESC
            LIMIT ?
            OFFSET ?
        """.trimIndent()

        val totalItems = currentConnection().prepareStatement(countSql).use { statement ->
            statement.setString(1, userId.toString())
            statement.executeQuery().use { resultSet ->
                resultSet.next()
                resultSet.getInt("total_items")
            }
        }

        val items = currentConnection().prepareStatement(listSql).use { statement ->
            statement.setString(1, userId.toString())
            statement.setInt(2, pageSize)
            statement.setInt(3, (page - 1) * pageSize)
            statement.executeQuery().use { resultSet ->
                val rows = mutableListOf<NotificationRecord>()
                while (resultSet.next()) rows += resultSet.toNotificationRecord()
                rows
            }
        }

        return PagedResult(items, page, pageSize, totalItems)
    }

    override suspend fun findById(id: UUID): NotificationRecord? {
        val sql = """
            SELECT ${selectColumns()}
            FROM notifications
            WHERE id = ?::uuid
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, id.toString())
            statement.executeQuery().use { resultSet ->
                if (!resultSet.next()) return null
                return resultSet.toNotificationRecord()
            }
        }
    }

    override suspend fun markRead(id: UUID, userId: UUID): Boolean {
        val sql = """
            UPDATE notifications
            SET read_at = COALESCE(read_at, now())
            WHERE id = ?::uuid
              AND user_id = ?::uuid
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, id.toString())
            statement.setString(2, userId.toString())
            return statement.executeUpdate() == 1
        }
    }

    private fun selectColumns(): String =
        """
            id,
            user_id,
            type,
            title,
            message,
            related_asset_id,
            related_borrowing_id,
            read_at,
            created_at
        """.trimIndent()

    private fun ResultSet.toNotificationRecord(): NotificationRecord =
        NotificationRecord(
            id = uuid("id"),
            userId = uuid("user_id"),
            type = BackendNotificationType.valueOf(getString("type")),
            title = getString("title"),
            message = getString("message"),
            relatedAssetId = nullableUuid("related_asset_id"),
            relatedBorrowingId = nullableUuid("related_borrowing_id"),
            readAt = nullableInstantString("read_at"),
            createdAt = instantString("created_at"),
        )
}

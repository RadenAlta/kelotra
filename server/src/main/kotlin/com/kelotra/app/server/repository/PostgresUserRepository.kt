package com.kelotra.app.server.repository

import com.kelotra.app.server.model.BackendUserRole
import com.kelotra.app.server.model.UserRecord
import java.util.UUID

class PostgresUserRepository : UserRepository {
    override suspend fun findActiveById(id: UUID): UserRecord? {
        val sql = """
            SELECT id, name, email, role
            FROM users
            WHERE id = ?::uuid
              AND is_active = TRUE
              AND deleted_at IS NULL
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, id.toString())
            statement.executeQuery().use { resultSet ->
                if (!resultSet.next()) return null
                return UserRecord(
                    id = resultSet.uuid("id"),
                    name = resultSet.getString("name"),
                    email = resultSet.getString("email"),
                    role = BackendUserRole.valueOf(resultSet.getString("role")),
                )
            }
        }
    }
}

package com.kelotra.app.server.repository

import com.kelotra.app.server.model.BackendUserRole
import com.kelotra.app.server.model.UserCredentialsRecord
import com.kelotra.app.server.model.UserRecord
import java.util.UUID

class PostgresUserRepository : UserRepository {
    override suspend fun findActiveById(id: UUID): UserRecord? {
        val sql = """
            SELECT id, name, email, role, unit, contact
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
                    unit = resultSet.getString("unit").orEmpty(),
                    contact = resultSet.getString("contact").orEmpty(),
                )
            }
        }
    }

    override suspend fun findActiveByEmail(email: String): UserCredentialsRecord? {
        val sql = """
            SELECT id, name, email, role, unit, contact, password_hash
            FROM users
            WHERE lower(email) = lower(?)
              AND is_active = TRUE
              AND deleted_at IS NULL
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, email)
            statement.executeQuery().use { resultSet ->
                if (!resultSet.next()) return null
                return UserCredentialsRecord(
                    user = UserRecord(
                        id = resultSet.uuid("id"),
                        name = resultSet.getString("name"),
                        email = resultSet.getString("email"),
                        role = BackendUserRole.valueOf(resultSet.getString("role")),
                        unit = resultSet.getString("unit").orEmpty(),
                        contact = resultSet.getString("contact").orEmpty(),
                    ),
                    passwordHash = resultSet.getString("password_hash"),
                )
            }
        }
    }

    override suspend fun findActiveAdmins(): List<UserRecord> {
        val sql = """
            SELECT id, name, email, role, unit, contact
            FROM users
            WHERE role = 'ADMIN'
              AND is_active = TRUE
              AND deleted_at IS NULL
            ORDER BY lower(name), email
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.executeQuery().use { resultSet ->
                val admins = mutableListOf<UserRecord>()
                while (resultSet.next()) {
                    admins += UserRecord(
                        id = resultSet.uuid("id"),
                        name = resultSet.getString("name"),
                        email = resultSet.getString("email"),
                        role = BackendUserRole.valueOf(resultSet.getString("role")),
                        unit = resultSet.getString("unit").orEmpty(),
                        contact = resultSet.getString("contact").orEmpty(),
                    )
                }
                return admins
            }
        }
    }
}

package com.kelotra.app.server.repository

import com.kelotra.app.server.model.CategoryInput
import com.kelotra.app.server.model.CategoryRecord
import java.sql.ResultSet
import java.util.UUID

class PostgresCategoryRepository : CategoryRepository {
    override suspend fun findAllActiveWithAssetCount(): List<CategoryRecord> {
        val sql = """
            SELECT
                c.id,
                c.name,
                c.description,
                c.icon_name,
                c.created_at,
                c.updated_at,
                COUNT(a.id)::int AS asset_count
            FROM asset_categories c
            LEFT JOIN assets a
                ON a.category_id = c.id
               AND a.deleted_at IS NULL
            WHERE c.deleted_at IS NULL
            GROUP BY c.id
            ORDER BY lower(c.name), c.name
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.executeQuery().use { resultSet ->
                val items = mutableListOf<CategoryRecord>()
                while (resultSet.next()) {
                    items += resultSet.toCategoryRecord()
                }
                return items
            }
        }
    }

    override suspend fun findActiveById(id: UUID): CategoryRecord? {
        val sql = """
            SELECT
                c.id,
                c.name,
                c.description,
                c.icon_name,
                c.created_at,
                c.updated_at,
                COUNT(a.id)::int AS asset_count
            FROM asset_categories c
            LEFT JOIN assets a
                ON a.category_id = c.id
               AND a.deleted_at IS NULL
            WHERE c.id = ?::uuid
              AND c.deleted_at IS NULL
            GROUP BY c.id
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, id.toString())
            statement.executeQuery().use { resultSet ->
                if (!resultSet.next()) return null
                return resultSet.toCategoryRecord()
            }
        }
    }

    override suspend fun existsActiveName(name: String, excludeId: UUID?): Boolean {
        val sql = buildString {
            append(
                """
                SELECT 1
                FROM asset_categories
                WHERE lower(name) = lower(?)
                  AND deleted_at IS NULL
                """.trimIndent(),
            )
            if (excludeId != null) append(" AND id <> ?::uuid")
        }

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, name)
            if (excludeId != null) statement.setString(2, excludeId.toString())
            statement.executeQuery().use { resultSet ->
                return resultSet.next()
            }
        }
    }

    override suspend fun countActiveAssets(categoryId: UUID): Int {
        val sql = """
            SELECT COUNT(*)::int AS asset_count
            FROM assets
            WHERE category_id = ?::uuid
              AND deleted_at IS NULL
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, categoryId.toString())
            statement.executeQuery().use { resultSet ->
                resultSet.next()
                return resultSet.getInt("asset_count")
            }
        }
    }

    override suspend fun create(input: CategoryInput, actorId: UUID): CategoryRecord {
        val sql = """
            INSERT INTO asset_categories (name, description, icon_name, created_by, updated_by)
            VALUES (?, ?, ?, ?::uuid, ?::uuid)
            RETURNING id, name, description, icon_name, created_at, updated_at, 0::int AS asset_count
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, input.name)
            statement.setString(2, input.description)
            statement.setString(3, input.iconName)
            statement.setString(4, actorId.toString())
            statement.setString(5, actorId.toString())
            statement.executeQuery().use { resultSet ->
                resultSet.next()
                return resultSet.toCategoryRecord()
            }
        }
    }

    override suspend fun update(id: UUID, input: CategoryInput, actorId: UUID): CategoryRecord? {
        val sql = """
            UPDATE asset_categories
            SET
                name = ?,
                description = ?,
                icon_name = ?,
                updated_by = ?::uuid,
                updated_at = now()
            WHERE id = ?::uuid
              AND deleted_at IS NULL
            RETURNING id, name, description, icon_name, created_at, updated_at
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, input.name)
            statement.setString(2, input.description)
            statement.setString(3, input.iconName)
            statement.setString(4, actorId.toString())
            statement.setString(5, id.toString())
            statement.executeQuery().use { resultSet ->
                if (!resultSet.next()) return null
                return resultSet.toCategoryRecord(assetCount = countActiveAssets(id))
            }
        }
    }

    override suspend fun softDelete(id: UUID, actorId: UUID): Boolean {
        val sql = """
            UPDATE asset_categories
            SET deleted_at = now(), updated_by = ?::uuid, updated_at = now()
            WHERE id = ?::uuid
              AND deleted_at IS NULL
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, actorId.toString())
            statement.setString(2, id.toString())
            return statement.executeUpdate() > 0
        }
    }

    private fun ResultSet.toCategoryRecord(assetCount: Int = getInt("asset_count")): CategoryRecord =
        CategoryRecord(
            id = uuid("id"),
            name = getString("name"),
            description = getString("description"),
            iconName = getString("icon_name"),
            createdAt = instantString("created_at"),
            updatedAt = instantString("updated_at"),
            assetCount = assetCount,
        )
}

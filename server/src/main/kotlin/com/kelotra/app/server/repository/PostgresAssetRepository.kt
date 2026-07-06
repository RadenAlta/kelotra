package com.kelotra.app.server.repository

import com.kelotra.app.server.model.AssetInput
import com.kelotra.app.server.model.AssetInventoryRecord
import com.kelotra.app.server.model.AssetQuery
import com.kelotra.app.server.model.AssetRecord
import com.kelotra.app.server.model.BackendAssetAvailability
import com.kelotra.app.server.model.BackendAssetCondition
import com.kelotra.app.server.model.PagedResult
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.util.UUID

class PostgresAssetRepository : AssetRepository {
    override suspend fun findPage(query: AssetQuery): PagedResult<AssetRecord> {
        val where = mutableListOf("a.deleted_at IS NULL", "c.deleted_at IS NULL")
        val params = mutableListOf<Any>()

        query.search?.takeIf { it.isNotBlank() }?.let { search ->
            where += "(lower(a.name) LIKE ? OR lower(a.asset_code) LIKE ?)"
            val value = "%${search.lowercase()}%"
            params += value
            params += value
        }
        query.categoryId?.let {
            where += "a.category_id = ?::uuid"
            params += it
        }
        query.condition?.let {
            where += "a.condition = ?::asset_condition"
            params += it.name
        }
        when (query.availability) {
            BackendAssetAvailability.ALL -> Unit
            BackendAssetAvailability.AVAILABLE -> where += "a.available_quantity > 0"
            BackendAssetAvailability.UNAVAILABLE -> where += "a.available_quantity = 0"
        }

        val whereSql = where.joinToString(separator = " AND ")
        val countSql = """
            SELECT COUNT(*)::int AS total_items
            FROM assets a
            JOIN asset_categories c ON c.id = a.category_id
            WHERE $whereSql
        """.trimIndent()
        val listSql = """
            SELECT
                a.id,
                a.name,
                a.asset_code,
                a.category_id,
                c.name AS category_name,
                a.total_quantity,
                a.available_quantity,
                a.condition,
                a.location,
                a.description,
                a.created_at,
                a.updated_at
            FROM assets a
            JOIN asset_categories c ON c.id = a.category_id
            WHERE $whereSql
            ORDER BY lower(a.name), a.asset_code
            LIMIT ?
            OFFSET ?
        """.trimIndent()

        val totalItems = currentConnection().prepareStatement(countSql).use { statement ->
            statement.bind(params)
            statement.executeQuery().use { resultSet ->
                resultSet.next()
                resultSet.getInt("total_items")
            }
        }

        val items = currentConnection().prepareStatement(listSql).use { statement ->
            statement.bind(params)
            statement.setInt(params.size + 1, query.pageSize)
            statement.setInt(params.size + 2, (query.page - 1) * query.pageSize)
            statement.executeQuery().use { resultSet ->
                val rows = mutableListOf<AssetRecord>()
                while (resultSet.next()) {
                    rows += resultSet.toAssetRecord()
                }
                rows
            }
        }

        return PagedResult(
            items = items,
            page = query.page,
            pageSize = query.pageSize,
            totalItems = totalItems,
        )
    }

    override suspend fun findActiveById(id: UUID): AssetRecord? {
        val sql = """
            SELECT
                a.id,
                a.name,
                a.asset_code,
                a.category_id,
                c.name AS category_name,
                a.total_quantity,
                a.available_quantity,
                a.condition,
                a.location,
                a.description,
                a.created_at,
                a.updated_at
            FROM assets a
            JOIN asset_categories c ON c.id = a.category_id
            WHERE a.id = ?::uuid
              AND a.deleted_at IS NULL
              AND c.deleted_at IS NULL
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, id.toString())
            statement.executeQuery().use { resultSet ->
                if (!resultSet.next()) return null
                return resultSet.toAssetRecord()
            }
        }
    }

    override suspend fun existsAssetCode(assetCode: String, excludeId: UUID?): Boolean {
        val sql = buildString {
            append(
                """
                SELECT 1
                FROM assets
                WHERE lower(asset_code) = lower(?)
                """.trimIndent(),
            )
            if (excludeId != null) append(" AND id <> ?::uuid")
        }

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, assetCode)
            if (excludeId != null) statement.setString(2, excludeId.toString())
            statement.executeQuery().use { resultSet ->
                return resultSet.next()
            }
        }
    }

    override suspend fun create(input: AssetInput, actorId: UUID): AssetRecord {
        val sql = """
            INSERT INTO assets (
                name,
                asset_code,
                category_id,
                total_quantity,
                available_quantity,
                condition,
                location,
                description,
                created_by,
                updated_by
            )
            VALUES (?, ?, ?::uuid, ?, ?, ?::asset_condition, ?, ?, ?::uuid, ?::uuid)
            RETURNING id
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            bindAssetInput(statement, input, actorId)
            statement.executeQuery().use { resultSet ->
                resultSet.next()
                return requireNotNull(findActiveById(resultSet.uuid("id")))
            }
        }
    }

    override suspend fun update(id: UUID, input: AssetInput, actorId: UUID): AssetRecord? {
        val sql = """
            UPDATE assets
            SET
                name = ?,
                asset_code = ?,
                category_id = ?::uuid,
                total_quantity = ?,
                available_quantity = ?,
                condition = ?::asset_condition,
                location = ?,
                description = ?,
                updated_by = ?::uuid,
                updated_at = now()
            WHERE id = ?::uuid
              AND deleted_at IS NULL
            RETURNING id
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            bindAssetInput(statement, input, actorId)
            statement.setString(10, id.toString())
            statement.executeQuery().use { resultSet ->
                if (!resultSet.next()) return null
                return findActiveById(resultSet.uuid("id"))
            }
        }
    }

    override suspend fun softDelete(id: UUID, actorId: UUID): Boolean {
        val sql = """
            UPDATE assets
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

    override suspend fun hasActiveBorrowing(assetId: UUID): Boolean {
        val sql = """
            SELECT 1
            FROM borrowings
            WHERE asset_id = ?::uuid
              AND (
                    request_status = 'PENDING'
                    OR (
                        request_status = 'APPROVED'
                        AND borrowing_status IN ('BORROWED', 'RETURN_REQUESTED', 'OVERDUE')
                    )
              )
            LIMIT 1
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, assetId.toString())
            statement.executeQuery().use { resultSet ->
                return resultSet.next()
            }
        }
    }

    override suspend fun findInventoryForUpdate(assetId: UUID): AssetInventoryRecord? {
        val sql = """
            SELECT id, name, asset_code, total_quantity, available_quantity, condition
            FROM assets
            WHERE id = ?::uuid
              AND deleted_at IS NULL
            FOR UPDATE
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, assetId.toString())
            statement.executeQuery().use { resultSet ->
                if (!resultSet.next()) return null
                return AssetInventoryRecord(
                    id = resultSet.uuid("id"),
                    name = resultSet.getString("name"),
                    assetCode = resultSet.getString("asset_code"),
                    totalQuantity = resultSet.getInt("total_quantity"),
                    availableQuantity = resultSet.getInt("available_quantity"),
                    condition = BackendAssetCondition.valueOf(resultSet.getString("condition")),
                )
            }
        }
    }

    override suspend fun decrementAvailableQuantity(assetId: UUID, quantity: Int): Boolean {
        val sql = """
            UPDATE assets
            SET available_quantity = available_quantity - ?,
                updated_at = now()
            WHERE id = ?::uuid
              AND deleted_at IS NULL
              AND available_quantity >= ?
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setInt(1, quantity)
            statement.setString(2, assetId.toString())
            statement.setInt(3, quantity)
            return statement.executeUpdate() == 1
        }
    }

    override suspend fun applyReturnedGood(assetId: UUID, quantity: Int): Boolean {
        val sql = """
            UPDATE assets
            SET available_quantity = available_quantity + ?,
                condition = 'GOOD',
                updated_at = now()
            WHERE id = ?::uuid
              AND deleted_at IS NULL
              AND available_quantity + ? <= total_quantity
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setInt(1, quantity)
            statement.setString(2, assetId.toString())
            statement.setInt(3, quantity)
            return statement.executeUpdate() == 1
        }
    }

    override suspend fun applyReturnedDamaged(assetId: UUID): Boolean {
        val sql = """
            UPDATE assets
            SET condition = 'DAMAGED',
                updated_at = now()
            WHERE id = ?::uuid
              AND deleted_at IS NULL
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, assetId.toString())
            return statement.executeUpdate() == 1
        }
    }

    override suspend fun applyReturnedLost(assetId: UUID, quantity: Int): Boolean {
        val sql = """
            UPDATE assets
            SET total_quantity = total_quantity - ?,
                condition = 'LOST',
                updated_at = now()
            WHERE id = ?::uuid
              AND deleted_at IS NULL
              AND total_quantity >= ?
              AND available_quantity <= total_quantity - ?
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setInt(1, quantity)
            statement.setString(2, assetId.toString())
            statement.setInt(3, quantity)
            statement.setInt(4, quantity)
            return statement.executeUpdate() == 1
        }
    }

    private fun bindAssetInput(statement: PreparedStatement, input: AssetInput, actorId: UUID) {
        statement.setString(1, input.name)
        statement.setString(2, input.assetCode)
        statement.setString(3, input.categoryId.toString())
        statement.setInt(4, input.totalQuantity)
        statement.setInt(5, input.availableQuantity)
        statement.setString(6, input.condition.name)
        statement.setString(7, input.location)
        statement.setString(8, input.description)
        statement.setString(9, actorId.toString())
        if (statement.parameterMetaData.parameterCount >= 10) {
            statement.setString(10, actorId.toString())
        }
    }

    private fun PreparedStatement.bind(params: List<Any>) {
        params.forEachIndexed { index, value ->
            val parameterIndex = index + 1
            when (value) {
                is UUID -> setString(parameterIndex, value.toString())
                is String -> setString(parameterIndex, value)
                else -> setObject(parameterIndex, value)
            }
        }
    }

    private fun ResultSet.toAssetRecord(): AssetRecord =
        AssetRecord(
            id = uuid("id"),
            name = getString("name"),
            assetCode = getString("asset_code"),
            categoryId = uuid("category_id"),
            categoryName = getString("category_name"),
            totalQuantity = getInt("total_quantity"),
            availableQuantity = getInt("available_quantity"),
            condition = BackendAssetCondition.valueOf(getString("condition")),
            location = getString("location"),
            description = getString("description"),
            createdAt = instantString("created_at"),
            updatedAt = instantString("updated_at"),
        )
}

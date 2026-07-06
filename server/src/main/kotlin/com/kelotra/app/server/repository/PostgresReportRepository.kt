package com.kelotra.app.server.repository

import com.kelotra.app.server.model.AssetsByCategoryRecord
import com.kelotra.app.server.model.BackendAssetAvailability
import com.kelotra.app.server.model.BackendAssetCondition
import com.kelotra.app.server.model.InventoryReportQuery
import com.kelotra.app.server.model.InventorySummaryRecord
import java.sql.PreparedStatement
import java.util.UUID

class PostgresReportRepository : ReportRepository {
    override suspend fun totalAssetQuantity(): Int =
        singleInt("SELECT COALESCE(SUM(total_quantity), 0) FROM assets WHERE deleted_at IS NULL")

    override suspend fun availableAssetQuantity(): Int =
        singleInt("SELECT COALESCE(SUM(available_quantity), 0) FROM assets WHERE deleted_at IS NULL")

    override suspend fun borrowedAssetQuantity(): Int =
        singleInt(
            """
            SELECT COALESCE(SUM(GREATEST(total_quantity - available_quantity, 0)), 0)
            FROM assets
            WHERE deleted_at IS NULL
            """.trimIndent(),
        )

    override suspend fun damagedAssetQuantity(): Int =
        assetQuantityByCondition(BackendAssetCondition.DAMAGED)

    override suspend fun lostAssetQuantity(): Int =
        assetQuantityByCondition(BackendAssetCondition.LOST)

    override suspend fun activeCategoryCount(): Int =
        singleInt("SELECT COUNT(*) FROM asset_categories WHERE deleted_at IS NULL")

    override suspend fun pendingBorrowingCount(): Int =
        singleInt("SELECT COUNT(*) FROM borrowings WHERE request_status = 'PENDING'")

    override suspend fun activeBorrowingCount(): Int =
        singleInt(
            """
            SELECT COUNT(*)
            FROM borrowings
            WHERE request_status = 'APPROVED'
              AND borrowing_status IN ('BORROWED', 'RETURN_REQUESTED', 'OVERDUE')
            """.trimIndent(),
        )

    override suspend fun pendingReturnCount(): Int =
        singleInt("SELECT COUNT(*) FROM return_requests WHERE status = 'PENDING'")

    override suspend fun overdueBorrowingCount(): Int =
        singleInt(
            """
            SELECT COUNT(*)
            FROM borrowings
            WHERE request_status = 'APPROVED'
              AND borrowing_status = 'OVERDUE'
            """.trimIndent(),
        )

    override suspend fun assetsByCategory(query: InventoryReportQuery?): List<AssetsByCategoryRecord> {
        val filter = AssetJoinFilter.from(query)
        val sql = """
            SELECT
                c.id AS category_id,
                c.name AS category_name,
                COUNT(a.id) AS asset_count,
                COALESCE(SUM(a.total_quantity), 0) AS total_quantity,
                COALESCE(SUM(a.available_quantity), 0) AS available_quantity,
                COALESCE(SUM(GREATEST(a.total_quantity - a.available_quantity, 0)), 0) AS borrowed_quantity,
                COALESCE(SUM(CASE WHEN a.condition = 'DAMAGED' THEN a.total_quantity ELSE 0 END), 0) AS damaged_quantity,
                COALESCE(SUM(CASE WHEN a.condition = 'LOST' THEN a.total_quantity ELSE 0 END), 0) AS lost_quantity
            FROM asset_categories c
            LEFT JOIN assets a
                ON a.category_id = c.id
               AND a.deleted_at IS NULL
               ${filter.assetJoinSql}
            WHERE c.deleted_at IS NULL
              ${filter.categoryWhereSql}
            GROUP BY c.id, c.name
            ORDER BY lower(c.name), c.name
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            filter.bind(statement)
            statement.executeQuery().use { resultSet ->
                val rows = mutableListOf<AssetsByCategoryRecord>()
                while (resultSet.next()) {
                    rows += AssetsByCategoryRecord(
                        categoryId = resultSet.uuid("category_id"),
                        categoryName = resultSet.getString("category_name"),
                        assetCount = resultSet.getInt("asset_count"),
                        totalQuantity = resultSet.getInt("total_quantity"),
                        availableQuantity = resultSet.getInt("available_quantity"),
                        borrowedQuantity = resultSet.getInt("borrowed_quantity"),
                        damagedQuantity = resultSet.getInt("damaged_quantity"),
                        lostQuantity = resultSet.getInt("lost_quantity"),
                    )
                }
                return rows
            }
        }
    }

    override suspend fun inventorySummary(query: InventoryReportQuery): InventorySummaryRecord {
        val rows = assetsByCategory(query)
        return InventorySummaryRecord(
            totalCategories = rows.size,
            totalAssets = rows.sumOf { it.assetCount },
            totalQuantity = rows.sumOf { it.totalQuantity },
            availableQuantity = rows.sumOf { it.availableQuantity },
            borrowedQuantity = rows.sumOf { it.borrowedQuantity },
            damagedQuantity = rows.sumOf { it.damagedQuantity },
            lostQuantity = rows.sumOf { it.lostQuantity },
        )
    }

    private fun assetQuantityByCondition(condition: BackendAssetCondition): Int =
        currentConnection().prepareStatement(
            """
            SELECT COALESCE(SUM(total_quantity), 0)
            FROM assets
            WHERE deleted_at IS NULL
              AND condition = ?::asset_condition
            """.trimIndent(),
        ).use { statement ->
            statement.setString(1, condition.name)
            statement.executeQuery().use { resultSet ->
                resultSet.next()
                resultSet.getInt(1)
            }
        }

    private fun singleInt(sql: String): Int =
        currentConnection().prepareStatement(sql).use { statement ->
            statement.executeQuery().use { resultSet ->
                resultSet.next()
                resultSet.getInt(1)
            }
        }

    private data class AssetJoinFilter(
        val assetJoinSql: String,
        val categoryWhereSql: String,
        val binders: List<(PreparedStatement, Int) -> Unit>,
    ) {
        fun bind(statement: PreparedStatement) {
            binders.forEachIndexed { index, binder -> binder(statement, index + 1) }
        }

        companion object {
            fun from(query: InventoryReportQuery?): AssetJoinFilter {
                if (query == null) return AssetJoinFilter("", "", emptyList())

                val assetFilters = mutableListOf<String>()
                val binders = mutableListOf<(PreparedStatement, Int) -> Unit>()

                query.condition?.let { condition ->
                    assetFilters += "AND a.condition = ?::asset_condition"
                    binders += { statement, index -> statement.setString(index, condition.name) }
                }

                when (query.availability) {
                    BackendAssetAvailability.AVAILABLE -> assetFilters += "AND a.available_quantity > 0"
                    BackendAssetAvailability.UNAVAILABLE -> assetFilters += "AND a.available_quantity = 0"
                    BackendAssetAvailability.ALL -> Unit
                }

                val categoryWhereSql = if (query.categoryId != null) {
                    binders += { statement, index -> statement.setString(index, query.categoryId.toString()) }
                    "AND c.id = ?::uuid"
                } else {
                    ""
                }

                return AssetJoinFilter(
                    assetJoinSql = assetFilters.joinToString(separator = "\n               "),
                    categoryWhereSql = categoryWhereSql,
                    binders = binders,
                )
            }
        }
    }
}

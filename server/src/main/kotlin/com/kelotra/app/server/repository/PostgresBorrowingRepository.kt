package com.kelotra.app.server.repository

import com.kelotra.app.server.model.BackendAssetCondition
import com.kelotra.app.server.model.BackendBorrowRequestStatus
import com.kelotra.app.server.model.BackendBorrowingStatus
import com.kelotra.app.server.model.BackendReturnRequestStatus
import com.kelotra.app.server.model.BorrowingInput
import com.kelotra.app.server.model.BorrowingQuery
import com.kelotra.app.server.model.BorrowingRecord
import com.kelotra.app.server.model.PagedResult
import com.kelotra.app.server.model.ReturnRequestInput
import com.kelotra.app.server.model.ReturnRequestRecord
import com.kelotra.app.server.model.UserRecord
import com.kelotra.app.server.model.VerifyReturnInput
import java.sql.Date
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.time.LocalDate
import java.util.UUID

class PostgresBorrowingRepository : BorrowingRepository {
    override suspend fun refreshOverdue(today: LocalDate): Int {
        val sql = """
            UPDATE borrowings
            SET borrowing_status = 'OVERDUE',
                updated_at = now()
            WHERE request_status = 'APPROVED'
              AND borrowing_status = 'BORROWED'
              AND due_date < ?
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setDate(1, Date.valueOf(today))
            return statement.executeUpdate()
        }
    }

    override suspend fun findPage(query: BorrowingQuery): PagedResult<BorrowingRecord> {
        val where = mutableListOf<String>()
        val params = mutableListOf<Any>()

        query.borrowerId?.let {
            where += "b.borrower_id = ?::uuid"
            params += it
        }
        query.search?.takeIf { it.isNotBlank() }?.let { search ->
            where += """
                (
                    lower(b.borrower_name_snapshot) LIKE ?
                    OR lower(b.event_name) LIKE ?
                    OR lower(a.name) LIKE ?
                    OR lower(a.asset_code) LIKE ?
                )
            """.trimIndent()
            val value = "%${search.lowercase()}%"
            repeat(4) { params += value }
        }
        query.requestStatus?.let {
            where += "b.request_status = ?::borrow_request_status"
            params += it.name
        }
        query.borrowingStatus?.let {
            where += "b.borrowing_status = ?::borrowing_status"
            params += it.name
        }

        val whereSql = if (where.isEmpty()) "" else "WHERE ${where.joinToString(" AND ")}"
        val countSql = """
            SELECT COUNT(*)::int AS total_items
            FROM borrowings b
            JOIN assets a ON a.id = b.asset_id
            $whereSql
        """.trimIndent()
        val listSql = """
            SELECT ${selectColumns()}
            FROM borrowings b
            JOIN assets a ON a.id = b.asset_id
            $whereSql
            ORDER BY b.created_at DESC, b.id DESC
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
                val rows = mutableListOf<BorrowingRecord>()
                while (resultSet.next()) rows += resultSet.toBorrowingRecord()
                rows
            }
        }

        return PagedResult(items, query.page, query.pageSize, totalItems)
    }

    override suspend fun findById(id: UUID): BorrowingRecord? =
        findByIdInternal(id, forUpdate = false)

    override suspend fun findByIdForUpdate(id: UUID): BorrowingRecord? =
        findByIdInternal(id, forUpdate = true)

    override suspend fun hasActiveBorrowing(assetId: UUID, borrowerId: UUID): Boolean {
        val sql = """
            SELECT 1
            FROM borrowings
            WHERE asset_id = ?::uuid
              AND borrower_id = ?::uuid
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
            statement.setString(2, borrowerId.toString())
            statement.executeQuery().use { resultSet ->
                return resultSet.next()
            }
        }
    }

    override suspend fun create(input: BorrowingInput, borrower: UserRecord): BorrowingRecord {
        val sql = """
            INSERT INTO borrowings (
                asset_id,
                borrower_id,
                borrower_name_snapshot,
                borrower_contact_snapshot,
                event_name,
                quantity,
                borrow_date,
                due_date,
                request_status,
                borrowing_status,
                notes
            )
            VALUES (?::uuid, ?::uuid, ?, ?, ?, ?, ?, ?, 'PENDING', NULL, ?)
            RETURNING id
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, input.assetId.toString())
            statement.setString(2, borrower.id.toString())
            statement.setString(3, borrower.name)
            statement.setString(4, input.borrowerContact)
            statement.setString(5, input.eventName)
            statement.setInt(6, input.quantity)
            statement.setDate(7, Date.valueOf(input.borrowDate))
            statement.setDate(8, Date.valueOf(input.dueDate))
            statement.setString(9, input.notes)
            statement.executeQuery().use { resultSet ->
                resultSet.next()
                return requireNotNull(findById(resultSet.uuid("id")))
            }
        }
    }

    override suspend fun approve(id: UUID, actorId: UUID): Boolean {
        val sql = """
            UPDATE borrowings
            SET request_status = 'APPROVED',
                borrowing_status = 'BORROWED',
                approved_by = ?::uuid,
                approved_at = now(),
                updated_at = now()
            WHERE id = ?::uuid
              AND request_status = 'PENDING'
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, actorId.toString())
            statement.setString(2, id.toString())
            return statement.executeUpdate() == 1
        }
    }

    override suspend fun reject(id: UUID, actorId: UUID, reason: String): Boolean {
        val sql = """
            UPDATE borrowings
            SET request_status = 'REJECTED',
                borrowing_status = NULL,
                rejection_reason = ?,
                rejected_by = ?::uuid,
                rejected_at = now(),
                updated_at = now()
            WHERE id = ?::uuid
              AND request_status = 'PENDING'
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, reason)
            statement.setString(2, actorId.toString())
            statement.setString(3, id.toString())
            return statement.executeUpdate() == 1
        }
    }

    override suspend fun createReturnRequest(
        borrowingId: UUID,
        requestedBy: UUID,
        input: ReturnRequestInput,
    ): ReturnRequestRecord {
        val sql = """
            INSERT INTO return_requests (
                borrowing_id,
                requested_by,
                return_date,
                returned_quantity,
                return_condition,
                notes,
                status
            )
            VALUES (?::uuid, ?::uuid, ?, ?, ?::asset_condition, ?, 'PENDING')
            RETURNING ${returnSelectColumns()}
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, borrowingId.toString())
            statement.setString(2, requestedBy.toString())
            statement.setDate(3, Date.valueOf(input.returnDate))
            statement.setInt(4, input.returnedQuantity)
            statement.setString(5, input.returnCondition.name)
            statement.setString(6, input.notes)
            statement.executeQuery().use { resultSet ->
                resultSet.next()
                return resultSet.toReturnRequestRecord()
            }
        }
    }

    override suspend fun findPendingReturnRequestForUpdate(borrowingId: UUID): ReturnRequestRecord? {
        val sql = """
            SELECT ${returnSelectColumns()}
            FROM return_requests
            WHERE borrowing_id = ?::uuid
              AND status = 'PENDING'
            ORDER BY created_at DESC
            LIMIT 1
            FOR UPDATE
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, borrowingId.toString())
            statement.executeQuery().use { resultSet ->
                if (!resultSet.next()) return null
                return resultSet.toReturnRequestRecord()
            }
        }
    }

    override suspend fun markReturnRequested(borrowingId: UUID): Boolean {
        val sql = """
            UPDATE borrowings
            SET borrowing_status = 'RETURN_REQUESTED',
                updated_at = now()
            WHERE id = ?::uuid
              AND request_status = 'APPROVED'
              AND borrowing_status IN ('BORROWED', 'OVERDUE')
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, borrowingId.toString())
            return statement.executeUpdate() == 1
        }
    }

    override suspend fun verifyReturn(
        returnRequestId: UUID,
        actorId: UUID,
        input: VerifyReturnInput,
    ): Boolean {
        val sql = """
            UPDATE return_requests
            SET status = 'VERIFIED',
                verified_by = ?::uuid,
                verified_at = now(),
                accepted_quantity = ?,
                final_condition = ?::asset_condition,
                verification_notes = ?,
                updated_at = now()
            WHERE id = ?::uuid
              AND status = 'PENDING'
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, actorId.toString())
            statement.setInt(2, input.acceptedQuantity)
            statement.setString(3, input.finalCondition.name)
            statement.setString(4, input.notes)
            statement.setString(5, returnRequestId.toString())
            return statement.executeUpdate() == 1
        }
    }

    override suspend fun markReturned(borrowingId: UUID): Boolean {
        val sql = """
            UPDATE borrowings
            SET borrowing_status = 'RETURNED',
                updated_at = now()
            WHERE id = ?::uuid
              AND request_status = 'APPROVED'
              AND borrowing_status = 'RETURN_REQUESTED'
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, borrowingId.toString())
            return statement.executeUpdate() == 1
        }
    }

    private fun findByIdInternal(id: UUID, forUpdate: Boolean): BorrowingRecord? {
        val sql = """
            SELECT ${selectColumns()}
            FROM borrowings b
            JOIN assets a ON a.id = b.asset_id
            WHERE b.id = ?::uuid
            ${if (forUpdate) "FOR UPDATE OF b" else ""}
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, id.toString())
            statement.executeQuery().use { resultSet ->
                if (!resultSet.next()) return null
                val borrowing = resultSet.toBorrowingRecord()
                return borrowing.copy(returnRequest = findReturnRequest(borrowing.id))
            }
        }
    }

    private fun findReturnRequest(borrowingId: UUID): ReturnRequestRecord? {
        val sql = """
            SELECT ${returnSelectColumns()}
            FROM return_requests
            WHERE borrowing_id = ?::uuid
            ORDER BY created_at DESC
            LIMIT 1
        """.trimIndent()

        currentConnection().prepareStatement(sql).use { statement ->
            statement.setString(1, borrowingId.toString())
            statement.executeQuery().use { resultSet ->
                if (!resultSet.next()) return null
                return resultSet.toReturnRequestRecord()
            }
        }
    }

    private fun selectColumns(): String =
        """
            b.id,
            b.asset_id,
            a.name AS asset_name,
            a.asset_code,
            b.borrower_id,
            b.borrower_name_snapshot,
            b.borrower_contact_snapshot,
            b.event_name,
            b.quantity,
            b.borrow_date,
            b.due_date,
            b.request_status,
            b.borrowing_status,
            b.notes,
            b.rejection_reason,
            b.approved_by,
            b.approved_at,
            b.rejected_by,
            b.rejected_at,
            b.created_at,
            b.updated_at
        """.trimIndent()

    private fun returnSelectColumns(): String =
        """
            id,
            borrowing_id,
            requested_by,
            return_date,
            returned_quantity,
            return_condition,
            notes,
            status,
            verified_by,
            verified_at,
            accepted_quantity,
            final_condition,
            verification_notes,
            created_at,
            updated_at
        """.trimIndent()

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

    private fun ResultSet.toBorrowingRecord(): BorrowingRecord =
        BorrowingRecord(
            id = uuid("id"),
            assetId = uuid("asset_id"),
            assetName = getString("asset_name"),
            assetCode = getString("asset_code"),
            borrowerId = uuid("borrower_id"),
            borrowerName = getString("borrower_name_snapshot"),
            borrowerContact = getString("borrower_contact_snapshot"),
            eventName = getString("event_name"),
            quantity = getInt("quantity"),
            borrowDate = localDate("borrow_date"),
            dueDate = localDate("due_date"),
            requestStatus = BackendBorrowRequestStatus.valueOf(getString("request_status")),
            borrowingStatus = getString("borrowing_status")?.let(BackendBorrowingStatus::valueOf),
            notes = getString("notes"),
            rejectionReason = getString("rejection_reason"),
            approvedBy = nullableUuid("approved_by"),
            approvedAt = nullableInstantString("approved_at"),
            rejectedBy = nullableUuid("rejected_by"),
            rejectedAt = nullableInstantString("rejected_at"),
            createdAt = instantString("created_at"),
            updatedAt = instantString("updated_at"),
        )

    private fun ResultSet.toReturnRequestRecord(): ReturnRequestRecord =
        ReturnRequestRecord(
            id = uuid("id"),
            borrowingId = uuid("borrowing_id"),
            requestedBy = uuid("requested_by"),
            returnDate = localDate("return_date"),
            returnedQuantity = getInt("returned_quantity"),
            returnCondition = BackendAssetCondition.valueOf(getString("return_condition")),
            notes = getString("notes"),
            status = BackendReturnRequestStatus.valueOf(getString("status")),
            verifiedBy = nullableUuid("verified_by"),
            verifiedAt = nullableInstantString("verified_at"),
            acceptedQuantity = getInt("accepted_quantity").takeUnless { wasNull() },
            finalCondition = getString("final_condition")?.let(BackendAssetCondition::valueOf),
            verificationNotes = getString("verification_notes"),
            createdAt = instantString("created_at"),
            updatedAt = instantString("updated_at"),
        )
}

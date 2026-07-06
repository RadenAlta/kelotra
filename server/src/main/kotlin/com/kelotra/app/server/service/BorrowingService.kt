package com.kelotra.app.server.service

import com.kelotra.app.server.auth.AuthenticatedUser
import com.kelotra.app.server.dto.BorrowingRequestDto
import com.kelotra.app.server.dto.RejectBorrowingRequestDto
import com.kelotra.app.server.dto.ReturnRequestCreateDto
import com.kelotra.app.server.dto.VerifyReturnRequestDto
import com.kelotra.app.server.model.BackendActivityType
import com.kelotra.app.server.model.BackendAssetCondition
import com.kelotra.app.server.model.BackendBorrowRequestStatus
import com.kelotra.app.server.model.BackendBorrowingStatus
import com.kelotra.app.server.model.BackendNotificationType
import com.kelotra.app.server.model.BorrowingInput
import com.kelotra.app.server.model.BorrowingQuery
import com.kelotra.app.server.model.BorrowingRecord
import com.kelotra.app.server.model.PagedResult
import com.kelotra.app.server.model.ReturnRequestInput
import com.kelotra.app.server.model.VerifyReturnInput
import com.kelotra.app.server.repository.AssetRepository
import com.kelotra.app.server.repository.BorrowingRepository
import com.kelotra.app.server.repository.TransactionRunner
import com.kelotra.app.server.repository.UserRepository
import com.kelotra.app.server.route.activeBorrowingExists
import com.kelotra.app.server.route.activeReturnExists
import com.kelotra.app.server.route.conflict
import com.kelotra.app.server.route.forbidden
import com.kelotra.app.server.route.insufficientStock
import com.kelotra.app.server.route.notFound
import com.kelotra.app.server.route.validationError
import java.time.LocalDate
import java.util.UUID

class BorrowingService(
    private val transactionRunner: TransactionRunner,
    private val borrowingRepository: BorrowingRepository,
    private val assetRepository: AssetRepository,
    private val userRepository: UserRepository,
    private val notificationService: NotificationService,
    private val activityLogService: ActivityLogService,
    private val overdueService: OverdueService,
) {
    suspend fun listAdmin(query: BorrowingQuery): PagedResult<BorrowingRecord> =
        transactionRunner.run {
            overdueService.refreshOverdue()
            borrowingRepository.findPage(query.copy(borrowerId = null))
        }

    suspend fun listMine(actor: AuthenticatedUser, query: BorrowingQuery): PagedResult<BorrowingRecord> =
        transactionRunner.run {
            overdueService.refreshOverdue()
            borrowingRepository.findPage(query.copy(borrowerId = actor.id))
        }

    suspend fun detail(actor: AuthenticatedUser, id: UUID): BorrowingRecord =
        transactionRunner.run {
            overdueService.refreshOverdue()
            val borrowing = borrowingRepository.findById(id)
                ?: notFound("Peminjaman tidak ditemukan.")
            ensureCanRead(actor, borrowing)
            borrowing
        }

    suspend fun create(actor: AuthenticatedUser, request: BorrowingRequestDto): BorrowingRecord =
        transactionRunner.run {
            val borrower = userRepository.findActiveById(actor.id)
                ?: notFound("User peminjam tidak ditemukan.")
            val input = request.toBorrowingInput()
            val asset = assetRepository.findActiveById(input.assetId)
                ?: notFound("Aset tidak ditemukan atau sudah dihapus.")

            if (input.quantity > asset.availableQuantity) {
                insufficientStock("Jumlah pinjam melebihi stok tersedia.")
            }
            if (borrowingRepository.hasActiveBorrowing(input.assetId, actor.id)) {
                activeBorrowingExists()
            }

            val borrowing = borrowingRepository.create(input, borrower)
            notificationService.notifyUser(
                userId = actor.id,
                type = BackendNotificationType.BORROWING_REQUESTED,
                title = "Pengajuan berhasil dikirim",
                message = "Pengajuan peminjaman ${asset.name} menunggu persetujuan Admin.",
                relatedAssetId = asset.id,
                relatedBorrowingId = borrowing.id,
            )
            notificationService.notifyActiveAdmins(
                type = BackendNotificationType.BORROWING_REQUESTED,
                title = "Pengajuan peminjaman baru",
                message = "${borrower.name} mengajukan peminjaman ${asset.name}.",
                relatedAssetId = asset.id,
                relatedBorrowingId = borrowing.id,
            )
            activityLogService.record(
                actor = actor,
                type = BackendActivityType.BORROWING_REQUESTED,
                description = "${borrower.name} mengajukan peminjaman ${asset.name}.",
                relatedAssetId = asset.id,
                relatedBorrowingId = borrowing.id,
            )
            borrowing
        }

    suspend fun approve(actor: AuthenticatedUser, id: UUID): BorrowingRecord =
        transactionRunner.run {
            val borrowing = borrowingRepository.findByIdForUpdate(id)
                ?: notFound("Peminjaman tidak ditemukan.")
            if (borrowing.requestStatus != BackendBorrowRequestStatus.PENDING) {
                conflict("Pengajuan peminjaman sudah diproses.")
            }

            val asset = assetRepository.findInventoryForUpdate(borrowing.assetId)
                ?: notFound("Aset tidak ditemukan atau sudah dihapus.")
            if (asset.availableQuantity < borrowing.quantity) {
                insufficientStock("Stok tersedia tidak cukup saat persetujuan.")
            }

            if (!assetRepository.decrementAvailableQuantity(asset.id, borrowing.quantity)) {
                insufficientStock("Stok tersedia tidak cukup saat persetujuan.")
            }
            if (!borrowingRepository.approve(id, actor.id)) {
                conflict("Pengajuan peminjaman sudah diproses.")
            }

            notificationService.notifyUser(
                userId = borrowing.borrowerId,
                type = BackendNotificationType.BORROWING_APPROVED,
                title = "Peminjaman disetujui",
                message = "Peminjaman ${borrowing.assetName} disetujui.",
                relatedAssetId = borrowing.assetId,
                relatedBorrowingId = borrowing.id,
            )
            activityLogService.record(
                actor = actor,
                type = BackendActivityType.BORROWING_APPROVED,
                description = "Peminjaman ${borrowing.assetName} disetujui.",
                relatedAssetId = borrowing.assetId,
                relatedBorrowingId = borrowing.id,
            )
            requireNotNull(borrowingRepository.findById(id))
        }

    suspend fun reject(actor: AuthenticatedUser, id: UUID, request: RejectBorrowingRequestDto): BorrowingRecord =
        transactionRunner.run {
            val reason = request.reason?.trim().orEmpty()
            if (reason.isBlank()) {
                validationError(details = mapOf("reason" to "Alasan penolakan wajib diisi."))
            }

            val borrowing = borrowingRepository.findByIdForUpdate(id)
                ?: notFound("Peminjaman tidak ditemukan.")
            if (borrowing.requestStatus != BackendBorrowRequestStatus.PENDING) {
                conflict("Pengajuan peminjaman sudah diproses.")
            }
            if (!borrowingRepository.reject(id, actor.id, reason)) {
                conflict("Pengajuan peminjaman sudah diproses.")
            }

            notificationService.notifyUser(
                userId = borrowing.borrowerId,
                type = BackendNotificationType.BORROWING_REJECTED,
                title = "Pengajuan peminjaman ditolak",
                message = "Pengajuan ${borrowing.assetName} ditolak: $reason",
                relatedAssetId = borrowing.assetId,
                relatedBorrowingId = borrowing.id,
            )
            activityLogService.record(
                actor = actor,
                type = BackendActivityType.BORROWING_REJECTED,
                description = "Peminjaman ${borrowing.assetName} ditolak.",
                relatedAssetId = borrowing.assetId,
                relatedBorrowingId = borrowing.id,
            )
            requireNotNull(borrowingRepository.findById(id))
        }

    suspend fun requestReturn(
        actor: AuthenticatedUser,
        id: UUID,
        request: ReturnRequestCreateDto,
    ): BorrowingRecord =
        transactionRunner.run {
            overdueService.refreshOverdue()
            val borrowing = borrowingRepository.findByIdForUpdate(id)
                ?: notFound("Peminjaman tidak ditemukan.")
            ensureOwner(actor, borrowing)

            if (borrowingRepository.findPendingReturnRequestForUpdate(id) != null) {
                activeReturnExists()
            }
            if (!BorrowingStatusPolicy.canRequestReturn(borrowing.requestStatus, borrowing.borrowingStatus)) {
                conflict("Peminjaman belum dapat diajukan pengembaliannya.")
            }

            val input = request.toReturnRequestInput()
            if (input.returnedQuantity != borrowing.quantity) {
                validationError(details = mapOf("returnedQuantity" to "Jumlah pengembalian harus sama dengan jumlah pinjam."))
            }
            if (input.returnDate < borrowing.borrowDate) {
                validationError(details = mapOf("returnDate" to "Tanggal pengembalian tidak boleh sebelum tanggal pinjam."))
            }

            borrowingRepository.createReturnRequest(id, actor.id, input)
            if (!borrowingRepository.markReturnRequested(id)) {
                conflict("Status peminjaman tidak dapat diubah menjadi menunggu verifikasi.")
            }

            notificationService.notifyUser(
                userId = actor.id,
                type = BackendNotificationType.RETURN_REQUESTED,
                title = "Pengembalian sedang diverifikasi",
                message = "Pengembalian ${borrowing.assetName} menunggu verifikasi Admin.",
                relatedAssetId = borrowing.assetId,
                relatedBorrowingId = borrowing.id,
            )
            notificationService.notifyActiveAdmins(
                type = BackendNotificationType.RETURN_REQUESTED,
                title = "Pengajuan pengembalian baru",
                message = "${borrowing.borrowerName} mengajukan pengembalian ${borrowing.assetName}.",
                relatedAssetId = borrowing.assetId,
                relatedBorrowingId = borrowing.id,
            )
            activityLogService.record(
                actor = actor,
                type = BackendActivityType.RETURN_REQUESTED,
                description = "${borrowing.borrowerName} mengajukan pengembalian ${borrowing.assetName}.",
                relatedAssetId = borrowing.assetId,
                relatedBorrowingId = borrowing.id,
            )
            requireNotNull(borrowingRepository.findById(id))
        }

    suspend fun verifyReturn(
        actor: AuthenticatedUser,
        id: UUID,
        request: VerifyReturnRequestDto,
    ): BorrowingRecord =
        transactionRunner.run {
            val borrowing = borrowingRepository.findByIdForUpdate(id)
                ?: notFound("Peminjaman tidak ditemukan.")
            val returnRequest = borrowingRepository.findPendingReturnRequestForUpdate(id)
                ?: conflict("Pengajuan pengembalian tidak ditemukan atau sudah diproses.")
            val input = request.toVerifyReturnInput()

            if (input.acceptedQuantity != borrowing.quantity) {
                validationError(details = mapOf("acceptedQuantity" to "Jumlah diterima harus sama dengan jumlah pinjam."))
            }

            assetRepository.findInventoryForUpdate(borrowing.assetId)
                ?: notFound("Aset tidak ditemukan atau sudah dihapus.")

            val assetUpdated = when (input.finalCondition) {
                BackendAssetCondition.GOOD -> assetRepository.applyReturnedGood(borrowing.assetId, borrowing.quantity)
                BackendAssetCondition.DAMAGED -> assetRepository.applyReturnedDamaged(borrowing.assetId)
                BackendAssetCondition.LOST -> assetRepository.applyReturnedLost(borrowing.assetId, borrowing.quantity)
            }
            if (!assetUpdated) {
                conflict("Data stok aset tidak konsisten untuk verifikasi pengembalian.")
            }
            if (!borrowingRepository.verifyReturn(returnRequest.id, actor.id, input)) {
                conflict("Pengajuan pengembalian sudah diproses.")
            }
            if (!borrowingRepository.markReturned(id)) {
                conflict("Status peminjaman tidak dapat diubah menjadi dikembalikan.")
            }

            val title = when (input.finalCondition) {
                BackendAssetCondition.GOOD -> "Pengembalian berhasil dikonfirmasi"
                BackendAssetCondition.DAMAGED -> "Pengembalian dikonfirmasi dengan kondisi rusak"
                BackendAssetCondition.LOST -> "Pengembalian dikonfirmasi dengan status hilang"
            }
            notificationService.notifyUser(
                userId = borrowing.borrowerId,
                type = BackendNotificationType.RETURN_VERIFIED,
                title = title,
                message = "Pengembalian ${borrowing.assetName} sudah diverifikasi Admin.",
                relatedAssetId = borrowing.assetId,
                relatedBorrowingId = borrowing.id,
            )
            activityLogService.record(
                actor = actor,
                type = BackendActivityType.RETURN_VERIFIED,
                description = "Pengembalian ${borrowing.assetName} diverifikasi dengan kondisi ${input.finalCondition.name}.",
                relatedAssetId = borrowing.assetId,
                relatedBorrowingId = borrowing.id,
            )
            requireNotNull(borrowingRepository.findById(id))
        }

    private fun ensureCanRead(actor: AuthenticatedUser, borrowing: BorrowingRecord) {
        if (actor.role.name == "MEMBER") {
            ensureOwner(actor, borrowing)
        }
    }

    private fun ensureOwner(actor: AuthenticatedUser, borrowing: BorrowingRecord) {
        if (borrowing.borrowerId != actor.id) {
            forbidden("Peminjaman tidak dapat diakses oleh user ini.")
        }
    }

    private fun BorrowingRequestDto.toBorrowingInput(): BorrowingInput {
        val errors = mutableMapOf<String, String>()
        val parsedAssetId = assetId?.trim()?.let { runCatching { UUID.fromString(it) }.getOrNull() }
        val normalizedContact = borrowerContact?.trim().orEmpty()
        val normalizedEventName = eventName?.trim().orEmpty()
        val parsedBorrowDate = borrowDate.parseDate("borrowDate", errors)
        val parsedDueDate = dueDate.parseDate("dueDate", errors)

        if (assetId.isNullOrBlank()) errors["assetId"] = "Aset wajib dipilih."
        if (!assetId.isNullOrBlank() && parsedAssetId == null) errors["assetId"] = "Format aset tidak valid."
        if (normalizedContact.isBlank()) errors["borrowerContact"] = "Nomor WhatsApp wajib diisi."
        if (normalizedEventName.isBlank()) errors["eventName"] = "Nama kegiatan wajib diisi."
        if (quantity == null || quantity <= 0) errors["quantity"] = "Jumlah pinjam harus lebih besar dari 0."
        if (parsedBorrowDate != null && parsedDueDate != null && parsedDueDate < parsedBorrowDate) {
            errors["dueDate"] = "Batas pengembalian tidak boleh sebelum tanggal pinjam."
        }
        if (errors.isNotEmpty()) validationError(details = errors)

        return BorrowingInput(
            assetId = requireNotNull(parsedAssetId),
            borrowerContact = normalizedContact,
            eventName = normalizedEventName,
            quantity = requireNotNull(quantity),
            borrowDate = requireNotNull(parsedBorrowDate),
            dueDate = requireNotNull(parsedDueDate),
            notes = notes?.trim().orEmpty(),
        )
    }

    private fun ReturnRequestCreateDto.toReturnRequestInput(): ReturnRequestInput {
        val errors = mutableMapOf<String, String>()
        val parsedReturnDate = returnDate.parseDate("returnDate", errors)
        val parsedCondition = returnCondition.parseCondition("returnCondition", errors)
        if (returnedQuantity == null || returnedQuantity <= 0) {
            errors["returnedQuantity"] = "Jumlah barang dikembalikan harus lebih besar dari 0."
        }
        if (errors.isNotEmpty()) validationError(details = errors)

        return ReturnRequestInput(
            returnDate = requireNotNull(parsedReturnDate),
            returnedQuantity = requireNotNull(returnedQuantity),
            returnCondition = requireNotNull(parsedCondition),
            notes = notes?.trim().orEmpty(),
        )
    }

    private fun VerifyReturnRequestDto.toVerifyReturnInput(): VerifyReturnInput {
        val errors = mutableMapOf<String, String>()
        val parsedCondition = finalCondition.parseCondition("finalCondition", errors)
        if (acceptedQuantity == null || acceptedQuantity <= 0) {
            errors["acceptedQuantity"] = "Jumlah diterima harus lebih besar dari 0."
        }
        if (errors.isNotEmpty()) validationError(details = errors)

        return VerifyReturnInput(
            acceptedQuantity = requireNotNull(acceptedQuantity),
            finalCondition = requireNotNull(parsedCondition),
            notes = notes?.trim().orEmpty(),
        )
    }

    private fun String?.parseDate(field: String, errors: MutableMap<String, String>): LocalDate? {
        val value = this?.trim().orEmpty()
        if (value.isBlank()) {
            errors[field] = "Tanggal wajib diisi."
            return null
        }
        return runCatching { LocalDate.parse(value) }.getOrElse {
            errors[field] = "Format tanggal harus yyyy-MM-dd."
            null
        }
    }

    private fun String?.parseCondition(field: String, errors: MutableMap<String, String>): BackendAssetCondition? {
        val value = this?.trim().orEmpty()
        if (value.isBlank()) {
            errors[field] = "Kondisi wajib diisi."
            return null
        }
        return runCatching { BackendAssetCondition.valueOf(value.uppercase()) }.getOrElse {
            errors[field] = "Kondisi harus GOOD, DAMAGED, atau LOST."
            null
        }
    }
}

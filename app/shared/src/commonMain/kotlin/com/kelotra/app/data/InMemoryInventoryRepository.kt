package com.kelotra.app.data

import com.kelotra.app.domain.model.Asset
import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.BorrowRequestStatus
import com.kelotra.app.domain.model.Borrowing
import com.kelotra.app.domain.model.BorrowingRequestFormData
import com.kelotra.app.domain.model.BorrowingStatus
import com.kelotra.app.domain.model.Category
import com.kelotra.app.domain.model.ActivityType
import com.kelotra.app.domain.model.InventoryActivity
import com.kelotra.app.domain.model.MemberNotification
import com.kelotra.app.domain.model.ReturnRequestFormData
import com.kelotra.app.domain.model.ReturnVerificationFormData
import com.kelotra.app.domain.model.UserRole
import com.kelotra.app.domain.validation.AssetFormData
import com.kelotra.app.domain.validation.AssetFormValidator
import com.kelotra.app.domain.validation.BorrowingFormValidator
import com.kelotra.app.domain.validation.CategoryFormData
import com.kelotra.app.domain.validation.CategoryFormValidator
import com.kelotra.app.domain.validation.ReturnFormValidator
import com.kelotra.app.data.persistence.KelotraPersistence
import com.kelotra.app.data.persistence.NoOpKelotraPersistence
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

sealed class RepositoryResult<out T> {
    data class Success<T>(val data: T) : RepositoryResult<T>()
    data class Error(val message: String) : RepositoryResult<Nothing>()
}

class InMemoryInventoryRepository(
    initialAssets: List<Asset> = defaultAssets,
    initialCategories: List<Category> = defaultCategories,
    initialBorrowings: List<Borrowing> = defaultBorrowings,
    initialActivities: List<InventoryActivity> = defaultActivities,
    private val now: () -> String = { "2026-07-05" },
    private val persistence: KelotraPersistence = NoOpKelotraPersistence,
    loadPersistedState: Boolean = true,
) {
    private val restoredState = if (loadPersistedState) persistence.load() else null
    private val assets = (restoredState?.assets ?: initialAssets).toMutableList()
    private val categories = (restoredState?.categories ?: initialCategories).toMutableList()
    private val borrowings = (restoredState?.borrowings ?: initialBorrowings).toMutableList()
    private val activities = (restoredState?.activities ?: initialActivities).toMutableList()
    private var currentUserRole = restoredState?.currentUserRole
    private var stateVersion = 0
    private var nextAssetIndex = 1
    private var nextCategoryIndex = 1
    private var nextBorrowingIndex = 1
    private var nextActivityIndex = 1
    private val _state = MutableStateFlow(currentState())
    val state: StateFlow<KelotraRepositoryState> = _state

    init {
        resetIndexes()
    }

    fun getAssets(): List<Asset> = assets.toList()

    fun getCategories(): List<Category> = categories.toList()

    fun getCurrentUserRole(): UserRole? = currentUserRole

    fun setCurrentUserRole(role: UserRole?) {
        currentUserRole = role
        publishState()
    }

    fun resetDemoData() {
        val activeRole = currentUserRole
        assets.resetWith(defaultAssets)
        categories.resetWith(defaultCategories)
        borrowings.resetWith(defaultBorrowings)
        activities.resetWith(defaultActivities)
        currentUserRole = activeRole
        resetIndexes()
        persistence.clear()
        publishState()
    }

    fun findAssetById(id: String): Asset? =
        assets.firstOrNull { it.id == id }

    fun countAssetsInCategory(categoryId: String): Int =
        assets.count { it.categoryId == categoryId }

    fun getBorrowings(currentDate: String = now()): List<Borrowing> {
        updateOverdueStatuses(currentDate)
        return borrowings.toList()
    }

    fun getBorrowingsForUser(borrowerId: String, currentDate: String = now()): List<Borrowing> =
        getBorrowings(currentDate).filter { it.borrowerId == borrowerId }

    fun getActivityHistory(): List<InventoryActivity> =
        activities.toList().asReversed()

    fun getNotificationsForUser(borrowerId: String, currentDate: String = now()): List<MemberNotification> {
        val userBorrowings = getBorrowingsForUser(borrowerId, currentDate)
        return userBorrowings.flatMap { borrowing ->
            buildList {
                when (borrowing.requestStatus) {
                    BorrowRequestStatus.PENDING -> add(
                        MemberNotification(
                            id = "notif-pending-${borrowing.id}",
                            title = "Pengajuan dikirim",
                            description = "Pengajuan ${borrowing.assetName} untuk ${borrowing.eventName} menunggu persetujuan admin.",
                            timestamp = borrowing.borrowDate,
                        ),
                    )
                    BorrowRequestStatus.APPROVED -> add(
                        MemberNotification(
                            id = "notif-approved-${borrowing.id}",
                            title = "Pengajuan disetujui",
                            description = "${borrowing.assetName} untuk ${borrowing.eventName} sudah disetujui.",
                            timestamp = borrowing.borrowDate,
                        ),
                    )
                    BorrowRequestStatus.REJECTED -> add(
                        MemberNotification(
                            id = "notif-rejected-${borrowing.id}",
                            title = "Pengajuan ditolak",
                            description = borrowing.rejectionReason ?: "Pengajuan ${borrowing.assetName} ditolak admin.",
                            timestamp = borrowing.borrowDate,
                        ),
                    )
                }

                if (
                    borrowing.requestStatus == BorrowRequestStatus.APPROVED &&
                    borrowing.borrowingStatus == BorrowingStatus.BORROWED &&
                    borrowing.dueDate >= currentDate
                ) {
                    add(
                        MemberNotification(
                            id = "notif-due-${borrowing.id}",
                            title = "Batas pengembalian mendekat",
                            description = "${borrowing.assetName} perlu dikembalikan paling lambat ${borrowing.dueDate}.",
                            timestamp = currentDate,
                        ),
                    )
                }

                if (borrowing.borrowingStatus == BorrowingStatus.RETURN_REQUESTED) {
                    add(
                        MemberNotification(
                            id = "notif-return-requested-${borrowing.id}",
                            title = "Pengembalian sedang diverifikasi",
                            description = "Admin sedang memeriksa pengembalian ${borrowing.assetName}.",
                            timestamp = borrowing.returnDate ?: currentDate,
                        ),
                    )
                }

                if (borrowing.borrowingStatus == BorrowingStatus.RETURNED) {
                    add(
                        MemberNotification(
                            id = "notif-returned-${borrowing.id}",
                            title = "Pengembalian berhasil dikonfirmasi",
                            description = "${borrowing.assetName} sudah selesai diverifikasi admin.",
                            timestamp = borrowing.returnDate ?: currentDate,
                        ),
                    )
                }
            }
        }
    }

    fun createAsset(form: AssetFormData): RepositoryResult<Asset> {
        val preparedForm = form.withResolvedCategoryName()
        val validation = AssetFormValidator.validate(preparedForm)
        if (!validation.isValid) {
            return RepositoryResult.Error("Form aset belum valid.")
        }

        if (assets.any { it.assetCode.equals(preparedForm.assetCode.trim(), ignoreCase = true) }) {
            return RepositoryResult.Error("Kode aset sudah digunakan.")
        }

        val timestamp = now()
        val asset = Asset(
            id = nextAssetId(),
            name = preparedForm.name.trim(),
            assetCode = preparedForm.assetCode.trim(),
            categoryId = preparedForm.categoryId,
            categoryName = preparedForm.categoryName.trim(),
            quantity = preparedForm.quantity ?: 0,
            availableQuantity = preparedForm.availableQuantity ?: 0,
            condition = preparedForm.condition,
            location = preparedForm.location.trim(),
            description = preparedForm.description.trim(),
            createdAt = timestamp,
            updatedAt = timestamp,
        )

        assets.add(asset)
        addActivity(
            title = "Aset ditambah",
            description = "${asset.name} (${asset.assetCode}) ditambahkan ke Data Aset.",
            type = ActivityType.ASSET_CREATED,
        )
        publishState()
        return RepositoryResult.Success(asset)
    }

    fun updateAsset(assetId: String, form: AssetFormData): RepositoryResult<Asset> {
        val index = assets.indexOfFirst { it.id == assetId }
        if (index == -1) {
            return RepositoryResult.Error("Aset tidak ditemukan.")
        }

        val preparedForm = form.withResolvedCategoryName()
        val validation = AssetFormValidator.validate(preparedForm)
        if (!validation.isValid) {
            return RepositoryResult.Error("Form aset belum valid.")
        }

        if (assets.any { it.id != assetId && it.assetCode.equals(preparedForm.assetCode.trim(), ignoreCase = true) }) {
            return RepositoryResult.Error("Kode aset sudah digunakan.")
        }

        val previous = assets[index]
        val updated = previous.copy(
            name = preparedForm.name.trim(),
            assetCode = preparedForm.assetCode.trim(),
            categoryId = preparedForm.categoryId,
            categoryName = preparedForm.categoryName.trim(),
            quantity = preparedForm.quantity ?: previous.quantity,
            availableQuantity = preparedForm.availableQuantity ?: previous.availableQuantity,
            condition = preparedForm.condition,
            location = preparedForm.location.trim(),
            description = preparedForm.description.trim(),
            updatedAt = now(),
        )

        assets[index] = updated
        addActivity(
            title = "Aset diubah",
            description = "${updated.name} (${updated.assetCode}) diperbarui.",
            type = ActivityType.UPDATED,
        )
        publishState()
        return RepositoryResult.Success(updated)
    }

    fun deleteAsset(assetId: String): RepositoryResult<Unit> {
        if (assets.none { it.id == assetId }) {
            return RepositoryResult.Error("Aset tidak ditemukan.")
        }
        if (hasActiveBorrowingsForAsset(assetId)) {
            return RepositoryResult.Error("Aset masih memiliki peminjaman aktif.")
        }

        assets.removeAll { it.id == assetId }
        addActivity(
            title = "Aset dihapus",
            description = "Satu data aset dihapus dari repository lokal.",
            type = ActivityType.ASSET_DELETED,
        )
        publishState()
        return RepositoryResult.Success(Unit)
    }

    fun createCategory(form: CategoryFormData): RepositoryResult<Category> {
        val validation = CategoryFormValidator.validate(form)
        if (!validation.isValid) {
            return RepositoryResult.Error("Form kategori belum valid.")
        }
        if (categories.any { it.name.equals(form.name.trim(), ignoreCase = true) }) {
            return RepositoryResult.Error("Nama kategori sudah digunakan.")
        }

        val category = Category(
            id = nextCategoryId(),
            name = form.name.trim(),
            description = form.description.trim(),
            iconName = form.iconName.ifBlank { "category" }.trim(),
            createdAt = now(),
        )

        categories.add(category)
        addActivity(
            title = "Kategori ditambah",
            description = "Kategori ${category.name} ditambahkan ke daftar kategori aset.",
            type = ActivityType.UPDATED,
        )
        publishState()
        return RepositoryResult.Success(category)
    }

    fun updateCategory(categoryId: String, form: CategoryFormData): RepositoryResult<Category> {
        val index = categories.indexOfFirst { it.id == categoryId }
        if (index == -1) {
            return RepositoryResult.Error("Kategori tidak ditemukan.")
        }

        val validation = CategoryFormValidator.validate(form)
        if (!validation.isValid) {
            return RepositoryResult.Error("Form kategori belum valid.")
        }
        if (categories.any { it.id != categoryId && it.name.equals(form.name.trim(), ignoreCase = true) }) {
            return RepositoryResult.Error("Nama kategori sudah digunakan.")
        }

        val updated = categories[index].copy(
            name = form.name.trim(),
            description = form.description.trim(),
            iconName = form.iconName.ifBlank { "category" }.trim(),
        )
        categories[index] = updated

        for (assetIndex in assets.indices) {
            val asset = assets[assetIndex]
            if (asset.categoryId == categoryId) {
                assets[assetIndex] = asset.copy(
                    categoryName = updated.name,
                    updatedAt = now(),
                )
            }
        }

        addActivity(
            title = "Kategori diubah",
            description = "Kategori ${updated.name} diperbarui.",
            type = ActivityType.UPDATED,
        )
        publishState()
        return RepositoryResult.Success(updated)
    }

    fun deleteCategory(categoryId: String): RepositoryResult<Unit> {
        if (assets.any { it.categoryId == categoryId }) {
            return RepositoryResult.Error("Kategori masih dipakai oleh aset.")
        }

        val removed = categories.removeAll { it.id == categoryId }
        return if (removed) {
            addActivity(
                title = "Kategori dihapus",
                description = "Satu kategori aset dihapus dari repository lokal.",
                type = ActivityType.UPDATED,
            )
            publishState()
            RepositoryResult.Success(Unit)
        } else {
            RepositoryResult.Error("Kategori tidak ditemukan.")
        }
    }

    fun requestBorrowing(form: BorrowingRequestFormData): RepositoryResult<Borrowing> {
        val asset = findAssetById(form.assetId)
            ?: return RepositoryResult.Error("Aset tidak ditemukan.")
        val validation = BorrowingFormValidator.validate(form, asset.availableQuantity)
        if (!validation.isValid) {
            return RepositoryResult.Error("Form pengajuan belum valid.")
        }
        if (hasActiveBorrowingForAsset(form.borrowerId, form.assetId)) {
            return RepositoryResult.Error("Kamu masih memiliki pengajuan atau peminjaman aktif untuk aset ini.")
        }

        val borrowing = Borrowing(
            id = nextBorrowingId(),
            assetId = asset.id,
            assetName = asset.name,
            borrowerId = form.borrowerId,
            borrowerName = form.borrowerName.trim(),
            borrowerContact = form.borrowerContact.trim(),
            eventName = form.eventName.trim(),
            quantity = form.quantity ?: 0,
            borrowDate = form.borrowDate.trim(),
            dueDate = form.dueDate.trim(),
            returnDate = null,
            requestStatus = BorrowRequestStatus.PENDING,
            borrowingStatus = BorrowingStatus.BORROWED,
            returnCondition = null,
            notes = form.notes.trim(),
            rejectionReason = null,
        )

        borrowings.add(borrowing)
        addActivity(
            title = "Pengajuan peminjaman dibuat",
            description = "${borrowing.borrowerName} mengajukan ${borrowing.assetName} untuk ${borrowing.eventName}.",
            type = ActivityType.BORROWED,
        )
        publishState()
        return RepositoryResult.Success(borrowing)
    }

    fun approveBorrowing(borrowingId: String): RepositoryResult<Borrowing> {
        val borrowingIndex = borrowings.indexOfFirst { it.id == borrowingId }
        if (borrowingIndex == -1) {
            return RepositoryResult.Error("Pengajuan tidak ditemukan.")
        }

        val borrowing = borrowings[borrowingIndex]
        if (borrowing.requestStatus != BorrowRequestStatus.PENDING) {
            return RepositoryResult.Error("Pengajuan sudah diproses.")
        }

        val assetIndex = assets.indexOfFirst { it.id == borrowing.assetId }
        if (assetIndex == -1) {
            return RepositoryResult.Error("Aset tidak ditemukan.")
        }

        val asset = assets[assetIndex]
        if (borrowing.quantity > asset.availableQuantity) {
            return RepositoryResult.Error("Stok tersedia tidak mencukupi.")
        }

        assets[assetIndex] = asset.copy(
            availableQuantity = asset.availableQuantity - borrowing.quantity,
            updatedAt = now(),
        )
        val updated = borrowing.copy(
            requestStatus = BorrowRequestStatus.APPROVED,
            borrowingStatus = BorrowingStatus.BORROWED,
        )
        borrowings[borrowingIndex] = updated
        addActivity(
            title = "Peminjaman disetujui",
            description = "${updated.borrowerName} meminjam ${updated.quantity} ${updated.assetName}.",
            type = ActivityType.BORROW_APPROVED,
        )
        publishState()
        return RepositoryResult.Success(updated)
    }

    fun rejectBorrowing(borrowingId: String, reason: String): RepositoryResult<Borrowing> {
        val borrowingIndex = borrowings.indexOfFirst { it.id == borrowingId }
        if (borrowingIndex == -1) {
            return RepositoryResult.Error("Pengajuan tidak ditemukan.")
        }

        val borrowing = borrowings[borrowingIndex]
        if (borrowing.requestStatus != BorrowRequestStatus.PENDING) {
            return RepositoryResult.Error("Pengajuan sudah diproses.")
        }

        val updated = borrowing.copy(
            requestStatus = BorrowRequestStatus.REJECTED,
            rejectionReason = reason.ifBlank { "Tidak ada alasan tambahan." },
        )
        borrowings[borrowingIndex] = updated
        addActivity(
            title = "Peminjaman ditolak",
            description = "Pengajuan ${updated.assetName} dari ${updated.borrowerName} ditolak.",
            type = ActivityType.BORROW_REJECTED,
        )
        publishState()
        return RepositoryResult.Success(updated)
    }

    fun requestReturn(borrowingId: String, form: ReturnRequestFormData): RepositoryResult<Borrowing> {
        val borrowingIndex = borrowings.indexOfFirst { it.id == borrowingId }
        if (borrowingIndex == -1) {
            return RepositoryResult.Error("Peminjaman tidak ditemukan.")
        }

        val borrowing = borrowings[borrowingIndex]
        if (borrowing.requestStatus != BorrowRequestStatus.APPROVED) {
            return RepositoryResult.Error("Peminjaman belum disetujui.")
        }
        if (borrowing.borrowingStatus == BorrowingStatus.RETURNED) {
            return RepositoryResult.Error("Peminjaman sudah dikembalikan.")
        }
        if (borrowing.borrowingStatus == BorrowingStatus.RETURN_REQUESTED) {
            return RepositoryResult.Error("Pengembalian sedang menunggu verifikasi admin.")
        }
        if (borrowing.borrowingStatus != BorrowingStatus.BORROWED && borrowing.borrowingStatus != BorrowingStatus.OVERDUE) {
            return RepositoryResult.Error("Peminjaman tidak dapat diajukan pengembaliannya.")
        }

        val validation = ReturnFormValidator.validateRequest(form, borrowing.quantity)
        if (!validation.isValid) {
            return RepositoryResult.Error("Form pengembalian belum valid.")
        }

        val updated = borrowing.copy(
            borrowingStatus = BorrowingStatus.RETURN_REQUESTED,
            returnDate = form.returnDate.trim(),
            returnCondition = form.returnCondition,
            notes = mergeNotes(borrowing.notes, "Pengembalian: ${form.notes.trim()}"),
        )
        borrowings[borrowingIndex] = updated
        addActivity(
            title = "Pengembalian diajukan",
            description = "${updated.borrowerName} mengajukan pengembalian ${updated.assetName}.",
            type = ActivityType.RETURNED,
        )
        publishState()
        return RepositoryResult.Success(updated)
    }

    fun verifyReturn(borrowingId: String, form: ReturnVerificationFormData): RepositoryResult<Borrowing> {
        val borrowingIndex = borrowings.indexOfFirst { it.id == borrowingId }
        if (borrowingIndex == -1) {
            return RepositoryResult.Error("Pengembalian tidak ditemukan.")
        }

        val borrowing = borrowings[borrowingIndex]
        if (borrowing.borrowingStatus != BorrowingStatus.RETURN_REQUESTED) {
            return RepositoryResult.Error("Pengembalian belum diajukan.")
        }

        val validation = ReturnFormValidator.validateVerification(form, borrowing.quantity)
        if (!validation.isValid) {
            return RepositoryResult.Error("Form verifikasi belum valid.")
        }

        val assetIndex = assets.indexOfFirst { it.id == borrowing.assetId }
        if (assetIndex == -1) {
            return RepositoryResult.Error("Aset tidak ditemukan.")
        }

        val acceptedQuantity = form.acceptedQuantity ?: 0
        val asset = assets[assetIndex]
        val updatedAsset = when (form.returnCondition) {
            AssetCondition.GOOD -> asset.copy(
                availableQuantity = (asset.availableQuantity + acceptedQuantity).coerceAtMost(asset.quantity),
                updatedAt = now(),
            )
            AssetCondition.DAMAGED,
            AssetCondition.LOST -> asset.copy(
                condition = form.returnCondition,
                updatedAt = now(),
            )
        }
        assets[assetIndex] = updatedAsset

        val updatedBorrowing = borrowing.copy(
            borrowingStatus = BorrowingStatus.RETURNED,
            returnCondition = form.returnCondition,
            notes = mergeNotes(borrowing.notes, "Verifikasi admin: ${form.notes.trim()}"),
        )
        borrowings[borrowingIndex] = updatedBorrowing
        addActivity(
            title = "Pengembalian diverifikasi",
            description = "${updatedBorrowing.assetName} dari ${updatedBorrowing.borrowerName} dikonfirmasi ${form.returnCondition.label}.",
            type = ActivityType.RETURN_VERIFIED,
        )
        if (form.returnCondition == AssetCondition.DAMAGED || form.returnCondition == AssetCondition.LOST) {
            addActivity(
                title = "Aset ditandai ${form.returnCondition.label}",
                description = "${updatedBorrowing.assetName} ditandai ${form.returnCondition.label.lowercase()} setelah pengembalian.",
                type = ActivityType.ASSET_FLAGGED,
            )
        }
        publishState()
        return RepositoryResult.Success(updatedBorrowing)
    }

    fun updateOverdueStatuses(currentDate: String = now()) {
        var hasChanges = false
        for (index in borrowings.indices) {
            val borrowing = borrowings[index]
            if (
                borrowing.requestStatus == BorrowRequestStatus.APPROVED &&
                borrowing.borrowingStatus == BorrowingStatus.BORROWED &&
                borrowing.dueDate < currentDate
            ) {
                borrowings[index] = borrowing.copy(borrowingStatus = BorrowingStatus.OVERDUE)
                hasChanges = true
            }
        }
        if (hasChanges) {
            publishState()
        }
    }

    fun findActiveBorrowingForAsset(borrowerId: String, assetId: String): Borrowing? =
        borrowings.firstOrNull { borrowing ->
            borrowing.borrowerId == borrowerId &&
                borrowing.assetId == assetId &&
                borrowing.isActiveBorrowing()
        }

    fun hasActiveBorrowingForAsset(borrowerId: String, assetId: String): Boolean =
        findActiveBorrowingForAsset(borrowerId, assetId) != null

    fun hasActiveBorrowingsForAsset(assetId: String): Boolean =
        borrowings.any { borrowing ->
            borrowing.assetId == assetId && borrowing.isActiveBorrowing()
        }

    private fun AssetFormData.withResolvedCategoryName(): AssetFormData {
        val category = categories.firstOrNull { it.id == categoryId }
        return if (category == null) {
            copy(categoryName = categoryName)
        } else {
            copy(categoryName = category.name)
        }
    }

    private fun nextAssetId(): String =
        "asset-${nextAssetIndex++}"

    private fun nextCategoryId(): String =
        "cat-${nextCategoryIndex++}"

    private fun nextBorrowingId(): String =
        "borrowing-${nextBorrowingIndex++}"

    private fun nextActivityId(): String =
        "activity-${nextActivityIndex++}"

    private fun addActivity(
        title: String,
        description: String,
        type: ActivityType,
    ) {
        activities.add(
            InventoryActivity(
                id = nextActivityId(),
                title = title,
                description = description,
                timestamp = now(),
                type = type,
            ),
        )
    }

    private fun Borrowing.isActiveBorrowing(): Boolean =
        requestStatus == BorrowRequestStatus.PENDING ||
            (
                requestStatus == BorrowRequestStatus.APPROVED &&
                    borrowingStatus in setOf(
                        BorrowingStatus.BORROWED,
                        BorrowingStatus.OVERDUE,
                        BorrowingStatus.RETURN_REQUESTED,
                    )
                )

    private fun currentState(): KelotraRepositoryState =
        KelotraRepositoryState(
            assets = assets.toList(),
            categories = categories.toList(),
            borrowings = borrowings.toList(),
            activities = activities.toList(),
            currentUserRole = currentUserRole,
            version = stateVersion,
        )

    private fun publishState(persist: Boolean = true) {
        stateVersion += 1
        val nextState = currentState()
        _state.value = nextState
        if (persist) {
            persistence.save(nextState)
        }
    }

    private fun resetIndexes() {
        nextAssetIndex = nextIndexAfter(assets.map { it.id }, "asset-")
        nextCategoryIndex = nextIndexAfter(categories.map { it.id }, "cat-")
        nextBorrowingIndex = nextIndexAfter(borrowings.map { it.id }, "borrowing-")
        nextActivityIndex = nextIndexAfter(activities.map { it.id }, "activity-")
    }

    private fun nextIndexAfter(ids: List<String>, prefix: String): Int =
        ids.mapNotNull { id -> id.removePrefix(prefix).toIntOrNull() }
            .maxOrNull()
            ?.plus(1)
            ?: 1

    private fun <T> MutableList<T>.resetWith(values: List<T>) {
        clear()
        addAll(values)
    }

    private fun mergeNotes(existing: String, addition: String): String =
        listOf(existing, addition)
            .filter { it.isNotBlank() }
            .joinToString(separator = "\n")

    companion object {
        val defaultCategories = listOf(
            Category(
                id = "cat-audio",
                name = "Audio",
                description = "Perangkat audio dan kelengkapan suara.",
                iconName = "audio",
                createdAt = "1 Juli 2026",
            ),
            Category(
                id = "cat-electronics",
                name = "Elektronik",
                description = "Perangkat elektronik pendukung kegiatan.",
                iconName = "electronics",
                createdAt = "1 Juli 2026",
            ),
            Category(
                id = "cat-event",
                name = "Perlengkapan Acara",
                description = "Inventaris untuk kebutuhan acara dan kepanitiaan.",
                iconName = "event",
                createdAt = "1 Juli 2026",
            ),
            Category(
                id = "cat-promo",
                name = "Promosi",
                description = "Media publikasi dan kebutuhan promosi.",
                iconName = "campaign",
                createdAt = "1 Juli 2026",
            ),
        )

        val defaultAssets = listOf(
            Asset(
                id = "asset-001",
                name = "Stand Mic",
                assetCode = "AST-001",
                categoryId = "cat-audio",
                categoryName = "Audio",
                quantity = 12,
                availableQuantity = 8,
                condition = AssetCondition.GOOD,
                location = "Gudang Event",
                description = "Stand microphone untuk panggung dan seminar.",
                createdAt = "1 Juli 2026",
                updatedAt = "5 Juli 2026",
            ),
            Asset(
                id = "asset-002",
                name = "Kabel Roll",
                assetCode = "AST-002",
                categoryId = "cat-electronics",
                categoryName = "Elektronik",
                quantity = 20,
                availableQuantity = 14,
                condition = AssetCondition.GOOD,
                location = "Gudang Fakultas",
                description = "Kabel roll untuk kebutuhan listrik acara.",
                createdAt = "1 Juli 2026",
                updatedAt = "5 Juli 2026",
            ),
            Asset(
                id = "asset-003",
                name = "Proyektor Epson",
                assetCode = "AST-003",
                categoryId = "cat-electronics",
                categoryName = "Elektronik",
                quantity = 4,
                availableQuantity = 2,
                condition = AssetCondition.GOOD,
                location = "Ruang Multimedia",
                description = "Proyektor untuk presentasi kelas, rapat, dan seminar.",
                createdAt = "1 Juli 2026",
                updatedAt = "5 Juli 2026",
            ),
            Asset(
                id = "asset-004",
                name = "Kursi Lipat",
                assetCode = "AST-004",
                categoryId = "cat-event",
                categoryName = "Perlengkapan Acara",
                quantity = 50,
                availableQuantity = 42,
                condition = AssetCondition.DAMAGED,
                location = "Aula Utama",
                description = "Sebagian kursi perlu pengecekan engsel sebelum dipakai.",
                createdAt = "1 Juli 2026",
                updatedAt = "5 Juli 2026",
            ),
            Asset(
                id = "asset-005",
                name = "Banner Event",
                assetCode = "AST-005",
                categoryId = "cat-promo",
                categoryName = "Promosi",
                quantity = 6,
                availableQuantity = 5,
                condition = AssetCondition.GOOD,
                location = "Sekretariat Media",
                description = "Banner reusable untuk booth dan area registrasi.",
                createdAt = "1 Juli 2026",
                updatedAt = "5 Juli 2026",
            ),
        )

        val defaultBorrowings = listOf(
            Borrowing(
                id = "borrowing-001",
                assetId = "asset-003",
                assetName = "Proyektor Epson",
                borrowerId = "user-member",
                borrowerName = "Nadia Putri",
                borrowerContact = "0812-3456-7890",
                eventName = "Rapat Koordinasi BEM",
                quantity = 1,
                borrowDate = "2026-07-06",
                dueDate = "2026-07-08",
                returnDate = null,
                requestStatus = BorrowRequestStatus.PENDING,
                borrowingStatus = BorrowingStatus.BORROWED,
                returnCondition = null,
                notes = "Dipakai untuk presentasi program kerja.",
                rejectionReason = null,
            ),
            Borrowing(
                id = "borrowing-002",
                assetId = "asset-001",
                assetName = "Stand Mic",
                borrowerId = "user-member",
                borrowerName = "Nadia Putri",
                borrowerContact = "0812-3456-7890",
                eventName = "Seminar Nasional",
                quantity = 2,
                borrowDate = "2026-07-03",
                dueDate = "2026-07-07",
                returnDate = null,
                requestStatus = BorrowRequestStatus.APPROVED,
                borrowingStatus = BorrowingStatus.BORROWED,
                returnCondition = null,
                notes = "Untuk panggung utama.",
                rejectionReason = null,
            ),
            Borrowing(
                id = "borrowing-003",
                assetId = "asset-005",
                assetName = "Banner Event",
                borrowerId = "user-member",
                borrowerName = "Nadia Putri",
                borrowerContact = "0812-3456-7890",
                eventName = "Open Recruitment",
                quantity = 1,
                borrowDate = "2026-07-01",
                dueDate = "2026-07-04",
                returnDate = "2026-07-04",
                requestStatus = BorrowRequestStatus.APPROVED,
                borrowingStatus = BorrowingStatus.RETURN_REQUESTED,
                returnCondition = AssetCondition.GOOD,
                notes = "Pengembalian diajukan setelah acara selesai.",
                rejectionReason = null,
            ),
        )

        val defaultActivities = listOf(
            InventoryActivity(
                id = "activity-001",
                title = "Aset ditambah",
                description = "Data awal aset Kelotra dimuat ke repository lokal.",
                timestamp = "2026-07-01",
                type = ActivityType.ASSET_CREATED,
            ),
            InventoryActivity(
                id = "activity-002",
                title = "Peminjaman disetujui",
                description = "Stand Mic disetujui untuk Seminar Nasional.",
                timestamp = "2026-07-03",
                type = ActivityType.BORROW_APPROVED,
            ),
            InventoryActivity(
                id = "activity-003",
                title = "Pengembalian diajukan",
                description = "Banner Event menunggu verifikasi pengembalian.",
                timestamp = "2026-07-04",
                type = ActivityType.RETURNED,
            ),
        )
    }
}

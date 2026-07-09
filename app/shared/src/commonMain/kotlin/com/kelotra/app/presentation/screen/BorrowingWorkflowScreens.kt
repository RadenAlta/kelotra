package com.kelotra.app.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kelotra.app.core.date.currentKelotraDate
import com.kelotra.app.core.date.displayDateValidationError
import com.kelotra.app.core.date.formatIsoDateToDisplay
import com.kelotra.app.core.date.parseDisplayDateToIso
import com.kelotra.app.data.InMemoryInventoryRepository
import com.kelotra.app.data.RepositoryResult
import com.kelotra.app.domain.model.Asset
import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.BorrowRequestStatus
import com.kelotra.app.domain.model.Borrowing
import com.kelotra.app.domain.model.BorrowingRequestFormData
import com.kelotra.app.domain.model.BorrowingStatus
import com.kelotra.app.domain.model.Category
import com.kelotra.app.domain.model.CurrentUser
import com.kelotra.app.domain.model.ReturnRequestFormData
import com.kelotra.app.domain.model.ReturnVerificationFormData
import com.kelotra.app.domain.validation.BorrowingFormValidator
import com.kelotra.app.domain.validation.ReturnFormValidator
import com.kelotra.app.presentation.component.ActivityRow
import com.kelotra.app.presentation.component.AssetConditionChip
import com.kelotra.app.presentation.component.InfoGrid
import com.kelotra.app.presentation.component.KelotraDialog
import com.kelotra.app.presentation.component.KelotraDialogType
import com.kelotra.app.presentation.component.KelotraDateField
import com.kelotra.app.presentation.component.LabelChip
import com.kelotra.app.presentation.component.PageHeader
import com.kelotra.app.presentation.component.SectionCard
import com.kelotra.app.presentation.theme.KelotraBorder
import com.kelotra.app.presentation.theme.KelotraCard
import com.kelotra.app.presentation.theme.KelotraDanger
import com.kelotra.app.presentation.theme.KelotraGreen
import com.kelotra.app.presentation.theme.KelotraInfo
import com.kelotra.app.presentation.theme.KelotraMint
import com.kelotra.app.presentation.theme.KelotraMuted
import com.kelotra.app.presentation.theme.KelotraSuccess
import com.kelotra.app.presentation.theme.KelotraText
import com.kelotra.app.presentation.theme.KelotraWarning
import com.kelotra.app.presentation.theme.conditionContainerColor
import com.kelotra.app.presentation.theme.conditionContentColor

@Composable
fun MemberAssetExplorerScreen(
    currentUser: CurrentUser,
    repository: InMemoryInventoryRepository,
    dataVersion: Int,
    onDataChanged: () -> Unit,
    onNavigateToLoans: () -> Unit,
    onNavigateHome: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val assets = remember(dataVersion) { repository.getAssets() }
    val categories = remember(dataVersion) { repository.getCategories() }
    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<String?>(null) }
    var onlyAvailable by remember { mutableStateOf(true) }
    var detailAsset by remember { mutableStateOf<Asset?>(null) }
    var requestAsset by remember { mutableStateOf<Asset?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var feedbackDialog by remember { mutableStateOf<WorkflowDialogState?>(null) }

    fun showDuplicateBorrowingDialog() {
        feedbackDialog = WorkflowDialogState(
            title = "Peminjaman Sudah Ada",
            message = "Kamu sudah memiliki pengajuan atau peminjaman aktif untuk aset ini. Selesaikan proses sebelumnya sebelum mengajukan lagi.",
            type = KelotraDialogType.WARNING,
            primaryButtonText = "Mengerti",
            secondaryButtonText = "Lihat Peminjaman Saya",
            onPrimaryClick = { feedbackDialog = null },
            onSecondaryClick = {
                feedbackDialog = null
                onNavigateToLoans()
            },
        )
    }

    fun showUnavailableAssetDialog() {
        feedbackDialog = WorkflowDialogState(
            title = "Aset Tidak Tersedia",
            message = "Stok aset ini sedang kosong atau belum tersedia untuk dipinjam.",
            type = KelotraDialogType.WARNING,
            primaryButtonText = "Mengerti",
            onPrimaryClick = { feedbackDialog = null },
        )
    }

    fun startBorrowing(asset: Asset) {
        errorMessage = null
        when {
            asset.availableQuantity <= 0 -> showUnavailableAssetDialog()
            repository.findActiveBorrowingForAsset(currentUser.id, asset.id) != null -> showDuplicateBorrowingDialog()
            else -> requestAsset = asset
        }
    }

    fun showBorrowingValidationDialog(errors: Map<String, String>) {
        val dialog = when {
            errors[BorrowingFormValidator.FIELD_QUANTITY]?.contains("melebihi", ignoreCase = true) == true -> WorkflowDialogState(
                title = "Stok Tidak Cukup",
                message = "Jumlah yang kamu ajukan melebihi stok yang tersedia. Silakan kurangi jumlah peminjaman.",
                type = KelotraDialogType.WARNING,
                primaryButtonText = "Mengerti",
                onPrimaryClick = { feedbackDialog = null },
            )
            errors[BorrowingFormValidator.FIELD_DUE_DATE]?.contains("sebelum", ignoreCase = true) == true -> WorkflowDialogState(
                title = "Tanggal Tidak Valid",
                message = "Tanggal pengembalian harus setelah tanggal peminjaman.",
                type = KelotraDialogType.WARNING,
                primaryButtonText = "Mengerti",
                onPrimaryClick = { feedbackDialog = null },
            )
            else -> WorkflowDialogState(
                title = "Data Belum Lengkap",
                message = "Lengkapi semua data yang wajib diisi sebelum mengirim pengajuan.",
                type = KelotraDialogType.INFO,
                primaryButtonText = "Lengkapi Data",
                onPrimaryClick = { feedbackDialog = null },
            )
        }
        feedbackDialog = dialog
    }

    val filteredAssets = assets.filter { asset ->
        val query = searchQuery.trim()
        val matchesQuery = query.isBlank() ||
            asset.name.contains(query, ignoreCase = true) ||
            asset.assetCode.contains(query, ignoreCase = true)
        val matchesCategory = categoryFilter == null || asset.categoryId == categoryFilter
        val matchesAvailability = !onlyAvailable || asset.availableQuantity > 0

        matchesQuery && matchesCategory && matchesAvailability
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeader(
                title = "Jelajahi Aset",
                subtitle = "Cari aset tersedia, lihat detail, lalu ajukan peminjaman.",
            )
        }
        item {
            AssetExplorerFilter(
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                categories = categories,
                selectedCategoryId = categoryFilter,
                onCategorySelected = { categoryFilter = it },
                onlyAvailable = onlyAvailable,
                onOnlyAvailableChange = { onlyAvailable = it },
            )
        }
        item {
            errorMessage?.let {
                WorkflowStateCard("Pengajuan belum berhasil", it, danger = true)
            }
        }
        if (filteredAssets.isEmpty()) {
            item {
                WorkflowStateCard(
                    title = "Aset tidak ditemukan",
                    message = "Ubah kata kunci atau filter kategori untuk melihat aset lain.",
                )
            }
        } else {
            items(filteredAssets, key = { it.id }) { asset ->
                MemberAssetCard(
                    asset = asset,
                    onDetail = { detailAsset = asset },
                    onBorrow = { startBorrowing(asset) },
                )
            }
        }
    }

    detailAsset?.let { asset ->
        MemberAssetDetailDialog(
            asset = asset,
            onDismiss = { detailAsset = null },
            onBorrow = {
                detailAsset = null
                startBorrowing(asset)
            },
        )
    }

    requestAsset?.let { asset ->
        BorrowingRequestDialog(
            currentUser = currentUser,
            asset = asset,
            onDismiss = { requestAsset = null },
            onValidationError = { errors ->
                showBorrowingValidationDialog(errors)
            },
            onSubmit = { form ->
                when (val result = repository.requestBorrowing(form)) {
                    is RepositoryResult.Success -> {
                        errorMessage = null
                        requestAsset = null
                        onDataChanged()
                        feedbackDialog = WorkflowDialogState(
                            title = "Pengajuan Berhasil",
                            message = "Pengajuan peminjaman berhasil dikirim. Admin akan meninjau permintaan kamu.",
                            type = KelotraDialogType.SUCCESS,
                            primaryButtonText = "Lihat Peminjaman Saya",
                            secondaryButtonText = "Kembali ke Beranda",
                            onPrimaryClick = {
                                feedbackDialog = null
                                onNavigateToLoans()
                            },
                            onSecondaryClick = {
                                feedbackDialog = null
                                onNavigateHome()
                            },
                            onDismissClick = { feedbackDialog = null },
                        )
                    }
                    is RepositoryResult.Error -> {
                        errorMessage = null
                        requestAsset = null
                        if (result.message.contains("aktif", ignoreCase = true)) {
                            showDuplicateBorrowingDialog()
                        } else {
                            feedbackDialog = WorkflowDialogState(
                                title = "Pengajuan Gagal",
                                message = "Terjadi kesalahan saat mengirim pengajuan. Silakan coba lagi.",
                                type = KelotraDialogType.ERROR,
                                primaryButtonText = "Coba Lagi",
                                secondaryButtonText = "Batal",
                                onPrimaryClick = {
                                    feedbackDialog = null
                                    requestAsset = asset
                                },
                                onSecondaryClick = { feedbackDialog = null },
                                onDismissClick = { feedbackDialog = null },
                            )
                        }
                    }
                }
            },
        )
    }

    FeedbackDialogHost(dialog = feedbackDialog)
}

@Composable
fun MemberBorrowingsScreen(
    currentUser: CurrentUser,
    repository: InMemoryInventoryRepository,
    dataVersion: Int,
    onDataChanged: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val borrowings = remember(dataVersion) { repository.getBorrowingsForUser(currentUser.id) }
    var selectedTab by remember { mutableStateOf(MemberBorrowingTab.ALL) }
    var detailBorrowing by remember { mutableStateOf<Borrowing?>(null) }
    var returnBorrowing by remember { mutableStateOf<Borrowing?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var feedbackDialog by remember { mutableStateOf<WorkflowDialogState?>(null) }

    fun showReturnValidationDialog(errors: Map<String, String>) {
        feedbackDialog = if (errors[ReturnFormValidator.FIELD_QUANTITY]?.contains("melebihi", ignoreCase = true) == true) {
            WorkflowDialogState(
                title = "Jumlah Tidak Valid",
                message = "Jumlah barang yang dikembalikan tidak boleh melebihi jumlah yang dipinjam.",
                type = KelotraDialogType.WARNING,
                primaryButtonText = "Mengerti",
                onPrimaryClick = { feedbackDialog = null },
            )
        } else {
            WorkflowDialogState(
                title = "Data Belum Lengkap",
                message = "Lengkapi semua data yang wajib diisi sebelum mengirim pengajuan.",
                type = KelotraDialogType.INFO,
                primaryButtonText = "Lengkapi Data",
                onPrimaryClick = { feedbackDialog = null },
            )
        }
    }

    val filteredBorrowings = borrowings.filter { borrowing ->
        when (selectedTab) {
            MemberBorrowingTab.ALL -> true
            MemberBorrowingTab.PENDING -> borrowing.requestStatus == BorrowRequestStatus.PENDING
            MemberBorrowingTab.BORROWED -> borrowing.requestStatus == BorrowRequestStatus.APPROVED &&
                (borrowing.borrowingStatus == BorrowingStatus.BORROWED || borrowing.borrowingStatus == BorrowingStatus.OVERDUE)
            MemberBorrowingTab.RETURNED -> borrowing.borrowingStatus == BorrowingStatus.RETURNED
            MemberBorrowingTab.REJECTED -> borrowing.requestStatus == BorrowRequestStatus.REJECTED
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeader(
                title = "Peminjaman Saya",
                subtitle = "Pantau status pengajuan, pinjaman berjalan, dan pengembalian aset.",
            )
        }
        item {
            FilterGroup(title = "Status") {
                MemberBorrowingTab.entries.forEach { tab ->
                    ChoiceChip(
                        text = tab.label,
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                    )
                }
            }
        }
        item {
            errorMessage?.let {
                WorkflowStateCard("Pengembalian belum berhasil", it, danger = true)
            }
        }
        if (filteredBorrowings.isEmpty()) {
            item {
                WorkflowStateCard(
                    title = "Belum ada data",
                    message = "Peminjaman dengan status ${selectedTab.label.lowercase()} belum tersedia.",
                )
            }
        } else {
            items(filteredBorrowings, key = { it.id }) { borrowing ->
                BorrowingCard(
                    borrowing = borrowing,
                    onDetail = { detailBorrowing = borrowing },
                    primaryAction = borrowing.memberActionLabel(),
                    onPrimaryAction = {
                        if (borrowing.canRequestReturn()) {
                            returnBorrowing = borrowing
                        } else {
                            detailBorrowing = borrowing
                        }
                    },
                )
            }
        }
    }

    detailBorrowing?.let { borrowing ->
        BorrowingDetailDialog(
            borrowing = borrowing,
            onDismiss = { detailBorrowing = null },
            onReturn = if (borrowing.canRequestReturn()) {
                {
                    detailBorrowing = null
                    returnBorrowing = borrowing
                }
            } else {
                null
            },
        )
    }

    returnBorrowing?.let { borrowing ->
        ReturnRequestDialog(
            borrowing = borrowing,
            onDismiss = { returnBorrowing = null },
            onValidationError = { errors ->
                showReturnValidationDialog(errors)
            },
            onSubmit = { form ->
                when (val result = repository.requestReturn(borrowing.id, form)) {
                    is RepositoryResult.Success -> {
                        errorMessage = null
                        returnBorrowing = null
                        onDataChanged()
                        feedbackDialog = WorkflowDialogState(
                            title = "Pengembalian Diajukan",
                            message = "Pengajuan pengembalian berhasil dikirim. Admin akan memverifikasi kondisi dan jumlah aset.",
                            type = KelotraDialogType.SUCCESS,
                            primaryButtonText = "Lihat Peminjaman Saya",
                            onPrimaryClick = { feedbackDialog = null },
                        )
                    }
                    is RepositoryResult.Error -> {
                        errorMessage = null
                        returnBorrowing = null
                        feedbackDialog = if (result.message.contains("menunggu verifikasi", ignoreCase = true)) {
                            WorkflowDialogState(
                                title = "Pengembalian Sudah Diajukan",
                                message = "Kamu sudah mengajukan pengembalian untuk peminjaman ini. Tunggu admin memverifikasi pengembalian tersebut.",
                                type = KelotraDialogType.WARNING,
                                primaryButtonText = "Mengerti",
                                onPrimaryClick = { feedbackDialog = null },
                            )
                        } else {
                            WorkflowDialogState(
                                title = "Pengembalian Gagal",
                                message = "Terjadi kesalahan saat mengirim pengembalian. Silakan coba lagi.",
                                type = KelotraDialogType.ERROR,
                                primaryButtonText = "Mengerti",
                                onPrimaryClick = { feedbackDialog = null },
                            )
                        }
                    }
                }
            },
        )
    }

    FeedbackDialogHost(dialog = feedbackDialog)
}

@Composable
fun MemberNotificationCenterScreen(
    currentUser: CurrentUser,
    repository: InMemoryInventoryRepository,
    dataVersion: Int,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val notifications = remember(dataVersion) { repository.getNotificationsForUser(currentUser.id) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeader(
                title = "Notifikasi",
                subtitle = "Pembaruan pengajuan, peminjaman, batas kembali, dan verifikasi pengembalian.",
            )
        }
        if (notifications.isEmpty()) {
            item {
                WorkflowStateCard(
                    title = "Belum ada notifikasi",
                    message = "Notifikasi akan muncul ketika status peminjaman berubah.",
                )
            }
        } else {
            items(notifications, key = { it.id }) { notification ->
                SectionCard(
                    title = notification.title,
                    trailing = notification.timestamp,
                ) {
                    Text(
                        text = notification.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = KelotraMuted,
                    )
                }
            }
        }
    }
}

@Composable
fun AdminBorrowingsScreen(
    repository: InMemoryInventoryRepository,
    dataVersion: Int,
    onDataChanged: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val borrowings = remember(dataVersion) { repository.getBorrowings() }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(AdminBorrowingFilter.ALL) }
    var detailBorrowing by remember { mutableStateOf<Borrowing?>(null) }
    var approvalBorrowing by remember { mutableStateOf<Borrowing?>(null) }
    var rejectionBorrowing by remember { mutableStateOf<Borrowing?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var feedbackDialog by remember { mutableStateOf<WorkflowDialogState?>(null) }

    val filteredBorrowings = borrowings.filter { borrowing ->
        val query = searchQuery.trim()
        val matchesQuery = query.isBlank() ||
            borrowing.borrowerName.contains(query, ignoreCase = true) ||
            borrowing.assetName.contains(query, ignoreCase = true)
        val matchesStatus = when (selectedFilter) {
            AdminBorrowingFilter.ALL -> true
            AdminBorrowingFilter.PENDING -> borrowing.requestStatus == BorrowRequestStatus.PENDING
            AdminBorrowingFilter.APPROVED -> borrowing.requestStatus == BorrowRequestStatus.APPROVED
            AdminBorrowingFilter.REJECTED -> borrowing.requestStatus == BorrowRequestStatus.REJECTED
            AdminBorrowingFilter.RETURN_REQUESTED -> borrowing.borrowingStatus == BorrowingStatus.RETURN_REQUESTED
            AdminBorrowingFilter.RETURNED -> borrowing.borrowingStatus == BorrowingStatus.RETURNED
        }
        matchesQuery && matchesStatus
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeader(
                title = "Peminjaman",
                subtitle = "Tinjau seluruh pengajuan peminjaman aset dan proses persetujuan.",
            )
        }
        item {
            SectionCard(
                title = "Pencarian dan filter",
                trailing = "${filteredBorrowings.size} data",
            ) {
                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Cari nama peminjam atau aset") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                FilterGroup(title = "Status") {
                    AdminBorrowingFilter.entries.forEach { filter ->
                        ChoiceChip(
                            text = filter.label,
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                        )
                    }
                }
            }
        }
        item {
            errorMessage?.let {
                WorkflowStateCard("Pengajuan belum dapat diproses", it, danger = true)
            }
        }
        if (filteredBorrowings.isEmpty()) {
            item {
                WorkflowStateCard(
                    title = "Tidak ada pengajuan",
                    message = "Tidak ada data yang cocok dengan pencarian atau filter saat ini.",
                )
            }
        } else {
            items(filteredBorrowings, key = { it.id }) { borrowing ->
                BorrowingCard(
                    borrowing = borrowing,
                    onDetail = { detailBorrowing = borrowing },
                    primaryAction = if (borrowing.requestStatus == BorrowRequestStatus.PENDING) "Setujui" else null,
                    onPrimaryAction = { approvalBorrowing = borrowing },
                    secondaryAction = if (borrowing.requestStatus == BorrowRequestStatus.PENDING) "Tolak" else null,
                    onSecondaryAction = { rejectionBorrowing = borrowing },
                )
            }
        }
    }

    detailBorrowing?.let { borrowing ->
        BorrowingDetailDialog(
            borrowing = borrowing,
            onDismiss = { detailBorrowing = null },
            onReturn = null,
        )
    }

    approvalBorrowing?.let { borrowing ->
        KelotraDialog(
            title = "Setujui Peminjaman?",
            message = "Stok aset akan dikurangi sesuai jumlah peminjaman yang disetujui.",
            type = KelotraDialogType.CONFIRMATION,
            primaryButtonText = "Setujui",
            secondaryButtonText = "Batal",
            onPrimaryClick = {
                approvalBorrowing = null
                when (val result = repository.approveBorrowing(borrowing.id)) {
                    is RepositoryResult.Success -> {
                        errorMessage = null
                        onDataChanged()
                        feedbackDialog = WorkflowDialogState(
                            title = "Peminjaman Disetujui",
                            message = "Pengajuan berhasil disetujui dan stok aset telah diperbarui.",
                            type = KelotraDialogType.SUCCESS,
                            primaryButtonText = "Mengerti",
                            onPrimaryClick = { feedbackDialog = null },
                        )
                    }
                    is RepositoryResult.Error -> {
                        errorMessage = null
                        feedbackDialog = WorkflowDialogState(
                            title = "Pengajuan Gagal",
                            message = result.message,
                            type = KelotraDialogType.ERROR,
                            primaryButtonText = "Mengerti",
                            onPrimaryClick = { feedbackDialog = null },
                        )
                    }
                }
            },
            onSecondaryClick = { approvalBorrowing = null },
            onDismiss = { approvalBorrowing = null },
        )
    }

    rejectionBorrowing?.let { borrowing ->
        RejectionDialog(
            borrowing = borrowing,
            onDismiss = { rejectionBorrowing = null },
            onSubmit = { reason ->
                when (val result = repository.rejectBorrowing(borrowing.id, reason)) {
                    is RepositoryResult.Success -> {
                        errorMessage = null
                        rejectionBorrowing = null
                        onDataChanged()
                        feedbackDialog = WorkflowDialogState(
                            title = "Pengajuan Ditolak",
                            message = "Pengajuan peminjaman berhasil ditolak dan anggota akan menerima notifikasi.",
                            type = KelotraDialogType.SUCCESS,
                            primaryButtonText = "Mengerti",
                            onPrimaryClick = { feedbackDialog = null },
                        )
                    }
                    is RepositoryResult.Error -> {
                        errorMessage = null
                        feedbackDialog = WorkflowDialogState(
                            title = "Pengajuan Gagal",
                            message = result.message,
                            type = KelotraDialogType.ERROR,
                            primaryButtonText = "Mengerti",
                            onPrimaryClick = { feedbackDialog = null },
                        )
                    }
                }
            },
        )
    }

    FeedbackDialogHost(dialog = feedbackDialog)
}

@Composable
fun AdminReturnsScreen(
    repository: InMemoryInventoryRepository,
    dataVersion: Int,
    onDataChanged: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val returnRequests = remember(dataVersion) {
        repository.getBorrowings().filter { it.borrowingStatus == BorrowingStatus.RETURN_REQUESTED }
    }
    var verifyBorrowing by remember { mutableStateOf<Borrowing?>(null) }
    var pendingVerification by remember { mutableStateOf<PendingReturnVerification?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var feedbackDialog by remember { mutableStateOf<WorkflowDialogState?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeader(
                title = "Pengembalian",
                subtitle = "Verifikasi pengembalian aset, kondisi akhir, dan stok tersedia.",
            )
        }
        item {
            errorMessage?.let {
                WorkflowStateCard("Pengembalian belum dapat diverifikasi", it, danger = true)
            }
        }
        if (returnRequests.isEmpty()) {
            item {
                WorkflowStateCard(
                    title = "Belum ada pengembalian",
                    message = "Pengajuan pengembalian dari anggota akan tampil di sini.",
                )
            }
        } else {
            items(returnRequests, key = { it.id }) { borrowing ->
                BorrowingCard(
                    borrowing = borrowing,
                    onDetail = { verifyBorrowing = borrowing },
                    primaryAction = "Verifikasi",
                    onPrimaryAction = { verifyBorrowing = borrowing },
                )
            }
        }
    }

    verifyBorrowing?.let { borrowing ->
        ReturnVerificationDialog(
            borrowing = borrowing,
            onDismiss = { verifyBorrowing = null },
            onSubmit = { form ->
                verifyBorrowing = null
                pendingVerification = PendingReturnVerification(borrowing, form)
            },
        )
    }

    pendingVerification?.let { pending ->
        KelotraDialog(
            title = "Konfirmasi Pengembalian?",
            message = "Data stok dan kondisi aset akan diperbarui setelah pengembalian dikonfirmasi.",
            type = KelotraDialogType.CONFIRMATION,
            primaryButtonText = "Konfirmasi",
            secondaryButtonText = "Batal",
            onPrimaryClick = {
                pendingVerification = null
                when (val result = repository.verifyReturn(pending.borrowing.id, pending.form)) {
                    is RepositoryResult.Success -> {
                        errorMessage = null
                        onDataChanged()
                        feedbackDialog = WorkflowDialogState(
                            title = "Pengembalian Dikonfirmasi",
                            message = "Pengembalian berhasil diverifikasi dan stok aset telah diperbarui.",
                            type = KelotraDialogType.SUCCESS,
                            primaryButtonText = "Mengerti",
                            onPrimaryClick = { feedbackDialog = null },
                        )
                    }
                    is RepositoryResult.Error -> {
                        errorMessage = null
                        feedbackDialog = WorkflowDialogState(
                            title = "Pengembalian Gagal",
                            message = result.message,
                            type = KelotraDialogType.ERROR,
                            primaryButtonText = "Mengerti",
                            onPrimaryClick = { feedbackDialog = null },
                        )
                    }
                }
            },
            onSecondaryClick = { pendingVerification = null },
            onDismiss = { pendingVerification = null },
        )
    }

    FeedbackDialogHost(dialog = feedbackDialog)
}

@Composable
fun AdminActivityHistoryScreen(
    repository: InMemoryInventoryRepository,
    dataVersion: Int,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val activities = remember(dataVersion) { repository.getActivityHistory() }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeader(
                title = "Riwayat",
                subtitle = "Audit aktivitas aset, peminjaman, persetujuan, penolakan, dan pengembalian.",
            )
        }
        if (activities.isEmpty()) {
            item {
                WorkflowStateCard(
                    title = "Riwayat masih kosong",
                    message = "Aktivitas admin dan workflow peminjaman akan tercatat di sini.",
                )
            }
        } else {
            item {
                SectionCard(
                    title = "Timeline aktivitas",
                    trailing = "${activities.size} aktivitas",
                ) {
                    activities.forEachIndexed { index, activity ->
                        ActivityRow(activity = activity)
                        if (index != activities.lastIndex) {
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssetExplorerFilter(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    categories: List<Category>,
    selectedCategoryId: String?,
    onCategorySelected: (String?) -> Unit,
    onlyAvailable: Boolean,
    onOnlyAvailableChange: (Boolean) -> Unit,
) {
    SectionCard(title = "Pencarian dan filter") {
        TextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            label = { Text("Cari aset atau kode") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        FilterGroup(title = "Kategori") {
            ChoiceChip(
                text = "Semua",
                selected = selectedCategoryId == null,
                onClick = { onCategorySelected(null) },
            )
            categories.forEach { category ->
                ChoiceChip(
                    text = category.name,
                    selected = selectedCategoryId == category.id,
                    onClick = { onCategorySelected(category.id) },
                )
            }
        }
        FilterGroup(title = "Ketersediaan") {
            ChoiceChip(
                text = "Tersedia",
                selected = onlyAvailable,
                onClick = { onOnlyAvailableChange(true) },
            )
            ChoiceChip(
                text = "Semua aset",
                selected = !onlyAvailable,
                onClick = { onOnlyAvailableChange(false) },
            )
        }
    }
}

@Composable
private fun MemberAssetCard(
    asset: Asset,
    onDetail: () -> Unit,
    onBorrow: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = KelotraCard),
        border = BorderStroke(1.dp, KelotraBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = asset.assetCode,
                        style = MaterialTheme.typography.labelMedium,
                        color = KelotraGreen,
                    )
                    Text(
                        text = asset.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = KelotraText,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                AssetConditionChip(condition = asset.condition)
            }
            InfoGrid(
                items = listOf(
                    "Kategori" to asset.categoryName,
                    "Tersedia" to "${asset.availableQuantity} dari ${asset.quantity}",
                    "Lokasi" to asset.location,
                    "Deskripsi" to asset.description,
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDetail, shape = RoundedCornerShape(8.dp)) {
                    Text("Detail")
                }
                Button(
                    onClick = onBorrow,
                    enabled = asset.availableQuantity > 0,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text("Ajukan Peminjaman")
                }
            }
        }
    }
}

@Composable
private fun BorrowingCard(
    borrowing: Borrowing,
    onDetail: () -> Unit,
    primaryAction: String? = null,
    onPrimaryAction: () -> Unit = {},
    secondaryAction: String? = null,
    onSecondaryAction: () -> Unit = {},
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = KelotraCard),
        border = BorderStroke(1.dp, KelotraBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = borrowing.assetName,
                        style = MaterialTheme.typography.titleMedium,
                        color = KelotraText,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${borrowing.borrowerName} - ${borrowing.eventName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = KelotraMuted,
                    )
                }
                BorrowingStatusChip(borrowing)
            }
            InfoGrid(
                items = listOf(
                    "Jumlah" to borrowing.quantity.toString(),
                    "Pinjam" to formatIsoDateToDisplay(borrowing.borrowDate),
                    "Batas kembali" to formatIsoDateToDisplay(borrowing.dueDate),
                    "Kontak" to borrowing.borrowerContact,
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDetail, shape = RoundedCornerShape(8.dp)) {
                    Text("Detail")
                }
                if (primaryAction != null) {
                    Button(onClick = onPrimaryAction, shape = RoundedCornerShape(8.dp)) {
                        Text(primaryAction)
                    }
                }
                if (secondaryAction != null) {
                    TextButton(onClick = onSecondaryAction) {
                        Text(secondaryAction, color = KelotraDanger)
                    }
                }
            }
        }
    }
}

@Composable
private fun BorrowingRequestDialog(
    currentUser: CurrentUser,
    asset: Asset,
    onDismiss: () -> Unit,
    onValidationError: (Map<String, String>) -> Unit,
    onSubmit: (BorrowingRequestFormData) -> Unit,
) {
    var borrowerName by remember(asset) { mutableStateOf(currentUser.name) }
    var contact by remember(asset) { mutableStateOf("") }
    var eventName by remember(asset) { mutableStateOf("") }
    var quantity by remember(asset) { mutableStateOf("1") }
    var borrowDate by remember(asset) { mutableStateOf(currentKelotraDate().toDisplayString()) }
    var dueDate by remember(asset) { mutableStateOf(currentKelotraDate().toDisplayString()) }
    var notes by remember(asset) { mutableStateOf("") }
    var errors by remember(asset) { mutableStateOf(emptyMap<String, String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajukan Peminjaman") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                InfoGrid(
                    items = listOf(
                        "Aset" to asset.name,
                        "Stok tersedia" to asset.availableQuantity.toString(),
                    ),
                )
                TextField(
                    value = borrowerName,
                    onValueChange = { borrowerName = it },
                    label = { Text("Nama peminjam") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                FieldError(errors[BorrowingFormValidator.FIELD_BORROWER_NAME])
                TextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text("Nomor WhatsApp") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                FieldError(errors[BorrowingFormValidator.FIELD_BORROWER_CONTACT])
                TextField(
                    value = eventName,
                    onValueChange = { eventName = it },
                    label = { Text("Nama kegiatan") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                FieldError(errors[BorrowingFormValidator.FIELD_EVENT_NAME])
                TextField(
                    value = quantity,
                    onValueChange = { quantity = it.onlyDigits() },
                    label = { Text("Jumlah") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                FieldError(errors[BorrowingFormValidator.FIELD_QUANTITY])
                KelotraDateField(
                    label = "Tanggal pinjam",
                    displayValue = borrowDate,
                    onDisplayValueChange = {
                        borrowDate = it
                        errors = errors - BorrowingFormValidator.FIELD_BORROW_DATE
                    },
                    modifier = Modifier.fillMaxWidth(),
                    requiredMessage = "Tanggal pinjam wajib diisi.",
                    externalError = errors[BorrowingFormValidator.FIELD_BORROW_DATE],
                )
                KelotraDateField(
                    label = "Batas pengembalian",
                    displayValue = dueDate,
                    onDisplayValueChange = {
                        dueDate = it
                        errors = errors - BorrowingFormValidator.FIELD_DUE_DATE
                    },
                    modifier = Modifier.fillMaxWidth(),
                    requiredMessage = "Batas pengembalian wajib diisi.",
                    externalError = errors[BorrowingFormValidator.FIELD_DUE_DATE],
                )
                TextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan tambahan") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val dateErrors = mutableMapOf<String, String>()
                    displayDateValidationError(
                        display = borrowDate,
                        requiredMessage = "Tanggal pinjam wajib diisi.",
                    )?.let { dateErrors[BorrowingFormValidator.FIELD_BORROW_DATE] = it }
                    displayDateValidationError(
                        display = dueDate,
                        requiredMessage = "Batas pengembalian wajib diisi.",
                    )?.let { dateErrors[BorrowingFormValidator.FIELD_DUE_DATE] = it }
                    val borrowDateIso = parseDisplayDateToIso(borrowDate)
                    val dueDateIso = parseDisplayDateToIso(dueDate)
                    if (borrowDateIso != null && dueDateIso != null && dueDateIso < borrowDateIso) {
                        dateErrors[BorrowingFormValidator.FIELD_DUE_DATE] =
                            "Batas pengembalian tidak boleh sebelum tanggal pinjam."
                    }
                    val form = BorrowingRequestFormData(
                        borrowerId = currentUser.id,
                        borrowerName = borrowerName,
                        borrowerContact = contact,
                        eventName = eventName,
                        assetId = asset.id,
                        quantity = quantity.toIntOrNull(),
                        borrowDate = borrowDateIso.orEmpty(),
                        dueDate = dueDateIso.orEmpty(),
                        notes = notes,
                    )
                    val validation = BorrowingFormValidator.validate(form, asset.availableQuantity)
                    val combinedErrors = validation.errors + dateErrors
                    if (combinedErrors.isEmpty()) {
                        onSubmit(form)
                    } else {
                        errors = combinedErrors
                        onValidationError(combinedErrors)
                    }
                },
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("Kirim Pengajuan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}

@Composable
private fun ReturnRequestDialog(
    borrowing: Borrowing,
    onDismiss: () -> Unit,
    onValidationError: (Map<String, String>) -> Unit,
    onSubmit: (ReturnRequestFormData) -> Unit,
) {
    var returnDate by remember(borrowing) { mutableStateOf(currentKelotraDate().toDisplayString()) }
    var returnedQuantity by remember(borrowing) { mutableStateOf(borrowing.quantity.toString()) }
    var condition by remember(borrowing) { mutableStateOf(AssetCondition.GOOD) }
    var notes by remember(borrowing) { mutableStateOf("") }
    var errors by remember(borrowing) { mutableStateOf(emptyMap<String, String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajukan Pengembalian") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                InfoGrid(
                    items = listOf(
                        "Aset" to borrowing.assetName,
                        "Jumlah pinjam" to borrowing.quantity.toString(),
                    ),
                )
                KelotraDateField(
                    label = "Tanggal pengembalian",
                    displayValue = returnDate,
                    onDisplayValueChange = {
                        returnDate = it
                        errors = errors - ReturnFormValidator.FIELD_RETURN_DATE
                    },
                    modifier = Modifier.fillMaxWidth(),
                    requiredMessage = "Tanggal pengembalian wajib diisi.",
                    externalError = errors[ReturnFormValidator.FIELD_RETURN_DATE],
                )
                TextField(
                    value = returnedQuantity,
                    onValueChange = { returnedQuantity = it.onlyDigits() },
                    label = { Text("Jumlah barang dikembalikan") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                FieldError(errors[ReturnFormValidator.FIELD_QUANTITY])
                FilterGroup(title = "Kondisi barang") {
                    AssetCondition.entries.forEach { item ->
                        ChoiceChip(
                            text = item.label,
                            selected = condition == item,
                            onClick = { condition = item },
                        )
                    }
                }
                TextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan pengembalian") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val dateErrors = mutableMapOf<String, String>()
                    displayDateValidationError(
                        display = returnDate,
                        requiredMessage = "Tanggal pengembalian wajib diisi.",
                    )?.let { dateErrors[ReturnFormValidator.FIELD_RETURN_DATE] = it }
                    val returnDateIso = parseDisplayDateToIso(returnDate)
                    if (returnDateIso != null && returnDateIso < borrowing.borrowDate) {
                        dateErrors[ReturnFormValidator.FIELD_RETURN_DATE] =
                            "Tanggal pengembalian tidak boleh sebelum tanggal pinjam."
                    }
                    val form = ReturnRequestFormData(
                        returnDate = returnDateIso.orEmpty(),
                        returnedQuantity = returnedQuantity.toIntOrNull(),
                        returnCondition = condition,
                        notes = notes,
                    )
                    val validation = ReturnFormValidator.validateRequest(form, borrowing.quantity)
                    val combinedErrors = validation.errors + dateErrors
                    if (combinedErrors.isEmpty()) {
                        onSubmit(form)
                    } else {
                        errors = combinedErrors
                        onValidationError(combinedErrors)
                    }
                },
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("Ajukan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}

@Composable
private fun ReturnVerificationDialog(
    borrowing: Borrowing,
    onDismiss: () -> Unit,
    onSubmit: (ReturnVerificationFormData) -> Unit,
) {
    var acceptedQuantity by remember(borrowing) { mutableStateOf(borrowing.quantity.toString()) }
    var condition by remember(borrowing) { mutableStateOf(borrowing.returnCondition ?: AssetCondition.GOOD) }
    var notes by remember(borrowing) { mutableStateOf("") }
    var errors by remember(borrowing) { mutableStateOf(emptyMap<String, String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Verifikasi Pengembalian") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                InfoGrid(
                    items = listOf(
                        "Aset" to borrowing.assetName,
                        "Peminjam" to borrowing.borrowerName,
                        "Jumlah pinjam" to borrowing.quantity.toString(),
                        "Tanggal kembali" to borrowing.returnDate?.let(::formatIsoDateToDisplay).orEmpty().ifBlank { "-" },
                    ),
                )
                TextField(
                    value = acceptedQuantity,
                    onValueChange = { acceptedQuantity = it.onlyDigits() },
                    label = { Text("Jumlah aset diterima") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                FieldError(errors[ReturnFormValidator.FIELD_ACCEPTED_QUANTITY])
                FilterGroup(title = "Kondisi akhir") {
                    AssetCondition.entries.forEach { item ->
                        ChoiceChip(
                            text = item.label,
                            selected = condition == item,
                            onClick = { condition = item },
                        )
                    }
                }
                TextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan verifikasi") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val form = ReturnVerificationFormData(
                        acceptedQuantity = acceptedQuantity.toIntOrNull(),
                        returnCondition = condition,
                        notes = notes,
                    )
                    val validation = ReturnFormValidator.validateVerification(form, borrowing.quantity)
                    if (validation.isValid) {
                        onSubmit(form)
                    } else {
                        errors = validation.errors
                    }
                },
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("Konfirmasi Pengembalian")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}

@Composable
private fun BorrowingDetailDialog(
    borrowing: Borrowing,
    onDismiss: () -> Unit,
    onReturn: (() -> Unit)?,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Detail Peminjaman") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BorrowingStatusChip(borrowing)
                InfoGrid(
                    items = listOf(
                        "Aset" to borrowing.assetName,
                        "Peminjam" to borrowing.borrowerName,
                        "Kontak" to borrowing.borrowerContact,
                        "Kegiatan" to borrowing.eventName,
                        "Jumlah" to borrowing.quantity.toString(),
                        "Tanggal pinjam" to formatIsoDateToDisplay(borrowing.borrowDate),
                        "Batas kembali" to formatIsoDateToDisplay(borrowing.dueDate),
                        "Tanggal kembali" to borrowing.returnDate?.let(::formatIsoDateToDisplay).orEmpty().ifBlank { "-" },
                    ),
                )
                SectionCard(title = "Status timeline") {
                    Text(
                        text = borrowing.timelineText(),
                        style = MaterialTheme.typography.bodySmall,
                        color = KelotraMuted,
                    )
                    if (borrowing.requestStatus == BorrowRequestStatus.REJECTED) {
                        Text(
                            text = "Alasan penolakan: ${borrowing.rejectionReason ?: "-"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = KelotraDanger,
                        )
                    }
                    if (borrowing.notes.isNotBlank()) {
                        Text(
                            text = "Catatan: ${borrowing.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = KelotraMuted,
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (onReturn != null) {
                Button(onClick = onReturn, shape = RoundedCornerShape(8.dp)) {
                    Text("Ajukan Pengembalian")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        },
    )
}

@Composable
private fun MemberAssetDetailDialog(
    asset: Asset,
    onDismiss: () -> Unit,
    onBorrow: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Detail Aset") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AssetConditionChip(condition = asset.condition)
                InfoGrid(
                    items = listOf(
                        "Nama" to asset.name,
                        "Kode" to asset.assetCode,
                        "Kategori" to asset.categoryName,
                        "Tersedia" to "${asset.availableQuantity} dari ${asset.quantity}",
                        "Lokasi" to asset.location,
                        "Deskripsi" to asset.description,
                    ),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onBorrow,
                enabled = asset.availableQuantity > 0,
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("Ajukan Peminjaman")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        },
    )
}

@Composable
private fun RejectionDialog(
    borrowing: Borrowing,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var reason by remember(borrowing) { mutableStateOf("") }
    var errorMessage by remember(borrowing) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tolak Pengajuan?") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "${borrowing.borrowerName} mengajukan ${borrowing.assetName}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KelotraMuted,
                )
                TextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Alasan penolakan") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
                FieldError(errorMessage)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (reason.isBlank()) {
                        errorMessage = "Alasan penolakan wajib diisi."
                    } else {
                        onSubmit(reason)
                    }
                },
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("Tolak Pengajuan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}

@Composable
private fun BorrowingStatusChip(borrowing: Borrowing) {
    val label = when {
        borrowing.requestStatus == BorrowRequestStatus.PENDING -> borrowing.requestStatus.label
        borrowing.requestStatus == BorrowRequestStatus.REJECTED -> borrowing.requestStatus.label
        else -> borrowing.borrowingStatus.label
    }
    val container = when {
        borrowing.requestStatus == BorrowRequestStatus.PENDING -> KelotraMint
        borrowing.requestStatus == BorrowRequestStatus.REJECTED -> conditionContainerColor(AssetCondition.DAMAGED)
        borrowing.borrowingStatus == BorrowingStatus.RETURNED -> conditionContainerColor(AssetCondition.GOOD)
        borrowing.borrowingStatus == BorrowingStatus.RETURN_REQUESTED -> KelotraMint
        borrowing.borrowingStatus == BorrowingStatus.OVERDUE -> conditionContainerColor(AssetCondition.LOST)
        else -> KelotraMint
    }
    val content = when {
        borrowing.requestStatus == BorrowRequestStatus.PENDING -> KelotraInfo
        borrowing.requestStatus == BorrowRequestStatus.REJECTED -> KelotraDanger
        borrowing.borrowingStatus == BorrowingStatus.RETURNED -> KelotraSuccess
        borrowing.borrowingStatus == BorrowingStatus.RETURN_REQUESTED -> KelotraWarning
        borrowing.borrowingStatus == BorrowingStatus.OVERDUE -> KelotraDanger
        else -> KelotraGreen
    }

    LabelChip(
        text = label,
        containerColor = container,
        contentColor = content,
    )
}

@Composable
private fun FilterGroup(
    title: String,
    content: @Composable RowScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = KelotraMuted,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
private fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) KelotraGreen else KelotraCard,
        contentColor = if (selected) KelotraCard else KelotraText,
        border = BorderStroke(1.dp, if (selected) KelotraGreen else KelotraBorder),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WorkflowStateCard(
    title: String,
    message: String,
    danger: Boolean = false,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (danger) conditionContainerColor(AssetCondition.DAMAGED) else KelotraCard,
        ),
        border = BorderStroke(1.dp, if (danger) KelotraDanger else KelotraBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (danger) KelotraDanger else KelotraText,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (danger) KelotraDanger else KelotraMuted,
            )
        }
    }
}

@Composable
private fun FieldError(message: String?) {
    if (message != null) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = KelotraDanger,
        )
    }
}

@Composable
private fun FeedbackDialogHost(dialog: WorkflowDialogState?) {
    dialog?.let { state ->
        KelotraDialog(
            title = state.title,
            message = state.message,
            type = state.type,
            primaryButtonText = state.primaryButtonText,
            secondaryButtonText = state.secondaryButtonText,
            onPrimaryClick = state.onPrimaryClick,
            onSecondaryClick = state.onSecondaryClick,
            onDismiss = state.onDismissClick,
        )
    }
}

private data class WorkflowDialogState(
    val title: String,
    val message: String,
    val type: KelotraDialogType,
    val primaryButtonText: String,
    val secondaryButtonText: String? = null,
    val onPrimaryClick: () -> Unit,
    val onSecondaryClick: (() -> Unit)? = null,
    val onDismissClick: () -> Unit = onPrimaryClick,
)

private data class PendingReturnVerification(
    val borrowing: Borrowing,
    val form: ReturnVerificationFormData,
)

private fun Borrowing.canRequestReturn(): Boolean =
    requestStatus == BorrowRequestStatus.APPROVED &&
        (borrowingStatus == BorrowingStatus.BORROWED || borrowingStatus == BorrowingStatus.OVERDUE)

private fun Borrowing.memberActionLabel(): String? =
    if (canRequestReturn()) "Ajukan Pengembalian" else null

private fun Borrowing.timelineText(): String =
    when {
        requestStatus == BorrowRequestStatus.PENDING -> "1. Pengajuan dibuat\n2. Menunggu persetujuan admin"
        requestStatus == BorrowRequestStatus.REJECTED -> "1. Pengajuan dibuat\n2. Pengajuan ditolak admin"
        borrowingStatus == BorrowingStatus.RETURN_REQUESTED -> "1. Pengajuan disetujui\n2. Aset dipinjam\n3. Pengembalian menunggu verifikasi admin"
        borrowingStatus == BorrowingStatus.RETURNED -> "1. Pengajuan disetujui\n2. Aset dipinjam\n3. Pengembalian diverifikasi\n4. Selesai"
        borrowingStatus == BorrowingStatus.OVERDUE -> "1. Pengajuan disetujui\n2. Aset dipinjam\n3. Batas pengembalian terlewati"
        else -> "1. Pengajuan disetujui\n2. Aset sedang dipinjam"
    }

private enum class MemberBorrowingTab(val label: String) {
    ALL("Semua"),
    PENDING("Menunggu"),
    BORROWED("Dipinjam"),
    RETURNED("Dikembalikan"),
    REJECTED("Ditolak"),
}

private enum class AdminBorrowingFilter(val label: String) {
    ALL("Semua"),
    PENDING("Menunggu"),
    APPROVED("Disetujui"),
    REJECTED("Ditolak"),
    RETURN_REQUESTED("Menunggu Pengembalian"),
    RETURNED("Dikembalikan"),
}

private fun String.onlyDigits(): String =
    filter { it.isDigit() }

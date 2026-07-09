package com.kelotra.app.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kelotra.app.core.date.displayDateValidationError
import com.kelotra.app.core.date.formatIsoDateToDisplay
import com.kelotra.app.core.date.parseDisplayDateToIso
import com.kelotra.app.data.remote.dto.BorrowingResponseDto
import com.kelotra.app.data.remote.dto.PagedResponseDto
import com.kelotra.app.data.remote.network.ApiError
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.repository.ApiAssetRepository
import com.kelotra.app.data.remote.repository.ApiBorrowingRepository
import com.kelotra.app.data.remote.repository.ApiCategoryRepository
import com.kelotra.app.data.remote.repository.ApiNotificationRepository
import com.kelotra.app.data.remote.repository.ApiReportsRepository
import com.kelotra.app.data.remote.repository.RemoteCategorySummary
import com.kelotra.app.domain.model.Asset
import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.BorrowingRequestFormData
import com.kelotra.app.domain.model.Category
import com.kelotra.app.domain.model.CurrentUser
import com.kelotra.app.domain.model.MemberNotification
import com.kelotra.app.domain.model.ReturnRequestFormData
import com.kelotra.app.domain.model.ReturnVerificationFormData
import com.kelotra.app.domain.validation.AssetFormData
import com.kelotra.app.domain.validation.AssetFormValidator
import com.kelotra.app.domain.validation.BorrowingFormValidator
import com.kelotra.app.domain.validation.CategoryFormData
import com.kelotra.app.domain.validation.CategoryFormValidator
import com.kelotra.app.domain.validation.ReturnFormValidator
import com.kelotra.app.domain.validation.ValidationResult
import com.kelotra.app.presentation.component.AssetConditionChip
import com.kelotra.app.presentation.component.InfoGrid
import com.kelotra.app.presentation.component.KelotraDialog
import com.kelotra.app.presentation.component.KelotraDialogType
import com.kelotra.app.presentation.component.KelotraDateField
import com.kelotra.app.presentation.component.LabelChip
import com.kelotra.app.presentation.component.PageHeader
import com.kelotra.app.presentation.component.SectionCard
import com.kelotra.app.presentation.remote.RemoteMutationValidator
import com.kelotra.app.presentation.remote.RemoteReadState
import com.kelotra.app.presentation.remote.toRemoteUserMessage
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
import kotlinx.coroutines.launch

@Composable
fun RemoteAdminCategoryMutationScreen(
    categoryRepository: ApiCategoryRepository,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    var formMode by remember { mutableStateOf<RemoteCategoryFormMode?>(null) }
    var deleteTarget by remember { mutableStateOf<RemoteCategorySummary?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val (state, refresh) = rememberRemoteMutableState(
        loader = { categoryRepository.getCategorySummaries() },
        isEmpty = { false },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )

    RemoteMutationScaffold(
        title = "Kategori",
        subtitle = "Kelola kategori aset langsung ke Server API.",
        state = state,
        onRetry = refresh,
        modifier = modifier,
        contentPadding = contentPadding,
    ) { categories ->
        item {
            Button(onClick = { formMode = RemoteCategoryFormMode.Create }) {
                Text("Tambah Kategori")
            }
        }
        if (categories.isEmpty()) {
            item {
                RemoteEmptyMutationCard("Belum ada kategori. Tambahkan kategori pertama untuk mulai mengelola aset.")
            }
        }
        categories.forEach { summary ->
            item {
                RemoteCategoryActionCard(
                    summary = summary,
                    onEdit = { formMode = RemoteCategoryFormMode.Edit(summary) },
                    onDelete = { deleteTarget = summary },
                )
            }
        }
    }

    formMode?.let { mode ->
        RemoteCategoryFormDialog(
            mode = mode,
            onDismiss = { formMode = null },
            onSubmit = { form, setSubmitting ->
                setSubmitting(true)
                scope.launch {
                    val result = when (mode) {
                        RemoteCategoryFormMode.Create -> categoryRepository.createCategory(form)
                        is RemoteCategoryFormMode.Edit -> categoryRepository.updateCategory(mode.summary.category.id, form)
                    }
                    setSubmitting(false)
                    handleMutationResult(
                        result = result,
                        onRemoteError = onRemoteError,
                        onSessionExpired = onSessionExpired,
                        onSuccess = {
                            formMode = null
                            successMessage = "Kategori berhasil disimpan."
                            refresh()
                        },
                    )
                }
            },
        )
    }

    deleteTarget?.let { summary ->
        RemoteConfirmDialog(
            title = "Hapus Kategori?",
            message = "Kategori ${summary.category.name} akan dihapus dari Server API.",
            confirmText = "Hapus",
            onDismiss = { deleteTarget = null },
            onConfirm = { setSubmitting ->
                setSubmitting(true)
                scope.launch {
                    val result = categoryRepository.deleteCategory(summary.category.id)
                    setSubmitting(false)
                    handleMutationResult(
                        result = result,
                        onRemoteError = onRemoteError,
                        onSessionExpired = onSessionExpired,
                        onSuccess = {
                            deleteTarget = null
                            successMessage = "Kategori berhasil dihapus."
                            refresh()
                        },
                    )
                }
            },
        )
    }

    SuccessDialogHost(message = successMessage, onDismiss = { successMessage = null })
}

@Composable
fun RemoteAdminAssetMutationScreen(
    assetRepository: ApiAssetRepository,
    categoryRepository: ApiCategoryRepository,
    reportsRepository: ApiReportsRepository,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    var formMode by remember { mutableStateOf<RemoteAssetFormMode?>(null) }
    var deleteTarget by remember { mutableStateOf<Asset?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val (state, refresh) = rememberRemoteMutableState(
        loader = {
            when (val assets = assetRepository.getAssets()) {
                is ApiResult.Failure -> assets
                is ApiResult.Success -> when (val categories = categoryRepository.getCategories()) {
                    is ApiResult.Failure -> categories
                    is ApiResult.Success -> ApiResult.Success(RemoteAssetScreenData(assets.data, categories.data))
                }
            }
        },
        isEmpty = { false },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )

    RemoteMutationScaffold(
        title = "Data Aset",
        subtitle = "Tambah, ubah, dan hapus aset pada backend Kelotra.",
        state = state,
        onRetry = refresh,
        modifier = modifier,
        contentPadding = contentPadding,
    ) { data ->
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Cari nama atau kode") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { formMode = RemoteAssetFormMode.Create },
                    enabled = data.categories.isNotEmpty(),
                ) {
                    Text("Tambah")
                }
            }
        }
        val filtered = data.assets.filter { asset ->
            val normalized = query.trim().lowercase()
            normalized.isBlank() ||
                asset.name.lowercase().contains(normalized) ||
                asset.assetCode.lowercase().contains(normalized)
        }
        if (filtered.isEmpty()) {
            item { RemoteEmptyMutationCard("Tidak ada aset yang cocok.") }
        } else {
            filtered.forEach { asset ->
                item {
                    RemoteAssetActionCard(
                        asset = asset,
                        onEdit = { formMode = RemoteAssetFormMode.Edit(asset) },
                        onDelete = { deleteTarget = asset },
                    )
                }
            }
        }
    }

    formMode?.let { mode ->
        val categories = (state as? RemoteReadState.Content)?.data?.categories.orEmpty()
        RemoteAssetFormDialog(
            mode = mode,
            categories = categories,
            onDismiss = { formMode = null },
            onSubmit = { form, setSubmitting ->
                setSubmitting(true)
                scope.launch {
                    val result = when (mode) {
                        RemoteAssetFormMode.Create -> assetRepository.createAsset(form)
                        is RemoteAssetFormMode.Edit -> assetRepository.updateAsset(mode.target.id, form)
                    }
                    setSubmitting(false)
                    handleMutationResult(
                        result = result,
                        onRemoteError = onRemoteError,
                        onSessionExpired = onSessionExpired,
                        onSuccess = {
                            formMode = null
                            successMessage = "Aset berhasil disimpan."
                            refresh()
                            scope.launch { reportsRepository.getDashboardReport() }
                        },
                    )
                }
            },
        )
    }

    deleteTarget?.let { asset ->
        RemoteConfirmDialog(
            title = "Hapus Aset?",
            message = "${asset.name} akan dihapus dari Server API.",
            confirmText = "Hapus",
            onDismiss = { deleteTarget = null },
            onConfirm = { setSubmitting ->
                setSubmitting(true)
                scope.launch {
                    val result = assetRepository.deleteAsset(asset.id)
                    setSubmitting(false)
                    handleMutationResult(
                        result = result,
                        onRemoteError = onRemoteError,
                        onSessionExpired = onSessionExpired,
                        onSuccess = {
                            deleteTarget = null
                            successMessage = "Aset berhasil dihapus."
                            refresh()
                        },
                    )
                }
            },
        )
    }

    SuccessDialogHost(message = successMessage, onDismiss = { successMessage = null })
}

@Composable
fun RemoteMemberAssetMutationScreen(
    currentUser: CurrentUser,
    assetRepository: ApiAssetRepository,
    categoryRepository: ApiCategoryRepository,
    borrowingRepository: ApiBorrowingRepository,
    notificationRepository: ApiNotificationRepository,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    var selectedAsset by remember { mutableStateOf<Asset?>(null) }
    var query by remember { mutableStateOf("") }
    var onlyAvailable by remember { mutableStateOf(true) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val (state, refresh) = rememberRemoteMutableState(
        loader = {
            when (val assets = assetRepository.getAssets()) {
                is ApiResult.Failure -> assets
                is ApiResult.Success -> when (val categories = categoryRepository.getCategories()) {
                    is ApiResult.Failure -> categories
                    is ApiResult.Success -> ApiResult.Success(RemoteAssetScreenData(assets.data, categories.data))
                }
            }
        },
        isEmpty = { it.assets.isEmpty() },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )

    RemoteMutationScaffold(
        title = "Jelajahi Aset",
        subtitle = "Ajukan peminjaman aset dari Server API.",
        state = state,
        onRetry = refresh,
        modifier = modifier,
        contentPadding = contentPadding,
    ) { data ->
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Cari aset") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(onClick = { onlyAvailable = !onlyAvailable }) {
                    Text(if (onlyAvailable) "Tersedia" else "Semua")
                }
            }
        }
        val filtered = data.assets.filter { asset ->
            val normalized = query.trim().lowercase()
            val matchesQuery = normalized.isBlank() ||
                asset.name.lowercase().contains(normalized) ||
                asset.assetCode.lowercase().contains(normalized)
            val matchesAvailability = !onlyAvailable || asset.availableQuantity > 0
            matchesQuery && matchesAvailability
        }
        if (filtered.isEmpty()) {
            item { RemoteEmptyMutationCard("Tidak ada aset yang sesuai filter.") }
        } else {
            filtered.forEach { asset ->
                item {
                    RemoteMemberAssetActionCard(
                        asset = asset,
                        onBorrow = { selectedAsset = asset },
                    )
                }
            }
        }
    }

    selectedAsset?.let { asset ->
        RemoteBorrowingRequestDialog(
            asset = asset,
            currentUser = currentUser,
            onDismiss = { selectedAsset = null },
            onSubmit = { form, setSubmitting ->
                setSubmitting(true)
                scope.launch {
                    val result = borrowingRepository.createBorrowing(form)
                    setSubmitting(false)
                    handleMutationResult(
                        result = result,
                        onRemoteError = onRemoteError,
                        onSessionExpired = onSessionExpired,
                        onSuccess = {
                            selectedAsset = null
                            successMessage = "Pengajuan peminjaman berhasil dikirim."
                            refresh()
                            scope.launch { notificationRepository.getNotifications() }
                        },
                    )
                }
            },
        )
    }

    SuccessDialogHost(message = successMessage, onDismiss = { successMessage = null })
}

@Composable
fun RemoteAdminBorrowingMutationScreen(
    borrowingRepository: ApiBorrowingRepository,
    assetRepository: ApiAssetRepository,
    reportsRepository: ApiReportsRepository,
    notificationRepository: ApiNotificationRepository,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    var approvalTarget by remember { mutableStateOf<BorrowingResponseDto?>(null) }
    var rejectionTarget by remember { mutableStateOf<BorrowingResponseDto?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val (state, refresh) = rememberRemoteMutableState(
        loader = { borrowingRepository.getAdminBorrowings() },
        isEmpty = { it.items.isEmpty() },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )

    RemoteMutationScaffold(
        title = "Peminjaman",
        subtitle = "Setujui atau tolak pengajuan peminjaman dari Server API.",
        state = state,
        onRetry = refresh,
        modifier = modifier,
        contentPadding = contentPadding,
    ) { page ->
        page.items.forEach { borrowing ->
            item {
                RemoteBorrowingActionCard(
                    borrowing = borrowing,
                    primaryText = if (borrowing.canAdminApprove()) "Setujui" else null,
                    secondaryText = if (borrowing.canAdminApprove()) "Tolak" else null,
                    onPrimary = { approvalTarget = borrowing },
                    onSecondary = { rejectionTarget = borrowing },
                )
            }
        }
    }

    approvalTarget?.let { borrowing ->
        RemoteConfirmDialog(
            title = "Setujui Peminjaman?",
            message = "${borrowing.assetName} untuk ${borrowing.borrowerName} akan disetujui.",
            confirmText = "Setujui",
            onDismiss = { approvalTarget = null },
            onConfirm = { setSubmitting ->
                setSubmitting(true)
                scope.launch {
                    val result = borrowingRepository.approveBorrowing(borrowing.id)
                    setSubmitting(false)
                    handleMutationResult(
                        result = result,
                        onRemoteError = onRemoteError,
                        onSessionExpired = onSessionExpired,
                        onSuccess = {
                            approvalTarget = null
                            successMessage = "Peminjaman berhasil disetujui."
                            refresh()
                            scope.launch {
                                assetRepository.getAssets()
                                reportsRepository.getDashboardReport()
                                notificationRepository.getNotifications()
                            }
                        },
                    )
                }
            },
        )
    }

    rejectionTarget?.let { borrowing ->
        RemoteRejectDialog(
            borrowing = borrowing,
            onDismiss = { rejectionTarget = null },
            onSubmit = { reason, setSubmitting ->
                setSubmitting(true)
                scope.launch {
                    val result = borrowingRepository.rejectBorrowing(borrowing.id, reason)
                    setSubmitting(false)
                    handleMutationResult(
                        result = result,
                        onRemoteError = onRemoteError,
                        onSessionExpired = onSessionExpired,
                        onSuccess = {
                            rejectionTarget = null
                            successMessage = "Peminjaman berhasil ditolak."
                            refresh()
                            scope.launch {
                                reportsRepository.getDashboardReport()
                                notificationRepository.getNotifications()
                            }
                        },
                    )
                }
            },
        )
    }

    SuccessDialogHost(message = successMessage, onDismiss = { successMessage = null })
}

@Composable
fun RemoteAdminReturnMutationScreen(
    borrowingRepository: ApiBorrowingRepository,
    assetRepository: ApiAssetRepository,
    reportsRepository: ApiReportsRepository,
    notificationRepository: ApiNotificationRepository,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    var verifyTarget by remember { mutableStateOf<BorrowingResponseDto?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val (state, refresh) = rememberRemoteMutableState(
        loader = { borrowingRepository.getAdminBorrowings() },
        isEmpty = { page -> page.items.none { it.canAdminVerifyReturn() } },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )

    RemoteMutationScaffold(
        title = "Pengembalian",
        subtitle = "Verifikasi pengembalian aset dari Server API.",
        state = state,
        onRetry = refresh,
        modifier = modifier,
        contentPadding = contentPadding,
    ) { page ->
        page.items
            .filter { it.returnRequest != null }
            .forEach { borrowing ->
                item {
                    RemoteBorrowingActionCard(
                        borrowing = borrowing,
                        primaryText = if (borrowing.canAdminVerifyReturn()) "Verifikasi" else null,
                        secondaryText = null,
                        onPrimary = { verifyTarget = borrowing },
                        onSecondary = {},
                    )
                }
            }
    }

    verifyTarget?.let { borrowing ->
        RemoteVerifyReturnDialog(
            borrowing = borrowing,
            onDismiss = { verifyTarget = null },
            onSubmit = { form, setSubmitting ->
                setSubmitting(true)
                scope.launch {
                    val result = borrowingRepository.verifyReturn(borrowing.id, form)
                    setSubmitting(false)
                    handleMutationResult(
                        result = result,
                        onRemoteError = onRemoteError,
                        onSessionExpired = onSessionExpired,
                        onSuccess = {
                            verifyTarget = null
                            successMessage = "Pengembalian berhasil diverifikasi."
                            refresh()
                            scope.launch {
                                assetRepository.getAssets()
                                reportsRepository.getDashboardReport()
                                reportsRepository.getInventoryReport()
                                notificationRepository.getNotifications()
                            }
                        },
                    )
                }
            },
        )
    }

    SuccessDialogHost(message = successMessage, onDismiss = { successMessage = null })
}

@Composable
fun RemoteMemberBorrowingMutationScreen(
    borrowingRepository: ApiBorrowingRepository,
    notificationRepository: ApiNotificationRepository,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    var returnTarget by remember { mutableStateOf<BorrowingResponseDto?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val (state, refresh) = rememberRemoteMutableState(
        loader = { borrowingRepository.getMyBorrowings() },
        isEmpty = { it.items.isEmpty() },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )

    RemoteMutationScaffold(
        title = "Peminjaman Saya",
        subtitle = "Pantau status dan ajukan pengembalian melalui Server API.",
        state = state,
        onRetry = refresh,
        modifier = modifier,
        contentPadding = contentPadding,
    ) { page ->
        page.items.forEach { borrowing ->
            item {
                RemoteBorrowingActionCard(
                    borrowing = borrowing,
                    primaryText = if (borrowing.canMemberRequestReturn()) "Ajukan Pengembalian" else null,
                    secondaryText = null,
                    onPrimary = { returnTarget = borrowing },
                    onSecondary = {},
                )
            }
        }
    }

    returnTarget?.let { borrowing ->
        RemoteReturnRequestDialog(
            borrowing = borrowing,
            onDismiss = { returnTarget = null },
            onSubmit = { form, setSubmitting ->
                setSubmitting(true)
                scope.launch {
                    val result = borrowingRepository.createReturnRequest(borrowing.id, form)
                    setSubmitting(false)
                    handleMutationResult(
                        result = result,
                        onRemoteError = onRemoteError,
                        onSessionExpired = onSessionExpired,
                        onSuccess = {
                            returnTarget = null
                            successMessage = "Pengajuan pengembalian berhasil dikirim."
                            refresh()
                            scope.launch { notificationRepository.getNotifications() }
                        },
                    )
                }
            },
        )
    }

    SuccessDialogHost(message = successMessage, onDismiss = { successMessage = null })
}

@Composable
fun RemoteNotificationMutationScreen(
    notificationRepository: ApiNotificationRepository,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    var successMessage by remember { mutableStateOf<String?>(null) }
    var submittingId by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val (state, refresh) = rememberRemoteMutableState(
        loader = { notificationRepository.getNotifications() },
        isEmpty = { it.items.isEmpty() },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )

    RemoteMutationScaffold(
        title = "Notifikasi",
        subtitle = "Tandai notifikasi sebagai dibaca dari Server API.",
        state = state,
        onRetry = refresh,
        modifier = modifier,
        contentPadding = contentPadding,
    ) { page ->
        page.items.forEach { notification ->
            item {
                SectionCard(
                    title = notification.title,
                    trailing = notification.timestamp,
                ) {
                    Text(
                        text = notification.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = KelotraMuted,
                    )
                    Button(
                        onClick = {
                            if (submittingId != null) return@Button
                            submittingId = notification.id
                            scope.launch {
                                val result = notificationRepository.markNotificationRead(notification.id)
                                handleMutationResult(
                                    result = result,
                                    onRemoteError = onRemoteError,
                                    onSessionExpired = onSessionExpired,
                                    onSuccess = {
                                        successMessage = "Notifikasi ditandai sebagai dibaca."
                                        refresh()
                                    },
                                )
                                submittingId = null
                            }
                        },
                        enabled = submittingId == null,
                    ) {
                        Text(if (submittingId == notification.id) "Memproses..." else "Tandai Dibaca")
                    }
                }
            }
        }
    }

    SuccessDialogHost(message = successMessage, onDismiss = { successMessage = null })
}

@Composable
private fun <T> RemoteMutationScaffold(
    title: String,
    subtitle: String,
    state: RemoteReadState<T>,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: androidx.compose.foundation.lazy.LazyListScope.(T) -> Unit,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { PageHeader(title = title, subtitle = subtitle) }
        when (state) {
            RemoteReadState.Loading -> item { RemoteLoadingMutationCard() }
            RemoteReadState.Empty -> item { RemoteEmptyMutationCard("Belum ada data dari server.") }
            is RemoteReadState.Error -> item {
                RemoteErrorMutationCard(
                    error = state.error,
                    onRetry = onRetry,
                )
            }
            is RemoteReadState.Content -> content(state.data)
        }
    }
}

@Composable
private fun <T> rememberRemoteMutableState(
    loader: suspend () -> ApiResult<T>,
    isEmpty: (T) -> Boolean,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
): Pair<RemoteReadState<T>, () -> Unit> {
    var refreshKey by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<RemoteReadState<T>>(RemoteReadState.Loading) }

    LaunchedEffect(refreshKey) {
        state = RemoteReadState.Loading
        when (val result = loader()) {
            is ApiResult.Success -> {
                state = if (isEmpty(result.data)) RemoteReadState.Empty else RemoteReadState.Content(result.data)
            }
            is ApiResult.Failure -> {
                state = RemoteReadState.Error(result.error)
                onRemoteError(result.error)
                if (result.error.toRemoteUserMessage().sessionExpired) {
                    onSessionExpired()
                }
            }
        }
    }

    return state to { refreshKey += 1 }
}

private fun <T> handleMutationResult(
    result: ApiResult<T>,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    onSuccess: (T) -> Unit,
) {
    when (result) {
        is ApiResult.Success -> onSuccess(result.data)
        is ApiResult.Failure -> {
            onRemoteError(result.error)
            if (result.error.toRemoteUserMessage().sessionExpired) {
                onSessionExpired()
            }
        }
    }
}

@Composable
private fun RemoteCategoryActionCard(
    summary: RemoteCategorySummary,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    SectionCard(
        title = summary.category.name,
        trailing = "${summary.assetCount} aset",
    ) {
        InfoGrid(
            items = listOf(
                "Deskripsi" to summary.category.description.ifBlank { "-" },
                "Icon" to summary.category.iconName,
                "Dibuat" to summary.category.createdAt,
            ),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onEdit) { Text("Edit") }
            OutlinedButton(onClick = onDelete) { Text("Hapus") }
        }
    }
}

@Composable
private fun RemoteAssetActionCard(
    asset: Asset,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    RemoteAssetBaseCard(asset = asset) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onEdit) { Text("Edit") }
            OutlinedButton(onClick = onDelete) { Text("Hapus") }
        }
    }
}

@Composable
private fun RemoteMemberAssetActionCard(
    asset: Asset,
    onBorrow: () -> Unit,
) {
    RemoteAssetBaseCard(asset = asset) {
        Button(
            onClick = onBorrow,
            enabled = asset.availableQuantity > 0,
        ) {
            Text("Ajukan Peminjaman")
        }
    }
}

@Composable
private fun RemoteAssetBaseCard(
    asset: Asset,
    actions: @Composable () -> Unit,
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
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(asset.assetCode, style = MaterialTheme.typography.labelMedium, color = KelotraGreen)
                    Text(
                        asset.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = KelotraText,
                    )
                }
                AssetConditionChip(asset.condition)
            }
            InfoGrid(
                items = listOf(
                    "Kategori" to asset.categoryName,
                    "Tersedia" to "${asset.availableQuantity} dari ${asset.quantity}",
                    "Lokasi" to asset.location,
                    "Deskripsi" to asset.description.ifBlank { "-" },
                ),
            )
            actions()
        }
    }
}

@Composable
private fun RemoteBorrowingActionCard(
    borrowing: BorrowingResponseDto,
    primaryText: String?,
    secondaryText: String?,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit,
) {
    SectionCard(
        title = borrowing.assetName,
        trailing = borrowing.requestStatus.toIndonesianStatus(borrowing.borrowingStatus),
    ) {
        InfoGrid(
            items = listOf(
                "Peminjam" to borrowing.borrowerName,
                "Kegiatan" to borrowing.eventName,
                "Jumlah" to borrowing.quantity.toString(),
                "Tanggal pinjam" to formatIsoDateToDisplay(borrowing.borrowDate),
                "Batas kembali" to formatIsoDateToDisplay(borrowing.dueDate),
                "Kontak" to borrowing.borrowerContact,
            ),
        )
        borrowing.rejectionReason?.let {
            Text("Alasan penolakan: $it", color = KelotraDanger, style = MaterialTheme.typography.bodySmall)
        }
        borrowing.returnRequest?.let { request ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = KelotraMint,
                contentColor = KelotraGreen,
            ) {
                Text(
                    text = "Pengembalian: ${formatIsoDateToDisplay(request.returnDate)}, " +
                        "${request.returnedQuantity} unit, ${request.returnCondition}",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        if (primaryText != null || secondaryText != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (primaryText != null) {
                    Button(onClick = onPrimary) { Text(primaryText) }
                }
                if (secondaryText != null) {
                    OutlinedButton(onClick = onSecondary) { Text(secondaryText) }
                }
            }
        }
    }
}

@Composable
private fun RemoteCategoryFormDialog(
    mode: RemoteCategoryFormMode,
    onDismiss: () -> Unit,
    onSubmit: (CategoryFormData, (Boolean) -> Unit) -> Unit,
) {
    var name by remember(mode) { mutableStateOf(mode.category?.name.orEmpty()) }
    var description by remember(mode) { mutableStateOf(mode.category?.description.orEmpty()) }
    var iconName by remember(mode) { mutableStateOf(mode.category?.iconName ?: "category") }
    var errors by remember(mode) { mutableStateOf(emptyMap<String, String>()) }
    var isSubmitting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text(if (mode is RemoteCategoryFormMode.Edit) "Edit Kategori" else "Tambah Kategori") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama kategori") },
                    isError = errors[CategoryFormValidator.FIELD_NAME] != null,
                    supportingText = { FieldError(errors[CategoryFormValidator.FIELD_NAME]) },
                    enabled = !isSubmitting,
                    singleLine = true,
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi") },
                    enabled = !isSubmitting,
                )
                OutlinedTextField(
                    value = iconName,
                    onValueChange = { iconName = it },
                    label = { Text("Icon name") },
                    enabled = !isSubmitting,
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isSubmitting) return@Button
                    val form = CategoryFormData(name, description, iconName)
                    val validation = RemoteMutationValidator.validateCategory(form)
                    errors = validation.errors
                    if (validation.isValid) {
                        onSubmit(form) { isSubmitting = it }
                    }
                },
                enabled = !isSubmitting,
            ) {
                Text(if (isSubmitting) "Menyimpan..." else "Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Batal")
            }
        },
    )
}

@Composable
private fun RemoteAssetFormDialog(
    mode: RemoteAssetFormMode,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSubmit: (AssetFormData, (Boolean) -> Unit) -> Unit,
) {
    val asset = mode.asset
    var name by remember(mode) { mutableStateOf(asset?.name.orEmpty()) }
    var assetCode by remember(mode) { mutableStateOf(asset?.assetCode.orEmpty()) }
    var categoryId by remember(mode, categories) { mutableStateOf(asset?.categoryId ?: categories.firstOrNull()?.id.orEmpty()) }
    var quantity by remember(mode) { mutableStateOf(asset?.quantity?.toString().orEmpty()) }
    var availableQuantity by remember(mode) { mutableStateOf(asset?.availableQuantity?.toString().orEmpty()) }
    var condition by remember(mode) { mutableStateOf(asset?.condition ?: AssetCondition.GOOD) }
    var location by remember(mode) { mutableStateOf(asset?.location.orEmpty()) }
    var description by remember(mode) { mutableStateOf(asset?.description.orEmpty()) }
    var errors by remember(mode) { mutableStateOf(emptyMap<String, String>()) }
    var isSubmitting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text(if (mode is RemoteAssetFormMode.Edit) "Edit Aset" else "Tambah Aset") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(name, { name = it }, label = { Text("Nama aset") }, isError = errors[AssetFormValidator.FIELD_NAME] != null, supportingText = { FieldError(errors[AssetFormValidator.FIELD_NAME]) }, enabled = !isSubmitting, singleLine = true)
                OutlinedTextField(assetCode, { assetCode = it }, label = { Text("Kode aset") }, isError = errors[AssetFormValidator.FIELD_ASSET_CODE] != null, supportingText = { FieldError(errors[AssetFormValidator.FIELD_ASSET_CODE]) }, enabled = !isSubmitting, singleLine = true)
                Text("Kategori", style = MaterialTheme.typography.labelMedium, color = KelotraMuted)
                categories.forEach { category ->
                    val selected = category.id == categoryId
                    if (selected) {
                        Button(onClick = { categoryId = category.id }, enabled = !isSubmitting, modifier = Modifier.fillMaxWidth()) {
                            Text(category.name)
                        }
                    } else {
                        OutlinedButton(onClick = { categoryId = category.id }, enabled = !isSubmitting, modifier = Modifier.fillMaxWidth()) {
                            Text(category.name)
                        }
                    }
                }
                FieldError(errors[AssetFormValidator.FIELD_CATEGORY])
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(quantity, { quantity = it }, label = { Text("Total") }, isError = errors[AssetFormValidator.FIELD_QUANTITY] != null, supportingText = { FieldError(errors[AssetFormValidator.FIELD_QUANTITY]) }, enabled = !isSubmitting, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(availableQuantity, { availableQuantity = it }, label = { Text("Tersedia") }, isError = errors[AssetFormValidator.FIELD_AVAILABLE_QUANTITY] != null, supportingText = { FieldError(errors[AssetFormValidator.FIELD_AVAILABLE_QUANTITY]) }, enabled = !isSubmitting, singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("Kondisi", style = MaterialTheme.typography.labelMedium, color = KelotraMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssetCondition.entries.forEach { option ->
                        if (option == condition) {
                            Button(onClick = { condition = option }, enabled = !isSubmitting) { Text(option.label) }
                        } else {
                            OutlinedButton(onClick = { condition = option }, enabled = !isSubmitting) { Text(option.label) }
                        }
                    }
                }
                OutlinedTextField(location, { location = it }, label = { Text("Lokasi") }, isError = errors[AssetFormValidator.FIELD_LOCATION] != null, supportingText = { FieldError(errors[AssetFormValidator.FIELD_LOCATION]) }, enabled = !isSubmitting, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text("Deskripsi") }, enabled = !isSubmitting)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isSubmitting) return@Button
                    val category = categories.firstOrNull { it.id == categoryId }
                    val form = AssetFormData(
                        name = name,
                        assetCode = assetCode,
                        categoryId = categoryId,
                        categoryName = category?.name.orEmpty(),
                        quantity = quantity.toIntOrNull(),
                        availableQuantity = availableQuantity.toIntOrNull(),
                        condition = condition,
                        location = location,
                        description = description,
                    )
                    val validation = RemoteMutationValidator.validateAsset(form)
                    errors = validation.errors
                    if (validation.isValid) {
                        onSubmit(form) { isSubmitting = it }
                    }
                },
                enabled = !isSubmitting,
            ) {
                Text(if (isSubmitting) "Menyimpan..." else "Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("Batal") }
        },
    )
}

@Composable
private fun RemoteBorrowingRequestDialog(
    asset: Asset,
    currentUser: CurrentUser,
    onDismiss: () -> Unit,
    onSubmit: (BorrowingRequestFormData, (Boolean) -> Unit) -> Unit,
) {
    var contact by remember(asset) { mutableStateOf("") }
    var eventName by remember(asset) { mutableStateOf("") }
    var quantity by remember(asset) { mutableStateOf("1") }
    var borrowDate by remember(asset) { mutableStateOf("") }
    var dueDate by remember(asset) { mutableStateOf("") }
    var notes by remember(asset) { mutableStateOf("") }
    var errors by remember(asset) { mutableStateOf(emptyMap<String, String>()) }
    var isSubmitting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Ajukan Peminjaman") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("${asset.name} - tersedia ${asset.availableQuantity}", color = KelotraMuted)
                OutlinedTextField(
                    value = contact,
                    onValueChange = {
                        contact = it
                        errors = errors - BorrowingFormValidator.FIELD_BORROWER_CONTACT
                    },
                    label = { Text("Nomor WhatsApp") },
                    isError = errors[BorrowingFormValidator.FIELD_BORROWER_CONTACT] != null,
                    supportingText = { FieldError(errors[BorrowingFormValidator.FIELD_BORROWER_CONTACT]) },
                    enabled = !isSubmitting,
                    singleLine = true,
                )
                OutlinedTextField(
                    value = eventName,
                    onValueChange = {
                        eventName = it
                        errors = errors - BorrowingFormValidator.FIELD_EVENT_NAME
                    },
                    label = { Text("Nama kegiatan") },
                    isError = errors[BorrowingFormValidator.FIELD_EVENT_NAME] != null,
                    supportingText = { FieldError(errors[BorrowingFormValidator.FIELD_EVENT_NAME]) },
                    enabled = !isSubmitting,
                    singleLine = true,
                )
                OutlinedTextField(
                    value = quantity,
                    onValueChange = {
                        quantity = it.filter(Char::isDigit)
                        errors = errors - BorrowingFormValidator.FIELD_QUANTITY
                    },
                    label = { Text("Jumlah pinjam") },
                    isError = errors[BorrowingFormValidator.FIELD_QUANTITY] != null,
                    supportingText = { FieldError(errors[BorrowingFormValidator.FIELD_QUANTITY]) },
                    enabled = !isSubmitting,
                    singleLine = true,
                )
                KelotraDateField(
                    label = "Tanggal pinjam",
                    displayValue = borrowDate,
                    onDisplayValueChange = {
                        borrowDate = it
                        errors = errors - BorrowingFormValidator.FIELD_BORROW_DATE
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSubmitting,
                    requiredMessage = "Tanggal pinjam wajib diisi.",
                    externalError = errors[BorrowingFormValidator.FIELD_BORROW_DATE],
                )
                KelotraDateField(
                    label = "Batas kembali",
                    displayValue = dueDate,
                    onDisplayValueChange = {
                        dueDate = it
                        errors = errors - BorrowingFormValidator.FIELD_DUE_DATE
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSubmitting,
                    requiredMessage = "Batas pengembalian wajib diisi.",
                    externalError = errors[BorrowingFormValidator.FIELD_DUE_DATE],
                )
                OutlinedTextField(notes, { notes = it }, label = { Text("Catatan") }, enabled = !isSubmitting)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isSubmitting) return@Button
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
                        borrowerName = currentUser.name,
                        borrowerContact = contact,
                        eventName = eventName,
                        assetId = asset.id,
                        quantity = quantity.toIntOrNull(),
                        borrowDate = borrowDateIso.orEmpty(),
                        dueDate = dueDateIso.orEmpty(),
                        notes = notes,
                    )
                    val validation = RemoteMutationValidator.validateBorrowing(form, asset.availableQuantity)
                    val combinedErrors = validation.errors + dateErrors
                    errors = combinedErrors
                    if (combinedErrors.isEmpty()) {
                        onSubmit(form) { isSubmitting = it }
                    }
                },
                enabled = !isSubmitting,
            ) {
                Text(if (isSubmitting) "Mengirim..." else "Kirim")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("Batal") }
        },
    )
}

@Composable
private fun RemoteRejectDialog(
    borrowing: BorrowingResponseDto,
    onDismiss: () -> Unit,
    onSubmit: (String, (Boolean) -> Unit) -> Unit,
) {
    var reason by remember(borrowing.id) { mutableStateOf("") }
    var errors by remember(borrowing.id) { mutableStateOf(emptyMap<String, String>()) }
    var isSubmitting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Tolak Peminjaman") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${borrowing.assetName} - ${borrowing.borrowerName}", color = KelotraMuted)
                OutlinedTextField(
                    value = reason,
                    onValueChange = {
                        reason = it
                        errors = errors - RemoteMutationValidator.FIELD_REJECTION_REASON
                    },
                    label = { Text("Alasan penolakan") },
                    isError = errors[RemoteMutationValidator.FIELD_REJECTION_REASON] != null,
                    supportingText = { FieldError(errors[RemoteMutationValidator.FIELD_REJECTION_REASON]) },
                    enabled = !isSubmitting,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isSubmitting) return@Button
                    val validation = RemoteMutationValidator.validateReject(reason)
                    errors = validation.errors
                    if (validation.isValid) {
                        onSubmit(reason) { isSubmitting = it }
                    }
                },
                enabled = !isSubmitting,
            ) {
                Text(if (isSubmitting) "Menolak..." else "Tolak")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("Batal") }
        },
    )
}

@Composable
private fun RemoteReturnRequestDialog(
    borrowing: BorrowingResponseDto,
    onDismiss: () -> Unit,
    onSubmit: (ReturnRequestFormData, (Boolean) -> Unit) -> Unit,
) {
    var returnDate by remember(borrowing.id) { mutableStateOf("") }
    var returnedQuantity by remember(borrowing.id) { mutableStateOf(borrowing.quantity.toString()) }
    var condition by remember(borrowing.id) { mutableStateOf(AssetCondition.GOOD) }
    var notes by remember(borrowing.id) { mutableStateOf("") }
    var errors by remember(borrowing.id) { mutableStateOf(emptyMap<String, String>()) }
    var isSubmitting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Ajukan Pengembalian") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("${borrowing.assetName} - ${borrowing.quantity} unit", color = KelotraMuted)
                KelotraDateField(
                    label = "Tanggal kembali",
                    displayValue = returnDate,
                    onDisplayValueChange = {
                        returnDate = it
                        errors = errors - ReturnFormValidator.FIELD_RETURN_DATE
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSubmitting,
                    requiredMessage = "Tanggal pengembalian wajib diisi.",
                    externalError = errors[ReturnFormValidator.FIELD_RETURN_DATE],
                )
                OutlinedTextField(
                    value = returnedQuantity,
                    onValueChange = {
                        returnedQuantity = it.filter(Char::isDigit)
                        errors = errors - ReturnFormValidator.FIELD_QUANTITY
                    },
                    label = { Text("Jumlah dikembalikan") },
                    isError = errors[ReturnFormValidator.FIELD_QUANTITY] != null,
                    supportingText = { FieldError(errors[ReturnFormValidator.FIELD_QUANTITY]) },
                    enabled = !isSubmitting,
                    singleLine = true,
                )
                ConditionSelector(condition = condition, onConditionSelected = { condition = it }, enabled = !isSubmitting)
                OutlinedTextField(notes, { notes = it }, label = { Text("Catatan") }, enabled = !isSubmitting)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isSubmitting) return@Button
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
                    val validation = RemoteMutationValidator.validateReturnRequest(form, borrowing.quantity, borrowing.borrowDate)
                    val combinedErrors = validation.errors + dateErrors
                    errors = combinedErrors
                    if (combinedErrors.isEmpty()) {
                        onSubmit(form) { isSubmitting = it }
                    }
                },
                enabled = !isSubmitting,
            ) {
                Text(if (isSubmitting) "Mengirim..." else "Kirim")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("Batal") }
        },
    )
}

@Composable
private fun RemoteVerifyReturnDialog(
    borrowing: BorrowingResponseDto,
    onDismiss: () -> Unit,
    onSubmit: (ReturnVerificationFormData, (Boolean) -> Unit) -> Unit,
) {
    var acceptedQuantity by remember(borrowing.id) { mutableStateOf(borrowing.quantity.toString()) }
    var condition by remember(borrowing.id) { mutableStateOf(AssetCondition.GOOD) }
    var notes by remember(borrowing.id) { mutableStateOf("") }
    var errors by remember(borrowing.id) { mutableStateOf(emptyMap<String, String>()) }
    var isSubmitting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Verifikasi Pengembalian") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${borrowing.assetName} - ${borrowing.borrowerName}", color = KelotraMuted)
                OutlinedTextField(
                    value = acceptedQuantity,
                    onValueChange = {
                        acceptedQuantity = it.filter(Char::isDigit)
                        errors = errors - ReturnFormValidator.FIELD_ACCEPTED_QUANTITY
                    },
                    label = { Text("Jumlah diterima") },
                    isError = errors[ReturnFormValidator.FIELD_ACCEPTED_QUANTITY] != null,
                    supportingText = { FieldError(errors[ReturnFormValidator.FIELD_ACCEPTED_QUANTITY]) },
                    enabled = !isSubmitting,
                    singleLine = true,
                )
                ConditionSelector(condition = condition, onConditionSelected = { condition = it }, enabled = !isSubmitting)
                OutlinedTextField(notes, { notes = it }, label = { Text("Catatan verifikasi") }, enabled = !isSubmitting)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isSubmitting) return@Button
                    val form = ReturnVerificationFormData(
                        acceptedQuantity = acceptedQuantity.toIntOrNull(),
                        returnCondition = condition,
                        notes = notes,
                    )
                    val validation = RemoteMutationValidator.validateReturnVerification(form, borrowing.quantity)
                    errors = validation.errors
                    if (validation.isValid) {
                        onSubmit(form) { isSubmitting = it }
                    }
                },
                enabled = !isSubmitting,
            ) {
                Text(if (isSubmitting) "Memverifikasi..." else "Verifikasi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("Batal") }
        },
    )
}

@Composable
private fun RemoteConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: ((Boolean) -> Unit) -> Unit,
) {
    var isSubmitting by remember { mutableStateOf(false) }
    KelotraDialog(
        title = title,
        message = message,
        type = KelotraDialogType.CONFIRMATION,
        primaryButtonText = if (isSubmitting) "Memproses..." else confirmText,
        primaryButtonEnabled = !isSubmitting,
        secondaryButtonText = "Batal",
        onPrimaryClick = {
            if (!isSubmitting) {
                onConfirm { isSubmitting = it }
            }
        },
        onSecondaryClick = { if (!isSubmitting) onDismiss() },
        onDismiss = { if (!isSubmitting) onDismiss() },
    )
}

@Composable
private fun ConditionSelector(
    condition: AssetCondition,
    onConditionSelected: (AssetCondition) -> Unit,
    enabled: Boolean,
) {
    Text("Kondisi", style = MaterialTheme.typography.labelMedium, color = KelotraMuted)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AssetCondition.entries.forEach { option ->
            if (option == condition) {
                Button(onClick = { onConditionSelected(option) }, enabled = enabled) { Text(option.label) }
            } else {
                OutlinedButton(onClick = { onConditionSelected(option) }, enabled = enabled) { Text(option.label) }
            }
        }
    }
}

@Composable
private fun FieldError(message: String?) {
    if (!message.isNullOrBlank()) {
        Text(
            text = message,
            style = MaterialTheme.typography.labelSmall,
            color = KelotraDanger,
        )
    }
}

@Composable
private fun RemoteLoadingMutationCard() {
    SectionCard(title = "Memuat data") {
        Text("Mengambil data dari server...", style = MaterialTheme.typography.bodyMedium, color = KelotraMuted)
    }
}

@Composable
private fun RemoteEmptyMutationCard(message: String) {
    SectionCard(title = "Data kosong") {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = KelotraMuted)
    }
}

@Composable
private fun RemoteErrorMutationCard(
    error: ApiError,
    onRetry: () -> Unit,
) {
    val message = error.toRemoteUserMessage()
    SectionCard(title = message.title) {
        Text(message.message, style = MaterialTheme.typography.bodyMedium, color = KelotraMuted)
        Button(onClick = onRetry) { Text("Coba lagi") }
    }
}

@Composable
private fun SuccessDialogHost(
    message: String?,
    onDismiss: () -> Unit,
) {
    message?.let {
        KelotraDialog(
            title = "Berhasil",
            message = it,
            type = KelotraDialogType.SUCCESS,
            primaryButtonText = "Mengerti",
            onPrimaryClick = onDismiss,
            onDismiss = onDismiss,
        )
    }
}

private fun BorrowingResponseDto.canAdminApprove(): Boolean =
    requestStatus == "PENDING"

private fun BorrowingResponseDto.canAdminVerifyReturn(): Boolean =
    returnRequest != null &&
        (borrowingStatus == "RETURN_REQUESTED" || returnRequest.status == "PENDING")

private fun BorrowingResponseDto.canMemberRequestReturn(): Boolean =
    requestStatus == "APPROVED" &&
        (borrowingStatus == "BORROWED" || borrowingStatus == "OVERDUE")

private fun String.toIndonesianStatus(borrowingStatus: String?): String =
    when {
        this == "PENDING" -> "Menunggu"
        this == "REJECTED" -> "Ditolak"
        borrowingStatus == "RETURN_REQUESTED" -> "Menunggu Verifikasi"
        borrowingStatus == "RETURNED" -> "Dikembalikan"
        borrowingStatus == "OVERDUE" -> "Terlambat"
        borrowingStatus == "BORROWED" -> "Dipinjam"
        else -> this
    }

private sealed class RemoteCategoryFormMode {
    data object Create : RemoteCategoryFormMode()
    data class Edit(val summary: RemoteCategorySummary) : RemoteCategoryFormMode()

    val category: Category?
        get() = (this as? Edit)?.summary?.category
}

private sealed class RemoteAssetFormMode {
    data object Create : RemoteAssetFormMode()
    data class Edit(val target: Asset) : RemoteAssetFormMode()

    val asset: Asset?
        get() = (this as? Edit)?.target
}

private data class RemoteAssetScreenData(
    val assets: List<Asset>,
    val categories: List<Category>,
)

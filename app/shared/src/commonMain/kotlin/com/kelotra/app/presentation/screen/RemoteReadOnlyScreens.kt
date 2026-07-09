package com.kelotra.app.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kelotra.app.core.date.formatIsoDateToDisplay
import com.kelotra.app.data.DashboardMetric
import com.kelotra.app.data.remote.dto.AssetsByCategoryDto
import com.kelotra.app.data.remote.dto.BorrowingResponseDto
import com.kelotra.app.data.remote.dto.DashboardReportDto
import com.kelotra.app.data.remote.dto.InventoryCategoryDto
import com.kelotra.app.data.remote.dto.InventoryReportDto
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
import com.kelotra.app.domain.model.CurrentUser
import com.kelotra.app.domain.model.MemberNotification
import com.kelotra.app.presentation.component.AssetCard
import com.kelotra.app.presentation.component.AssetConditionChip
import com.kelotra.app.presentation.component.InfoGrid
import com.kelotra.app.presentation.component.LabelChip
import com.kelotra.app.presentation.component.MetricGrid
import com.kelotra.app.presentation.component.PageHeader
import com.kelotra.app.presentation.component.SectionCard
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
import com.kelotra.app.presentation.theme.conditionContainerColor
import com.kelotra.app.presentation.theme.conditionContentColor

@Composable
fun RemoteAdminDashboardScreen(
    reportsRepository: ApiReportsRepository,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val (state, retry) = rememberRemoteReadState(
        loader = { reportsRepository.getDashboardReport() },
        isEmpty = { false },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )

    RemoteReadScaffold(
        title = "Dashboard",
        subtitle = "Data administrasi real-time dari server Kelotra.",
        state = state,
        onRetry = retry,
        modifier = modifier,
        contentPadding = contentPadding,
    ) { report ->
        item {
            MetricGrid(
                metrics = listOf(
                    DashboardMetric("Total aset", report.totalAssets, "Unit aset terdaftar"),
                    DashboardMetric("Tersedia", report.availableAssets, "Unit siap dipinjam"),
                    DashboardMetric("Dipinjam", report.borrowedAssets, "Unit sedang digunakan"),
                    DashboardMetric("Rusak", report.damagedAssets, "Unit perlu tindak lanjut"),
                ),
            )
        }
        item {
            RemoteDashboardPanels(report = report)
        }
    }
}

@Composable
fun RemoteAssetsScreen(
    assetRepository: ApiAssetRepository,
    title: String,
    subtitle: String,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val (state, retry) = rememberRemoteReadState(
        loader = { assetRepository.getAssets() },
        isEmpty = { it.isEmpty() },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )
    var query by remember { mutableStateOf("") }

    RemoteReadScaffold(
        title = title,
        subtitle = subtitle,
        state = state,
        onRetry = retry,
        modifier = modifier,
        contentPadding = contentPadding,
    ) { assets ->
        item {
            RemoteActionNotice(
                text = "Mode Server API saat ini hanya membaca data. Tambah, edit, dan hapus aset akan tersedia pada fase berikutnya.",
            )
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Cari nama atau kode aset") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        val filteredAssets = assets.filter {
            val normalizedQuery = query.trim().lowercase()
            normalizedQuery.isBlank() ||
                it.name.lowercase().contains(normalizedQuery) ||
                it.assetCode.lowercase().contains(normalizedQuery)
        }
        if (filteredAssets.isEmpty()) {
            item {
                RemoteEmptyCard(message = "Tidak ada aset yang sesuai dengan pencarian.")
            }
        } else {
            filteredAssets.forEach { asset ->
                item {
                    AssetCard(asset = asset)
                }
            }
        }
    }
}

@Composable
fun RemoteCategoriesScreen(
    categoryRepository: ApiCategoryRepository,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val (state, retry) = rememberRemoteReadState(
        loader = { categoryRepository.getCategorySummaries() },
        isEmpty = { it.isEmpty() },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )

    RemoteReadScaffold(
        title = "Kategori",
        subtitle = "Daftar kategori aset dari backend Kelotra.",
        state = state,
        onRetry = retry,
        modifier = modifier,
        contentPadding = contentPadding,
    ) { categories ->
        item {
            RemoteActionNotice(
                text = "Tambah, edit, dan hapus kategori di Server API mode belum diaktifkan.",
            )
        }
        categories.forEach { summary ->
            item {
                RemoteCategoryCard(summary = summary)
            }
        }
    }
}

@Composable
fun RemoteBorrowingsScreen(
    borrowingRepository: ApiBorrowingRepository,
    title: String,
    subtitle: String,
    memberOnly: Boolean,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val (state, retry) = rememberRemoteReadState(
        loader = {
            if (memberOnly) {
                borrowingRepository.getMyBorrowings()
            } else {
                borrowingRepository.getAdminBorrowings()
            }
        },
        isEmpty = { it.items.isEmpty() },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )

    RemoteReadScaffold(
        title = title,
        subtitle = subtitle,
        state = state,
        onRetry = retry,
        modifier = modifier,
        contentPadding = contentPadding,
    ) { page ->
        item {
            RemoteActionNotice(
                text = "Aksi setujui, tolak, ajukan, dan verifikasi belum dihubungkan ke Server API pada fase ini.",
            )
        }
        page.items.forEach { borrowing ->
            item {
                RemoteBorrowingCard(borrowing = borrowing)
            }
        }
    }
}

@Composable
fun RemoteReturnsScreen(
    borrowingRepository: ApiBorrowingRepository,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val (state, retry) = rememberRemoteReadState(
        loader = { borrowingRepository.getAdminBorrowings() },
        isEmpty = { page -> page.items.none { it.returnRequest != null } },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )

    RemoteReadScaffold(
        title = "Pengembalian",
        subtitle = "Pengajuan pengembalian yang tercatat di backend.",
        state = state,
        onRetry = retry,
        modifier = modifier,
        contentPadding = contentPadding,
    ) { page ->
        item {
            RemoteActionNotice(
                text = "Konfirmasi pengembalian server akan tersedia pada fase mutation berikutnya.",
            )
        }
        page.items
            .filter { it.returnRequest != null }
            .forEach { borrowing ->
                item {
                    RemoteBorrowingCard(borrowing = borrowing)
                }
            }
    }
}

@Composable
fun RemoteNotificationsScreen(
    notificationRepository: ApiNotificationRepository,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val (state, retry) = rememberRemoteReadState(
        loader = { notificationRepository.getNotifications() },
        isEmpty = { it.items.isEmpty() },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )

    RemoteReadScaffold(
        title = "Notifikasi",
        subtitle = "Notifikasi akun dari backend Kelotra.",
        state = state,
        onRetry = retry,
        modifier = modifier,
        contentPadding = contentPadding,
    ) { page ->
        page.items.forEach { notification ->
            item {
                RemoteNotificationCard(notification = notification)
            }
        }
    }
}

@Composable
fun RemoteInventoryReportScreen(
    reportsRepository: ApiReportsRepository,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val (state, retry) = rememberRemoteReadState(
        loader = { reportsRepository.getInventoryReport() },
        isEmpty = { it.items.isEmpty() },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )

    RemoteReadScaffold(
        title = "Laporan",
        subtitle = "Ringkasan inventaris read-only dari backend.",
        state = state,
        onRetry = retry,
        modifier = modifier,
        contentPadding = contentPadding,
    ) { report ->
        item {
            MetricGrid(
                metrics = listOf(
                    DashboardMetric("Kategori", report.summary.totalCategories, "Kategori aktif"),
                    DashboardMetric("Total unit", report.summary.totalQuantity, "Seluruh unit aset"),
                    DashboardMetric("Tersedia", report.summary.availableQuantity, "Unit siap dipakai"),
                    DashboardMetric("Dipinjam", report.summary.borrowedQuantity, "Unit sedang dipinjam"),
                ),
            )
        }
        report.items.forEach { category ->
            item {
                RemoteInventoryCategoryCard(item = category)
            }
        }
    }
}

@Composable
fun RemoteActivityHistoryScreen(
    reportsRepository: ApiReportsRepository,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val (state, retry) = rememberRemoteReadState(
        loader = { reportsRepository.getDashboardReport() },
        isEmpty = { it.recentActivities.isEmpty() },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )

    RemoteReadScaffold(
        title = "Riwayat",
        subtitle = "Aktivitas terbaru yang tercatat di Server API.",
        state = state,
        onRetry = retry,
        modifier = modifier,
        contentPadding = contentPadding,
    ) { report ->
        report.recentActivities.forEach { activity ->
            item {
                RemoteActivityRow(
                    title = activity.type.replace('_', ' '),
                    description = activity.description,
                    timestamp = activity.createdAt,
                )
            }
        }
    }
}

@Composable
fun RemoteMemberHomeScreen(
    currentUser: CurrentUser,
    assetRepository: ApiAssetRepository,
    borrowingRepository: ApiBorrowingRepository,
    notificationRepository: ApiNotificationRepository,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val (assetState, retryAssets) = rememberRemoteReadState(
        loader = { assetRepository.getAssets() },
        isEmpty = { it.isEmpty() },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )
    val (borrowingState, retryBorrowings) = rememberRemoteReadState(
        loader = { borrowingRepository.getMyBorrowings() },
        isEmpty = { false },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )
    val (notificationState, retryNotifications) = rememberRemoteReadState(
        loader = { notificationRepository.getNotifications() },
        isEmpty = { false },
        onRemoteError = onRemoteError,
        onSessionExpired = onSessionExpired,
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeader(
                title = "Beranda",
                subtitle = "Halo, ${currentUser.name}. Data berikut dibaca dari Server API.",
            )
        }
        item {
            val totalAssets = (assetState as? RemoteReadState.Content)?.data?.sumOf { it.quantity } ?: 0
            val activeBorrowings = (borrowingState as? RemoteReadState.Content)?.data?.items?.size ?: 0
            val notificationCount = (notificationState as? RemoteReadState.Content)?.data?.items?.size ?: 0
            MetricGrid(
                metrics = listOf(
                    DashboardMetric("Aset", totalAssets, "Unit terlihat"),
                    DashboardMetric("Peminjaman", activeBorrowings, "Data akun"),
                    DashboardMetric("Notifikasi", notificationCount, "Pesan terbaru"),
                    DashboardMetric("Mode", 1, "Server API"),
                ),
            )
        }
        item {
            RemoteMultiStateNotice(
                states = listOf(assetState, borrowingState, notificationState),
                onRetry = {
                    retryAssets()
                    retryBorrowings()
                    retryNotifications()
                },
            )
        }
        val assets = (assetState as? RemoteReadState.Content)?.data.orEmpty().take(4)
        if (assets.isNotEmpty()) {
            item {
                SectionCard(title = "Aset tersedia", trailing = "${assets.size} item") {
                    assets.forEachIndexed { index, asset ->
                        AssetCard(asset = asset)
                        if (index != assets.lastIndex) {
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RemoteProfileScreen(
    currentUser: CurrentUser,
    onLogout: () -> Unit,
    title: String = "Profil",
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeader(
                title = title,
                subtitle = "Informasi akun Server API yang sedang aktif.",
            )
        }
        item {
            SectionCard(title = "Akun") {
                InfoGrid(
                    items = listOf(
                        "Nama" to currentUser.name,
                        "Email" to currentUser.email,
                        "Role" to currentUser.role.label,
                        "Unit" to currentUser.unit,
                    ),
                )
                Button(onClick = onLogout) {
                    Text("Logout Server API")
                }
            }
        }
    }
}

@Composable
private fun RemoteDashboardPanels(report: DashboardReportDto) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth >= 920.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                RemoteActivityPanel(report = report, modifier = Modifier.weight(1.2f))
                RemoteCategoryReportPanel(report = report, modifier = Modifier.weight(1f))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                RemoteActivityPanel(report = report)
                RemoteCategoryReportPanel(report = report)
            }
        }
    }
}

@Composable
private fun RemoteActivityPanel(
    report: DashboardReportDto,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        title = "Aktivitas terbaru",
        trailing = "${report.recentActivities.size} aktivitas",
        modifier = modifier,
    ) {
        if (report.recentActivities.isEmpty()) {
            Text(
                text = "Belum ada aktivitas dari server.",
                style = MaterialTheme.typography.bodySmall,
                color = KelotraMuted,
            )
        } else {
            report.recentActivities.forEachIndexed { index, activity ->
                RemoteActivityRow(
                    title = activity.type.replace('_', ' '),
                    description = activity.description,
                    timestamp = activity.createdAt,
                )
                if (index != report.recentActivities.lastIndex) {
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun RemoteCategoryReportPanel(
    report: DashboardReportDto,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        title = "Aset berdasarkan kategori",
        trailing = "${report.assetsByCategory.size} kategori",
        modifier = modifier,
    ) {
        if (report.assetsByCategory.isEmpty()) {
            Text(
                text = "Belum ada ringkasan kategori.",
                style = MaterialTheme.typography.bodySmall,
                color = KelotraMuted,
            )
        } else {
            report.assetsByCategory.forEachIndexed { index, item ->
                RemoteCategoryReportRow(item = item)
                if (index != report.assetsByCategory.lastIndex) {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun RemoteCategoryReportRow(item: AssetsByCategoryDto) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.categoryName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = KelotraText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${item.totalQuantity} unit",
                style = MaterialTheme.typography.labelMedium,
                color = KelotraGreen,
            )
        }
        InfoGrid(
            items = listOf(
                "Tersedia" to item.availableQuantity.toString(),
                "Dipinjam" to item.borrowedQuantity.toString(),
                "Rusak" to item.damagedQuantity.toString(),
                "Hilang" to item.lostQuantity.toString(),
            ),
        )
    }
}

@Composable
private fun RemoteCategoryCard(summary: RemoteCategorySummary) {
    SectionCard(
        title = summary.category.name,
        trailing = "${summary.assetCount} aset",
    ) {
        InfoGrid(
            items = listOf(
                "Deskripsi" to summary.category.description.ifBlank { "-" },
                "Icon" to summary.category.iconName,
                "Dibuat" to summary.category.createdAt,
                "Status" to "Read-only Server API",
            ),
        )
    }
}

@Composable
private fun RemoteBorrowingCard(borrowing: BorrowingResponseDto) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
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
                    Text(
                        text = borrowing.assetName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = KelotraText,
                    )
                    Text(
                        text = "${borrowing.borrowerName} - ${borrowing.eventName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = KelotraMuted,
                    )
                }
                RemoteStatusChip(
                    requestStatus = borrowing.requestStatus,
                    borrowingStatus = borrowing.borrowingStatus,
                )
            }
            InfoGrid(
                items = listOf(
                    "Kode aset" to borrowing.assetCode,
                    "Jumlah" to borrowing.quantity.toString(),
                    "Pinjam" to formatIsoDateToDisplay(borrowing.borrowDate),
                    "Batas kembali" to formatIsoDateToDisplay(borrowing.dueDate),
                    "Kontak" to borrowing.borrowerContact,
                    "Catatan" to borrowing.notes.ifBlank { "-" },
                ),
            )
            if (borrowing.rejectionReason != null) {
                Text(
                    text = "Alasan penolakan: ${borrowing.rejectionReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = KelotraDanger,
                )
            }
            borrowing.returnRequest?.let { request ->
                SectionCard(title = "Pengajuan pengembalian") {
                    InfoGrid(
                        items = listOf(
                            "Tanggal" to formatIsoDateToDisplay(request.returnDate),
                            "Jumlah" to request.returnedQuantity.toString(),
                            "Kondisi" to request.returnCondition,
                            "Status" to request.status,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun RemoteNotificationCard(notification: MemberNotification) {
    SectionCard(
        title = notification.title,
        trailing = notification.timestamp,
    ) {
        Text(
            text = notification.description,
            style = MaterialTheme.typography.bodyMedium,
            color = KelotraMuted,
        )
    }
}

@Composable
private fun RemoteInventoryCategoryCard(item: InventoryCategoryDto) {
    SectionCard(
        title = item.categoryName,
        trailing = "${item.assetCount} aset",
    ) {
        InfoGrid(
            items = listOf(
                "Total unit" to item.totalQuantity.toString(),
                "Tersedia" to item.availableQuantity.toString(),
                "Dipinjam" to item.borrowedQuantity.toString(),
                "Rusak" to item.damagedQuantity.toString(),
                "Hilang" to item.lostQuantity.toString(),
            ),
        )
    }
}

@Composable
private fun RemoteActivityRow(
    title: String,
    description: String,
    timestamp: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            shape = androidx.compose.foundation.shape.CircleShape,
            color = KelotraMint,
            contentColor = KelotraGreen,
        ) {
            Text(
                text = title.take(1).ifBlank { "A" },
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = KelotraText,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = timestamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = KelotraMuted,
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = KelotraMuted,
            )
        }
    }
}

@Composable
private fun RemoteStatusChip(
    requestStatus: String,
    borrowingStatus: String?,
) {
    val label = when {
        requestStatus == "PENDING" -> "Menunggu"
        requestStatus == "REJECTED" -> "Ditolak"
        borrowingStatus == "RETURN_REQUESTED" -> "Menunggu Verifikasi"
        borrowingStatus == "RETURNED" -> "Dikembalikan"
        borrowingStatus == "OVERDUE" -> "Terlambat"
        borrowingStatus == "BORROWED" -> "Dipinjam"
        else -> requestStatus
    }
    val containerColor = when (label) {
        "Ditolak", "Terlambat" -> conditionContainerColor(AssetCondition.DAMAGED)
        "Dikembalikan" -> conditionContainerColor(AssetCondition.GOOD)
        "Dipinjam" -> KelotraMint
        else -> KelotraMint
    }
    val contentColor = when (label) {
        "Ditolak", "Terlambat" -> KelotraDanger
        "Dikembalikan" -> KelotraSuccess
        "Menunggu Verifikasi" -> KelotraWarning
        "Dipinjam" -> KelotraInfo
        else -> KelotraGreen
    }
    LabelChip(
        text = label,
        containerColor = containerColor,
        contentColor = contentColor,
    )
}

@Composable
private fun RemoteActionNotice(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
        color = KelotraMint,
        contentColor = KelotraGreen,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun RemoteEmptyCard(message: String) {
    SectionCard(title = "Data kosong") {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = KelotraMuted,
        )
    }
}

@Composable
private fun RemoteErrorCard(
    error: ApiError,
    onRetry: () -> Unit,
) {
    val message = error.toRemoteUserMessage()
    SectionCard(title = message.title) {
        Text(
            text = message.message,
            style = MaterialTheme.typography.bodyMedium,
            color = KelotraMuted,
        )
        Button(onClick = onRetry) {
            Text("Coba lagi")
        }
    }
}

@Composable
private fun RemoteLoadingCard() {
    SectionCard(title = "Memuat data") {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.padding(vertical = 4.dp),
                strokeWidth = 2.dp,
                color = KelotraGreen,
            )
            Text(
                text = "Mengambil data dari server...",
                style = MaterialTheme.typography.bodyMedium,
                color = KelotraMuted,
            )
        }
    }
}

@Composable
private fun RemoteMultiStateNotice(
    states: List<RemoteReadState<*>>,
    onRetry: () -> Unit,
) {
    val firstError = states.firstNotNullOfOrNull { (it as? RemoteReadState.Error)?.error }
    when {
        states.any { it is RemoteReadState.Loading } -> RemoteLoadingCard()
        firstError != null -> RemoteErrorCard(error = firstError, onRetry = onRetry)
    }
}

@Composable
private fun <T> RemoteReadScaffold(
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
        item {
            PageHeader(title = title, subtitle = subtitle)
        }
        when (state) {
            RemoteReadState.Loading -> item { RemoteLoadingCard() }
            RemoteReadState.Empty -> item { RemoteEmptyCard(message = "Belum ada data dari server.") }
            is RemoteReadState.Error -> item { RemoteErrorCard(error = state.error, onRetry = onRetry) }
            is RemoteReadState.Content -> content(state.data)
        }
    }
}

@Composable
private fun <T> rememberRemoteReadState(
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
                state = if (isEmpty(result.data)) {
                    RemoteReadState.Empty
                } else {
                    RemoteReadState.Content(result.data)
                }
            }
            is ApiResult.Failure -> {
                state = RemoteReadState.Error(result.error)
                val message = result.error.toRemoteUserMessage()
                onRemoteError(result.error)
                if (message.sessionExpired) {
                    onSessionExpired()
                }
            }
        }
    }

    return state to { refreshKey += 1 }
}

package com.kelotra.app.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kelotra.app.data.DashboardMetric
import com.kelotra.app.data.DummyKelotraData
import com.kelotra.app.domain.model.Asset
import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.BorrowRequestStatus
import com.kelotra.app.domain.model.Borrowing
import com.kelotra.app.domain.model.BorrowingStatus
import com.kelotra.app.domain.model.CurrentUser
import com.kelotra.app.presentation.component.ActivityRow
import com.kelotra.app.presentation.component.AssetCard
import com.kelotra.app.presentation.component.InfoGrid
import com.kelotra.app.presentation.component.LoanCard
import com.kelotra.app.presentation.component.MetricGrid
import com.kelotra.app.presentation.component.PageHeader
import com.kelotra.app.presentation.component.SectionCard
import com.kelotra.app.presentation.theme.KelotraBorder
import com.kelotra.app.presentation.theme.KelotraCard
import com.kelotra.app.presentation.theme.KelotraGreen
import com.kelotra.app.presentation.theme.KelotraMuted
import com.kelotra.app.presentation.theme.KelotraText

@Composable
fun MemberHomeScreen(
    currentUser: CurrentUser,
    assets: List<Asset> = DummyKelotraData.assets,
    borrowings: List<Borrowing> = emptyList(),
    notificationCount: Int = 0,
    activityLabel: String = "Demo lokal",
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val activeBorrowings = borrowings.count {
        it.requestStatus == BorrowRequestStatus.APPROVED &&
            it.borrowingStatus != BorrowingStatus.RETURNED
    }
    val returnableBorrowings = borrowings.count {
        it.requestStatus == BorrowRequestStatus.APPROVED &&
            it.borrowingStatus == BorrowingStatus.BORROWED
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            PageHeader(
                title = "Beranda",
                subtitle = "Selamat datang, ${currentUser.name}. Pantau pinjaman dan aset yang tersedia.",
            )
        }
        item {
            MetricGrid(
                metrics = listOf(
                    DashboardMetric(
                        label = "Aset tersedia",
                        value = assets.sumOf { it.availableQuantity },
                        helper = "Bisa diajukan",
                    ),
                    DashboardMetric(
                        label = "Pinjaman saya",
                        value = activeBorrowings,
                        helper = "Sedang berjalan",
                    ),
                    DashboardMetric(
                        label = "Notifikasi",
                        value = notificationCount,
                        helper = "Perlu dibaca",
                    ),
                    DashboardMetric(
                        label = "Pengembalian",
                        value = returnableBorrowings,
                        helper = "Siap diajukan",
                    ),
                ),
            )
        }
        item {
            SectionCard(
                title = "Aktivitas untuk Anda",
                trailing = activityLabel,
            ) {
                DummyKelotraData.recentActivities.take(3).forEachIndexed { index, activity ->
                    ActivityRow(activity = activity)
                    if (index != 2) {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun MemberAssetBrowserScreen(
    assets: List<Asset> = DummyKelotraData.assets,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val availableAssets = assets.filter {
        it.availableQuantity > 0 && it.condition == AssetCondition.GOOD
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeader(
                title = "Jelajahi Aset",
                subtitle = "Temukan aset yang tersedia untuk diajukan peminjamannya.",
            )
        }
        item {
            SectionCard(
                title = "Ringkasan",
                trailing = "${availableAssets.size} tersedia",
            ) {
                InfoGrid(
                    items = listOf(
                        "Aset aktif" to assets.size.toString(),
                        "Kategori" to DummyKelotraData.categories.size.toString(),
                        "Lokasi utama" to "Gudang Fakultas",
                        "Mode pengajuan" to "Demo lokal",
                    ),
                )
            }
        }
        items(availableAssets, key = { it.id }) { asset ->
            AssetCard(asset = asset)
        }
    }
}

@Composable
fun MemberLoansScreen(
    currentUser: CurrentUser,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val myLoans = DummyKelotraData.loanRecords.filter { it.borrowerName == currentUser.name }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeader(
                title = "Peminjaman Saya",
                subtitle = "Status pengajuan dan pinjaman aset atas nama Anda.",
            )
        }
        if (myLoans.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Belum ada pinjaman aktif",
                    description = "Aset yang Anda ajukan atau pinjam akan tampil di sini.",
                )
            }
        } else {
            items(myLoans, key = { it.id }) { loan ->
                LoanCard(loan = loan)
            }
        }
    }
}

@Composable
fun MemberNotificationsScreen(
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
                title = "Notifikasi",
                subtitle = "Pemberitahuan peminjaman, pengembalian, dan pembaruan aset.",
            )
        }
        item {
            SectionCard(
                title = "Terbaru",
                trailing = "3 notifikasi",
            ) {
                DummyKelotraData.recentActivities.take(3).forEachIndexed { index, activity ->
                    ActivityRow(activity = activity)
                    if (index != 2) {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun MemberProfileScreen(
    currentUser: CurrentUser,
    onSwitchAccount: () -> Unit,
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
                title = "Profil",
                subtitle = "Informasi akun demo dan preferensi anggota.",
            )
        }
        item {
            SectionCard(title = "Akun") {
                InfoGrid(
                    items = listOf(
                        "Nama" to currentUser.name,
                        "Email" to currentUser.email,
                        "Unit" to currentUser.unit,
                        "Role" to currentUser.role.label,
                    ),
                )
            }
        }
        item {
            SwitchAccountCard(onSwitchAccount = onSwitchAccount)
        }
    }
}

@Composable
fun SwitchAccountCard(
    onSwitchAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onSwitchAccount),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = KelotraCard),
        border = BorderStroke(1.dp, KelotraBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Text(
            text = "Keluar",
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.titleSmall,
            color = KelotraGreen,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun EmptyStateCard(
    title: String,
    description: String,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = KelotraCard),
        border = BorderStroke(1.dp, KelotraBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Text(
            text = "$title\n$description",
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = KelotraText,
        )
    }
}

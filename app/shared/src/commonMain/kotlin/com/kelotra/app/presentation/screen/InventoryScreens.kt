package com.kelotra.app.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kelotra.app.data.DummyKelotraData
import com.kelotra.app.domain.model.AssetStatus
import com.kelotra.app.domain.model.CurrentUser
import com.kelotra.app.presentation.component.ActivityRow
import com.kelotra.app.presentation.component.AssetCard
import com.kelotra.app.presentation.component.CategorySummaryRow
import com.kelotra.app.presentation.component.InfoGrid
import com.kelotra.app.presentation.component.LoanCard
import com.kelotra.app.presentation.component.PageHeader
import com.kelotra.app.presentation.component.ReturnCard
import com.kelotra.app.presentation.component.SectionCard
import com.kelotra.app.presentation.theme.KelotraBorder
import com.kelotra.app.presentation.theme.KelotraCard
import com.kelotra.app.presentation.theme.KelotraGreen
import com.kelotra.app.presentation.theme.KelotraMuted
import com.kelotra.app.presentation.theme.KelotraText

@Composable
fun AssetsScreen(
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
                title = "Data Aset",
                subtitle = "Daftar aset organisasi beserta status, lokasi, dan penanggung jawab.",
            )
        }
        item {
            AssetListSummary()
        }
        items(DummyKelotraData.assets, key = { it.id }) { asset ->
            AssetCard(asset = asset)
        }
    }
}

@Composable
fun CategoriesScreen(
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
                title = "Kategori",
                subtitle = "Kelompokkan aset agar pelacakan dan pelaporan lebih rapi.",
            )
        }
        items(DummyKelotraData.categorySummaries, key = { it.category.id }) { summary ->
            CategoryCard(
                title = summary.category.name,
                description = summary.category.description,
            ) {
                CategorySummaryRow(
                    summary = summary,
                    totalAssets = DummyKelotraData.assets.size,
                )
            }
        }
    }
}

@Composable
fun LoansScreen(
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
                title = "Peminjaman",
                subtitle = "Pantau aset yang sedang dipakai oleh unit atau kepanitiaan.",
            )
        }
        items(DummyKelotraData.loanRecords, key = { it.id }) { loan ->
            LoanCard(loan = loan)
        }
    }
}

@Composable
fun ReturnsScreen(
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
                title = "Pengembalian",
                subtitle = "Catatan aset yang sudah kembali dan kondisi saat diterima.",
            )
        }
        items(DummyKelotraData.returnRecords, key = { it.id }) { record ->
            ReturnCard(record = record)
        }
    }
}

@Composable
fun HistoryScreen(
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
                title = "Riwayat",
                subtitle = "Jejak aktivitas aset untuk membantu audit dan koordinasi.",
            )
        }
        item {
            SectionCard(
                title = "Timeline aktivitas",
                trailing = "Demo lokal",
            ) {
                DummyKelotraData.recentActivities.forEachIndexed { index, activity ->
                    ActivityRow(activity = activity)
                    if (index != DummyKelotraData.recentActivities.lastIndex) {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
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
                title = "Pengaturan",
                subtitle = "Konfigurasi dasar untuk ruang kerja Kelotra.",
            )
        }
        item {
            SectionCard(title = "Profil organisasi") {
                InfoGrid(
                    items = listOf(
                        "Nama" to "Kelotra Demo Workspace",
                        "Jenis" to "Organisasi kampus",
                        "Admin aktif" to currentUser.name,
                        "Mode data" to "Dummy lokal",
                    ),
                )
            }
        }
        item {
            SectionCard(title = "Preferensi tampilan") {
                InfoGrid(
                    items = listOf(
                        "Tema" to "Material 3 terang",
                        "Navigasi mobile" to "Bottom navigation",
                        "Navigasi web" to "Sidebar",
                        "Warna utama" to "Hijau gelap dan teal",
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
private fun AssetListSummary() {
    SectionCard(
        title = "Ringkasan data",
        trailing = "${DummyKelotraData.assets.size} aset",
    ) {
        InfoGrid(
            items = listOf(
                "Kategori" to DummyKelotraData.categories.size.toString(),
                "Tersedia" to DummyKelotraData.assets.count { it.status == AssetStatus.AVAILABLE }.toString(),
                "Dipinjam" to DummyKelotraData.loanRecords.size.toString(),
                "Pengembalian" to DummyKelotraData.returnRecords.size.toString(),
            ),
        )
    }
}

@Composable
private fun CategoryCard(
    title: String,
    description: String,
    content: @Composable () -> Unit,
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
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = KelotraText,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = KelotraMuted,
                )
            }
            content()
        }
    }
}

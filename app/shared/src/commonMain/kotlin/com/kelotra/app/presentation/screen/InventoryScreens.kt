package com.kelotra.app.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kelotra.app.data.DummyKelotraData
import com.kelotra.app.domain.model.CurrentUser
import com.kelotra.app.presentation.component.ActivityRow
import com.kelotra.app.presentation.component.InfoGrid
import com.kelotra.app.presentation.component.LoanCard
import com.kelotra.app.presentation.component.PageHeader
import com.kelotra.app.presentation.component.ReturnCard
import com.kelotra.app.presentation.component.SectionCard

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
    onResetDemoData: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    var showResetDialog by remember { mutableStateOf(false) }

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
                        "Mode data" to "State lokal demo",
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
            SectionCard(title = "Data demo lokal") {
                Text("Reset akan menghapus data lokal browser dan memuat ulang dummy data awal.")
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = { showResetDialog = true }) {
                    Text("Reset Data Demo")
                }
            }
        }
        item {
            SwitchAccountCard(onSwitchAccount = onSwitchAccount)
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Data Demo") },
            text = {
                Text("Semua data demo lokal akan dihapus dan dikembalikan ke kondisi awal.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetDemoData()
                    },
                ) {
                    Text("Reset Data Demo")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Batal")
                }
            },
        )
    }
}

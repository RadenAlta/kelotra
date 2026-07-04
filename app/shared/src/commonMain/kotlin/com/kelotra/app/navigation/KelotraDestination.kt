package com.kelotra.app.navigation

enum class KelotraDestination(
    val title: String,
    val mobileLabel: String,
    val marker: String,
) {
    DASHBOARD("Dashboard", "Home", "D"),
    ASSETS("Data Aset", "Aset", "A"),
    CATEGORIES("Kategori", "Kategori", "K"),
    LOANS("Peminjaman", "Pinjam", "P"),
    RETURNS("Pengembalian", "Kembali", "G"),
    HISTORY("Riwayat", "Riwayat", "R"),
    SETTINGS("Pengaturan", "Atur", "S"),
}

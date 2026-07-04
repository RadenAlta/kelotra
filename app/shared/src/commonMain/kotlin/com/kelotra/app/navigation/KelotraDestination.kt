package com.kelotra.app.navigation

import com.kelotra.app.domain.model.UserRole

enum class KelotraDestination(
    val title: String,
    val mobileLabel: String,
    val marker: String,
    val role: UserRole,
) {
    ADMIN_DASHBOARD("Dashboard", "Home", "D", UserRole.ADMIN),
    ADMIN_ASSETS("Data Aset", "Aset", "A", UserRole.ADMIN),
    ADMIN_CATEGORIES("Kategori", "Kategori", "K", UserRole.ADMIN),
    ADMIN_LOANS("Peminjaman", "Pinjam", "P", UserRole.ADMIN),
    ADMIN_RETURNS("Pengembalian", "Kembali", "G", UserRole.ADMIN),
    ADMIN_HISTORY("Riwayat", "Riwayat", "R", UserRole.ADMIN),
    ADMIN_REPORTS("Laporan", "Laporan", "L", UserRole.ADMIN),
    ADMIN_USERS("Pengguna", "User", "U", UserRole.ADMIN),
    ADMIN_SETTINGS("Pengaturan", "Atur", "S", UserRole.ADMIN),

    MEMBER_HOME("Beranda", "Home", "B", UserRole.MEMBER),
    MEMBER_ASSETS("Jelajahi Aset", "Aset", "A", UserRole.MEMBER),
    MEMBER_LOANS("Peminjaman Saya", "Pinjam", "P", UserRole.MEMBER),
    MEMBER_NOTIFICATIONS("Notifikasi", "Notif", "N", UserRole.MEMBER),
    MEMBER_PROFILE("Profil", "Profil", "M", UserRole.MEMBER);

    companion object {
        fun entriesFor(role: UserRole): List<KelotraDestination> =
            entries.filter { it.role == role }

        fun startDestination(role: UserRole): KelotraDestination =
            entriesFor(role).first()
    }
}

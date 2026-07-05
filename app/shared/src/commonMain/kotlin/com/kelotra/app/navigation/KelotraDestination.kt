package com.kelotra.app.navigation

import com.kelotra.app.domain.model.UserRole

enum class KelotraDestination(
    val title: String,
    val mobileLabel: String,
    val icon: KelotraNavIcon,
    val role: UserRole,
) {
    ADMIN_DASHBOARD("Dashboard", "Home", KelotraNavIcon.DASHBOARD, UserRole.ADMIN),
    ADMIN_ASSETS("Data Aset", "Aset", KelotraNavIcon.INVENTORY, UserRole.ADMIN),
    ADMIN_CATEGORIES("Kategori", "Kategori", KelotraNavIcon.CATEGORY, UserRole.ADMIN),
    ADMIN_LOANS("Peminjaman", "Pinjam", KelotraNavIcon.ASSIGNMENT, UserRole.ADMIN),
    ADMIN_RETURNS("Pengembalian", "Kembali", KelotraNavIcon.RETURN, UserRole.ADMIN),
    ADMIN_HISTORY("Riwayat", "Riwayat", KelotraNavIcon.HISTORY, UserRole.ADMIN),
    ADMIN_REPORTS("Laporan", "Laporan", KelotraNavIcon.REPORT, UserRole.ADMIN),
    ADMIN_USERS("Pengguna", "User", KelotraNavIcon.USERS, UserRole.ADMIN),
    ADMIN_SETTINGS("Pengaturan", "Atur", KelotraNavIcon.SETTINGS, UserRole.ADMIN),

    MEMBER_HOME("Beranda", "Home", KelotraNavIcon.HOME, UserRole.MEMBER),
    MEMBER_ASSETS("Jelajahi Aset", "Aset", KelotraNavIcon.SEARCH, UserRole.MEMBER),
    MEMBER_LOANS("Peminjaman Saya", "Pinjam", KelotraNavIcon.ASSIGNMENT, UserRole.MEMBER),
    MEMBER_NOTIFICATIONS("Notifikasi", "Notif", KelotraNavIcon.NOTIFICATIONS, UserRole.MEMBER),
    MEMBER_PROFILE("Profil", "Profil", KelotraNavIcon.PROFILE, UserRole.MEMBER);

    companion object {
        fun entriesFor(role: UserRole): List<KelotraDestination> =
            entries.filter { it.role == role }

        fun startDestination(role: UserRole): KelotraDestination =
            entriesFor(role).first()
    }
}

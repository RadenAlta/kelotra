package com.kelotra.app.domain.model

enum class UserRole(val label: String) {
    ADMIN("Admin / Divisi Logistik"),
    MEMBER("Anggota / Peminjam"),
}

data class CurrentUser(
    val id: String,
    val name: String,
    val email: String,
    val unit: String,
    val role: UserRole,
)

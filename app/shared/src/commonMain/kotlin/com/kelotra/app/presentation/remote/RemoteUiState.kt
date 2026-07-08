package com.kelotra.app.presentation.remote

import com.kelotra.app.data.remote.network.ApiError
import com.kelotra.app.domain.model.UserRole
import com.kelotra.app.navigation.KelotraDestination

data class RemoteUserMessage(
    val title: String,
    val message: String,
    val sessionExpired: Boolean = false,
)

sealed class RemoteReadState<out T> {
    data object Loading : RemoteReadState<Nothing>()
    data class Content<T>(val data: T) : RemoteReadState<T>()
    data object Empty : RemoteReadState<Nothing>()
    data class Error(val error: ApiError) : RemoteReadState<Nothing>()
}

fun ApiError.toRemoteUserMessage(): RemoteUserMessage =
    when (this) {
        is ApiError.InvalidCredentials -> RemoteUserMessage(
            title = "Login gagal",
            message = "Email atau kata sandi tidak valid.",
        )
        is ApiError.NetworkUnavailable -> RemoteUserMessage(
            title = "Server tidak dapat dijangkau",
            message = "Server tidak dapat dijangkau.",
        )
        is ApiError.Timeout -> RemoteUserMessage(
            title = "Koneksi terlalu lama",
            message = "Koneksi terlalu lama.",
        )
        is ApiError.ServerError -> RemoteUserMessage(
            title = "Terjadi kesalahan server",
            message = "Terjadi kesalahan server.",
        )
        is ApiError.Forbidden -> RemoteUserMessage(
            title = "Akses tidak diizinkan",
            message = "Akses tidak diizinkan.",
        )
        is ApiError.Validation -> RemoteUserMessage(
            title = "Data tidak valid",
            message = "Data tidak valid. Periksa kembali isian Anda.",
        )
        is ApiError.TokenInvalid,
        is ApiError.TokenExpired,
        is ApiError.UserInactive,
        is ApiError.Unauthorized,
        -> RemoteUserMessage(
            title = "Sesi Berakhir",
            message = "Silakan masuk kembali untuk melanjutkan.",
            sessionExpired = true,
        )
        is ApiError.NotFound -> RemoteUserMessage(
            title = "Data tidak ditemukan",
            message = "Data tidak ditemukan.",
        )
        is ApiError.Conflict,
        -> RemoteUserMessage(
            title = "Data konflik",
            message = "Data tidak dapat diproses karena konflik.",
        )
        is ApiError.ActiveBorrowingExists -> RemoteUserMessage(
            title = "Peminjaman Aktif",
            message = "Anda masih memiliki pengajuan atau peminjaman aktif untuk aset ini.",
        )
        is ApiError.ActiveReturnExists -> RemoteUserMessage(
            title = "Pengembalian Sudah Ada",
            message = "Pengajuan pengembalian untuk peminjaman ini sudah ada.",
        )
        is ApiError.InsufficientStock -> RemoteUserMessage(
            title = "Stok tidak cukup",
            message = "Stok aset tidak mencukupi.",
        )
        is ApiError.SerializationFailure -> RemoteUserMessage(
            title = "Response tidak valid",
            message = "Response server tidak dapat dibaca.",
        )
        is ApiError.Unknown -> RemoteUserMessage(
            title = "Request gagal",
            message = errorMessageOrDefault("Terjadi kesalahan yang belum dikenali."),
        )
    }

fun serverStartDestinationFor(role: UserRole): KelotraDestination =
    KelotraDestination.startDestination(role)

private fun ApiError.errorMessageOrDefault(default: String): String =
    message.takeIf { it.isNotBlank() } ?: default

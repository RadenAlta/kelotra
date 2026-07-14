# Screenshot Assets Kelotra

Folder ini disiapkan untuk menyimpan screenshot publik Kelotra yang akan dipakai di GitHub, LinkedIn, portfolio pribadi, atau bahan presentasi.

Jangan menambahkan gambar placeholder palsu. Jika screenshot belum diambil, statusnya tetap ditulis `Belum tersedia`.

## Status Pengambilan

- Tanggal pengambilan Web: 14 Juli 2026.
- Browser: Codex In-app Browser pada Web/Wasm `http://localhost:8080/`.
- Viewport Web: 1280 x 900.
- Backend: Ktor Server API lokal `http://127.0.0.1:8091` dengan PostgreSQL Docker lokal.
- Android: belum tersedia karena tidak ada emulator/device aktif saat pengecekan `adb`.

## Catatan Phase 2D-9

- Screenshot tambahan Local Demo, workflow Admin, workflow Member, dan session ended sudah diambil pada Web/Wasm.
- Screenshot `21-error-session-ended.png` dipicu dengan session development berdurasi pendek agar popup muncul secara natural tanpa mengubah kode atau storage browser secara manual.
- Screenshot Android `22` sampai `26` tetap `Belum tersedia` karena `adb devices` tidak menemukan emulator/device aktif.

## Catatan Keamanan

- Jangan tampilkan JWT token, `.env`, password yang sedang diketik, connection string, database password, atau secret apa pun.
- Kredensial demo boleh disebut di dokumentasi, tetapi jangan tampilkan proses mengetik password di screenshot.
- Hindari screenshot terminal/log yang memuat header `Authorization`, token, atau konfigurasi environment sensitif.
- Gunakan data development/demo yang rapi dan tidak berasal dari data organisasi nyata.

## Daftar Screenshot

| File | Deskripsi | Status |
|---|---|---|
| `01-mode-chooser.png` | Pilihan Local Demo dan Server API | Tersedia |
| `02-local-role-selector.png` | Role selector Local Demo | Tersedia |
| `03-local-admin-dashboard.png` | Dashboard Admin Local Demo | Tersedia |
| `04-local-reset-demo.png` | Dialog reset data demo lokal | Tersedia |
| `05-server-login.png` | Login Server API | Tersedia |
| `05b-invalid-login-popup.png` | Popup login gagal | Belum tersedia |
| `06-admin-dashboard.png` | Dashboard Admin Server API | Tersedia |
| `07-admin-categories.png` | Halaman kategori Admin | Tersedia |
| `08-admin-assets.png` | Halaman data aset Admin | Tersedia |
| `09-admin-asset-form.png` | Form tambah/edit aset | Tersedia |
| `10-admin-borrowing-pending.png` | Pengajuan peminjaman pending | Tersedia |
| `11-admin-return-verification.png` | Verifikasi pengembalian Admin | Tersedia |
| `12-admin-inventory-report.png` | Laporan inventory | Tersedia |
| `13-member-home.png` | Beranda Member | Tersedia |
| `14-member-browse-assets.png` | Jelajahi aset Member | Tersedia |
| `15-member-borrowing-form-date-picker.png` | Form peminjaman dengan date picker | Tersedia |
| `16-member-duplicate-borrowing-popup.png` | Popup duplicate borrowing | Tersedia |
| `17-member-my-borrowings.png` | Peminjaman Saya | Tersedia |
| `18-member-return-request-date-picker.png` | Form pengembalian dengan date picker | Tersedia |
| `19-member-notifications.png` | Notifikasi Member | Tersedia |
| `20-error-server-unreachable.png` | State backend tidak terjangkau | Tersedia |
| `21-error-session-ended.png` | State sesi berakhir | Tersedia |
| `22-android-member-login.png` | Login Member Android | Belum tersedia |
| `23-android-member-home.png` | Beranda Member Android | Belum tersedia |
| `24-android-browse-assets.png` | Jelajahi aset Android | Belum tersedia |
| `25-android-my-borrowings.png` | Peminjaman Saya Android | Belum tersedia |
| `26-android-local-admin-dashboard.png` | Local Demo Admin Android | Belum tersedia |

Panduan pengambilan lengkap ada di [../SCREENSHOT_GUIDE.md](../SCREENSHOT_GUIDE.md).

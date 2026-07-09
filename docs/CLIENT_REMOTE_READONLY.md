# Client Remote Read-Only Kelotra

Dokumen ini menjelaskan Client Phase 2C-4: Login UI dan integrasi Server API read-only.

Update: Client Phase 2C-5 sudah mengaktifkan mutation remote untuk workflow utama. Detail mutation ada di `docs/CLIENT_REMOTE_MUTATIONS.md`.

Update Phase 2D-1: state Loading, Empty, Content, Error, Retry, session expiry, dan role routing diaudit kembali. Screen CRUD Admin mempertahankan aksi tambah saat data server kosong agar instalasi baru tetap dapat di-bootstrap dari UI.

## Tujuan

Phase ini menambahkan pilihan mode aplikasi:

- **Local Demo**: alur lama tetap memakai role selector, `InMemoryInventoryRepository`, dan local persistence demo.
- **Server API**: user masuk dengan email/password ke backend, session JWT disimpan di `ApiSessionStorage`, lalu UI membaca data dari endpoint backend secara read-only.

Pada Phase 2C-4, tidak ada mutation client yang diarahkan ke API. Setelah Phase 2C-5, CRUD aset/kategori, approval, reject, pengajuan peminjaman, pengembalian, verifikasi, dan mark notification read sudah diarahkan ke backend pada Server API mode.

## Cara Menggunakan

Saat aplikasi dibuka, pilih salah satu mode:

1. **Local Demo**
   - Tidak membutuhkan backend.
   - Memakai role selector lama: Admin atau Anggota.
   - Data tersimpan di browser/perangkat yang sama sesuai local persistence demo.

2. **Server API**
   - Membutuhkan backend Kelotra hidup.
   - Menampilkan login API.
   - Role dan user diambil dari backend melalui `/api/v1/auth/me`.
   - Menu Admin dan Anggota tetap dipisahkan berdasarkan role backend.

Kredensial development dari seed backend:

| Role | Email | Password |
|---|---|---|
| Admin | `admin@kelotra.local` | `Kelotra123!` |
| Member | `nadia@kelotra.local` | `Kelotra123!` |

Password tidak disimpan di client. Token server disimpan di `ApiSessionStorage`.

## Base URL

Base URL tidak di-hardcode pada screen. Semua request memakai `ApiConfig`.

Default development:

| Target | Base URL |
|---|---|
| Web/Desktop | `http://127.0.0.1:8091` |
| Android emulator | `http://10.0.2.2:8091` |
| iOS simulator | `http://127.0.0.1:8091` |

Android device fisik harus memakai IP LAN laptop, misalnya:

```text
http://192.168.x.x:8091
```

## Session Restore dan Logout

Saat memilih Server API:

1. Client membaca session dari `ApiSessionStorage`.
2. Jika tidak ada session, user diarahkan ke login API.
3. Jika ada session, client memanggil `/api/v1/auth/me`.
4. Jika sukses, user diarahkan berdasarkan role backend.
5. Jika token invalid, expired, atau user inactive, session API dihapus dan popup **Sesi Berakhir** ditampilkan.

Logout Server API hanya menghapus `ApiSessionStorage`. Logout ini tidak menghapus data Local Demo dan tidak menjalankan reset demo.

Logout Local Demo tetap hanya menghapus role demo lokal dan tidak menyentuh session API.

## Layar Read-Only Server API

Admin:

- Dashboard: `/api/v1/reports/dashboard`
- Data Aset: `/api/v1/assets`
- Kategori: `/api/v1/categories`
- Peminjaman: `/api/v1/borrowings`
- Pengembalian: memakai data borrowing yang memiliki return request
- Riwayat: aktivitas terbaru dari dashboard report
- Laporan: `/api/v1/reports/inventory`
- Pengguna: placeholder read-only
- Pengaturan: profil session dan logout Server API

Member:

- Beranda: aset, peminjaman saya, dan notifikasi dari Server API
- Jelajahi Aset: `/api/v1/assets`
- Peminjaman Saya: `/api/v1/borrowings/me`
- Notifikasi: `/api/v1/notifications`
- Profil: profil session dan logout Server API

Catatan historis Phase 2C-4: tombol mutation belum memodifikasi data server. Pada Phase 2C-5, tombol mutation workflow utama sudah memanggil endpoint backend.

## State UI Remote

Setiap layar remote memakai state:

- Loading
- Empty
- Content
- Error
- Retry
- Session expired

Error login dan request dipetakan ke popup Indonesia:

- invalid credentials: "Login gagal"
- network unavailable: "Server tidak dapat dijangkau"
- timeout: "Koneksi terlalu lama"
- server error: "Terjadi kesalahan server"
- token invalid/expired/user inactive: "Sesi Berakhir"

## Batasan Phase Ini

- Backend mutation workflow utama sudah aktif sejak Phase 2C-5.
- Tidak ada offline cache untuk data server.
- Tidak ada polling atau WebSocket.
- Data Server API tidak disimpan ke localStorage demo.
- Local Demo tetap menjadi flow terpisah yang masih bisa berjalan tanpa server.

## Verifikasi

Perintah utama:

```powershell
.\gradlew.bat :app:shared:jvmTest --console=plain --stacktrace
.\gradlew.bat :app:androidApp:assembleDebug --console=plain --stacktrace
.\gradlew.bat :app:webApp:wasmJsBrowserDevelopmentExecutable --console=plain --stacktrace
.\gradlew.bat :server:build --console=plain --stacktrace
```

Manual Web:

```powershell
.\gradlew.bat :server:run
.\gradlew.bat :app:webApp:wasmJsBrowserDevelopmentRun
```

Manual Android emulator:

```powershell
.\gradlew.bat :app:androidApp:assembleDebug
```

Pastikan backend berjalan di port `8091` sebelum memilih Server API.

## Urutan Aman Phase Berikutnya

1. Tambahkan provider konfigurasi base URL yang bisa diubah dari UI developer/settings.
2. Tambahkan refresh manual per layar bila diperlukan tanpa polling.
3. Tambahkan mutation remote satu alur kecil lebih dulu, misalnya submit borrowing Member.
4. Tambahkan optimistic update hanya setelah server mutation stabil.
5. Tambahkan sync/error audit agar Local Demo dan Server API tetap tidak tercampur.

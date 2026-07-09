# Manual Test Plan Kelotra

Dokumen ini adalah checklist manual Phase 2D-1. Isi hasil dengan `PASS`, `FAIL`, atau `BLOCKED`. Jangan menandai `PASS` tanpa menjalankan langkahnya.

## Prasyarat

- JDK, Android SDK, dan Docker Desktop tersedia.
- Buat `.env` lokal dari `.env.example`; jangan commit `.env`.
- Isi password PostgreSQL dan `JWT_SECRET` lokal minimal 32 karakter.
- Pastikan port `5432`, `8091`, dan port Web development tersedia.

## Menjalankan Backend Lokal

```powershell
Copy-Item .env.example .env
# Edit .env dan isi secret/password lokal.

Get-Content .env |
  Where-Object { $_ -match '^[A-Za-z_][A-Za-z0-9_]*=' } |
  ForEach-Object {
      $name, $value = $_ -split '=', 2
      Set-Item -Path "Env:$name" -Value $value
  }

$env:APP_ENV="development"
$env:SERVER_PORT="8091"
$env:POSTGRES_HOST="127.0.0.1"
$env:POSTGRES_PORT="5432"
$env:CORS_ALLOWED_ORIGINS="http://localhost:8080,http://127.0.0.1:8080,http://localhost:8081,http://127.0.0.1:8081"

docker compose up -d postgres
docker compose ps
.\gradlew.bat :server:run --console=plain
```

Verifikasi dari terminal lain:

```powershell
Invoke-RestMethod http://127.0.0.1:8091/health
Invoke-RestMethod http://127.0.0.1:8091/health/db
```

## Menjalankan Web

```powershell
.\gradlew.bat :app:webApp:wasmJsBrowserDevelopmentRun --console=plain
```

Buka URL yang dicetak Gradle. Server API Web memakai `http://127.0.0.1:8091`.

## Menjalankan Android Emulator

Backend harus bind ke `0.0.0.0`. Android emulator memakai API URL `http://10.0.2.2:8091`.

```powershell
.\gradlew.bat :app:androidApp:assembleDebug --console=plain --stacktrace
```

Jalankan aplikasi dari Android Studio atau install APK debug. Tandai `PASS` hanya jika benar-benar dijalankan pada emulator/device.

## Kredensial Development

| Role | Email | Password |
|---|---|---|
| Admin | `admin@kelotra.local` | `Kelotra123!` |
| Member | `nadia@kelotra.local` | `Kelotra123!` |
| Member kedua | `raka@kelotra.local` | `Kelotra123!` |

Kredensial ini hanya untuk seed development lokal.

## Checklist Local Demo

| ID | Skenario | Hasil | Catatan / Screenshot |
|---|---|---|---|
| LD-01 | Dapat dibuka saat backend mati |  |  |
| LD-02 | Role selector Admin dan Anggota tersedia |  |  |
| LD-03 | CRUD aset/kategori memakai data lokal |  |  |
| LD-04 | Workflow pinjam sampai verify berjalan lokal |  |  |
| LD-05 | Refresh browser memulihkan snapshot demo |  |  |
| LD-06 | Logout demo tidak menghapus session Server API |  |  |
| LD-07 | Reset memulihkan dummy data dan mempertahankan role aktif |  |  |
| LD-08 | Reset tidak mengubah data PostgreSQL |  |  |

## Checklist Server API Admin

| ID | Skenario | Hasil | Catatan / Screenshot |
|---|---|---|---|
| AD-01 | Login Admin memakai akun backend |  |  |
| AD-02 | Menu berasal dari role `/auth/me`; menu Member tidak terlihat |  |  |
| AD-03 | Kategori pertama dapat dibuat saat daftar kosong |  |  |
| AD-04 | Kategori dapat dibuat, diedit, dan dihapus |  |  |
| AD-05 | Aset pertama dapat dibuat saat daftar aset kosong |  |  |
| AD-06 | Aset dapat dibuat, diedit, dan dihapus |  |  |
| AD-07 | Pengajuan pending dapat disetujui atau ditolak |  |  |
| AD-08 | Alasan penolakan wajib diisi |  |  |
| AD-09 | Verify return `GOOD` memperbarui stok |  |  |
| AD-10 | Verify return `DAMAGED` memperbarui kondisi |  |  |
| AD-11 | Verify return `LOST` memperbarui jumlah/kondisi |  |  |
| AD-12 | Dashboard/aset/kategori/laporan membaca data terbaru saat dibuka ulang |  |  |
| AD-13 | Logout hanya menghapus session API |  |  |

## Checklist Server API Member

| ID | Skenario | Hasil | Catatan / Screenshot |
|---|---|---|---|
| MB-01 | Login Member memakai akun backend |  |  |
| MB-02 | Menu dan aksi Admin tidak terlihat |  |  |
| MB-03 | Aset tersedia dapat dicari dan dilihat |  |  |
| MB-04 | Error kontak/kegiatan/jumlah muncul di field terkait |  |  |
| MB-05 | Borrowing baru tampil di Peminjaman Saya |  |  |
| MB-06 | Status APPROVED/BORROWED tampil setelah approval |  |  |
| MB-07 | Return request tampil menunggu verifikasi |  |  |
| MB-08 | Notifikasi dapat ditandai dibaca dan daftar refresh |  |  |
| MB-09 | Logout hanya menghapus session API |  |  |

## Full Workflow Borrowing-Return

1. Admin login, buat/edit kategori, lalu buat/edit aset dengan stok terukur.
2. Catat `availableQuantity`, lalu logout.
3. Member login dan ajukan borrowing.
4. Ajukan borrowing kedua untuk aset sama; harapkan popup active borrowing.
5. Admin login, approve, lalu cek stok berkurang.
6. Member login, cek status `BORROWED`, lalu ajukan pengembalian.
7. Admin login, verify dengan `GOOD`, lalu cek stok bertambah.
8. Buka Dashboard dan Laporan untuk membaca data terbaru.
9. Buka Notifikasi user terkait dan tandai satu notifikasi dibaca.

| ID | Hasil | Catatan / Screenshot |
|---|---|---|
| WF-01 Admin category/asset |  |  |
| WF-02 Member borrowing |  |  |
| WF-03 Duplicate borrowing error |  |  |
| WF-04 Admin approve dan stok turun |  |  |
| WF-05 Member return request |  |  |
| WF-06 Admin verify GOOD dan stok naik |  |  |
| WF-07 Dashboard/report terbaru |  |  |
| WF-08 Notification read |  |  |

## Date Picker

| ID | Skenario | Expected | Hasil |
|---|---|---|---|
| DT-01 | Placeholder field | `dd-MM-yyyy` |  |
| DT-02 | Ketik `09-07-2026` | Valid |  |
| DT-03 | Ketik `2026-07-09` | Pesan format `dd-MM-yyyy` |  |
| DT-04 | Ketik `31-02-2026` | `Tanggal tidak valid.` |  |
| DT-05 | Due date sebelum borrow date | Ditolak |  |
| DT-06 | Ganti bulan dan pilih tanggal di kalender | Field terisi `dd-MM-yyyy` |  |
| DT-07 | Submit borrowing/return | Backend menerima ISO `yyyy-MM-dd` |  |
| DT-08 | List/detail borrowing | Tampil `dd-MM-yyyy` |  |

## Error Scenarios

| ID | Skenario | Expected | Hasil |
|---|---|---|---|
| ER-01 | Duplicate borrowing | Pesan active borrowing Indonesia |  |
| ER-02 | Quantity melebihi stok | Pesan stok tidak mencukupi |  |
| ER-03 | Tanggal invalid | Submit diblokir |  |
| ER-04 | Due date sebelum borrow date | Submit diblokir |  |
| ER-05 | Member memanggil aksi Admin | `Akses tidak diizinkan.` |  |
| ER-06 | Backend mati lalu Retry | `Server tidak dapat dijangkau.` |  |
| ER-07 | Token expired/invalid | Session dihapus dan kembali ke Login API |  |
| ER-08 | Data sudah dihapus user lain | `Data tidak ditemukan.` |  |
| ER-09 | Conflict umum | Pesan konflik Indonesia |  |

## Catatan Eksekusi

| Tanggal | Platform | Tester | Build/Commit | Ringkasan |
|---|---|---|---|---|
|  |  |  |  |  |

Untuk setiap `FAIL`, catat langkah reproduksi, hasil aktual, hasil expected, dan screenshot bila membantu. Android/iOS tidak boleh ditandai teruji hanya berdasarkan build.

## Eksekusi Phase 2D-1 - 9 Juli 2026

Yang benar-benar dijalankan:

| Area | Hasil | Catatan |
|---|---|---|
| PostgreSQL Docker | PASS | Container `kelotra-postgres` aktif |
| `GET /health` | PASS | Service `kelotra-server` berstatus `ok` |
| `GET /health/db` | PASS | Database `connected` |
| Login Admin dan Member | PASS | Role response `ADMIN` dan `MEMBER` |
| Create/update kategori dan aset | PASS | Data uji unik berhasil dibuat dan diubah |
| Member membaca aset | PASS | Aset uji terlihat melalui endpoint Member |
| Create borrowing | PASS | Status awal `PENDING` |
| Duplicate borrowing | PASS | Error `ACTIVE_BORROWING_EXISTS` |
| Approve borrowing | PASS | Status `APPROVED/BORROWED`, stok `5` menjadi `3` |
| Return request | PASS | Status `RETURN_REQUESTED` |
| Verify return `GOOD` | PASS | Status `RETURNED`, stok kembali `3` menjadi `5` |
| Dashboard dan inventory report | PASS | Response terbaru berhasil dibaca |
| Mark notification read | PASS | Response `read=true` |
| Member memanggil aksi Admin | PASS | Ditolak dengan `FORBIDDEN` |
| Cleanup aset/kategori uji | PASS | Keduanya berhasil di-soft-delete |

Catatan: workflow di atas dijalankan langsung melalui API lokal, bukan melalui klik UI Web.

Yang belum berhasil dijalankan:

| Area | Hasil | Catatan |
|---|---|---|
| Manual UI Web | BLOCKED | Aplikasi HTTP aktif, tetapi kontrol browser pengujian habis waktu saat Compose/Wasm dimuat |
| Manual Local Demo di browser | NOT RUN | Tidak diklaim berhasil |
| Manual Android emulator/device | NOT RUN | Hanya build APK yang diverifikasi |
| Manual iOS | NOT RUN | Membutuhkan macOS/Xcode |
| Backend mati melalui UI | NOT RUN | Mapping network telah dicakup test otomatis, belum diuji melalui UI |
| Session expired melalui UI | NOT RUN | Pembersihan session dicakup test otomatis, belum diuji melalui UI |
| Verify `DAMAGED`/`LOST` melalui UI | NOT RUN | Payload ketiga kondisi dicakup MockEngine; belum diuji melalui klik UI |

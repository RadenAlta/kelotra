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

## Eksekusi Phase 2D-2 - 10-11 Juli 2026

Phase 2D-2 berfokus pada manual UI regression dan stabilisasi loading Web. Pengujian dilakukan melalui browser lokal untuk Web/Wasm dan fallback Web JS. Karena Compose Multiplatform Web merender UI melalui surface Compose, hasil manual lebih banyak diverifikasi lewat screenshot dan interaksi visual daripada inspeksi DOM.

### Loading Web dan Fallback JS

| Area | Hasil | Catatan |
|---|---|---|
| Web/Wasm development | PASS | Mode chooser Kelotra tampil di `http://127.0.0.1:8080` |
| Web/JS fallback build | PASS | `:app:webApp:jsBrowserDevelopmentExecutable` berhasil setelah `kotlin-js-store/yarn.lock` diperbarui |
| Web/JS fallback run | PASS | Fallback JS tampil pada port development berikutnya, termasuk `8081` dan `8082` saat port sebelumnya dipakai |
| Webpack warning | PASS WITH WARNING | Warning `Critical dependency: the request of a dependency is an expression` tidak memblokir UI |
| CORS port fallback `8082` | OBSERVED | Server API dari `8082` menampilkan popup "Server tidak dapat dijangkau" karena origin belum masuk `CORS_ALLOWED_ORIGINS` |

### Local Demo UI

| ID | Hasil | Catatan |
|---|---|---|
| LD-01 | PASS | Local Demo dapat dibuka dari mode chooser |
| LD-02 | PASS | Role selector Admin dan Anggota tersedia |
| LD-03 | PASS | Admin dapat membuka Dashboard dan Data Aset lokal |
| LD-07 | PASS | Reset demo memunculkan dialog konfirmasi dan mempertahankan role aktif |
| LD-09 | PASS | Setelah logout Local Demo, tombol "Kembali ke pilihan mode" tersedia sehingga user tidak terjebak di role selector |
| LD-04 | PARTIAL | Workflow lokal tidak diklik penuh dari pinjam sampai verify pada fase ini |
| LD-05 | NOT RUN | Refresh browser untuk snapshot demo belum diuji ulang penuh |
| LD-08 | NOT RUN | Isolasi reset terhadap PostgreSQL sudah dicakup test sebelumnya, belum diuji manual ulang |

### Server API Admin UI

| ID | Hasil | Catatan |
|---|---|---|
| AD-01 | PASS | Login Admin berhasil setelah session API bersih |
| AD-02 | PASS | Sidebar Admin tampil, menu Member tidak terlihat |
| AD-04 | PASS | Kategori uji `UI Regression 2D2 1007B` berhasil dibuat dan diedit |
| AD-06 | PASS | Aset uji `Aset UI Regression 2D2 1007B` berhasil dibuat dan diedit |
| AD-07 | PARTIAL | Daftar Peminjaman terlihat, tetapi approve/reject tidak selesai diklik pada fase ini |
| AD-09 | PARTIAL | Halaman Pengembalian tersedia dari navigation, tetapi verify return tidak selesai diklik pada fase ini |
| AD-12 | PASS | Dashboard dan Laporan membaca data backend terbaru |
| AD-14 | NOT AVAILABLE | Tidak ada menu Notifikasi untuk Admin pada navigation saat ini |

### Server API Member UI

| ID | Hasil | Catatan |
|---|---|---|
| MB-01 | PASS | Login Member berhasil |
| MB-02 | PASS | Menu dan aksi Admin tidak terlihat |
| MB-03 | PASS | Jelajahi Aset menampilkan data backend dan tombol Ajukan Peminjaman |
| MB-05 | PASS | Borrowing baru berhasil dibuat dan tampil di Peminjaman Saya |
| ER-01 | PASS | Duplicate borrowing menampilkan popup active borrowing berbahasa Indonesia |
| MB-08 | PASS | Notifikasi pengajuan tampil pada halaman Notifikasi |
| MB-06 | PARTIAL | Status pending terlihat, tetapi status setelah approval belum diverifikasi manual di UI pada fase ini |
| MB-07 | NOT RUN | Return request belum diklik manual pada fase ini |

### Date Picker dan Format Tanggal

| ID | Hasil | Catatan |
|---|---|---|
| DT-01 | PASS | Field kosong menampilkan placeholder `dd-MM-yyyy` |
| DT-03 | PASS | Input `2026-07-09` ditolak dengan pesan format `dd-MM-yyyy` |
| DT-04 | PASS | Input `31-02-2026` ditolak dengan pesan "Tanggal tidak valid." |
| DT-05 | PASS | Due date sebelum tanggal pinjam ditolak |
| DT-06 | PARTIAL | Dialog kalender terbuka dengan bulan, tahun, grid tanggal, Batal, dan Pilih; pemilihan tanggal dari grid belum diverifikasi ulang sampai submit |
| DT-07 | PARTIAL | Borrowing create memakai ISO di DTO dari test otomatis; return request belum diuji manual ulang |
| DT-08 | PASS | List/detail peminjaman utama menampilkan tanggal `dd-MM-yyyy` |

### Error dan Session

| ID | Hasil | Catatan |
|---|---|---|
| ER-06 | PARTIAL | CORS/port mismatch menampilkan "Server tidak dapat dijangkau"; skenario backend dimatikan lalu Retry belum dijalankan lengkap |
| ER-07 | PASS | Session API lama yang invalid menampilkan "Sesi Berakhir" dan kembali ke Login API |
| LG-01 | PASS | Logout Local Demo tidak menghapus session API |
| LG-02 | PASS | Logout Server API hanya menghapus session API |

### Platform Belum Diuji Manual

| Area | Hasil | Catatan |
|---|---|---|
| Android emulator/device | NOT RUN | Build APK diverifikasi, tetapi aplikasi belum dijalankan manual pada emulator/device |
| iOS | NOT RUN | Tidak diverifikasi di Windows |

Data uji yang mungkin tertinggal di PostgreSQL lokal: kategori `UI Regression 2D2 1007B`, aset `Aset UI Regression 2D2 1007B`, dan satu borrowing pending dari user Member. Data ini aman sebagai seed regression lokal, tetapi dapat dihapus manual oleh Admin bila tidak dibutuhkan.

## Eksekusi Phase 2D-3 - 11-13 Juli 2026

Phase 2D-3 berfokus pada final interactive workflow, backend down + retry, session invalid, dan smoke test Android emulator. Baseline awal bersih pada commit/tag `v0.7.1-web-regression`; baseline `:app:shared:jvmTest` berhasil sebelum perubahan.

Lingkungan:

| Area | Nilai |
|---|---|
| Browser manual | Codex in-app browser dengan screenshot/klik visual Compose |
| Web utama | Web/Wasm development |
| Port Web | `http://localhost:8080` / `http://127.0.0.1:8080` |
| Backend | Ktor `:server:run` pada port `8091` |
| CORS | `8080`, `8081`, dan `8082` untuk `localhost` dan `127.0.0.1` |
| Database | PostgreSQL Docker lokal |
| Android | AVD `Medium_Phone`, serial `emulator-5554` |
| iOS | NOT RUN, environment Windows |

### Web Local Demo

| Area | Hasil | Catatan |
|---|---|---|
| Mode chooser | PASS | Kelotra menampilkan pilihan Local Demo dan Server API |
| Local Demo Admin | PASS | Role Admin lokal dapat masuk ke Dashboard |
| Reset demo | PASS | Dialog konfirmasi reset tampil dan sukses |
| Logout Local Demo | PASS | Logout kembali ke role selector, lalu tombol kembali ke pilihan mode bekerja |
| Isolasi Server API | PASS | Local Demo tidak menyentuh session Server API |

### Web Server API Full Workflow

| Area | Hasil | Catatan |
|---|---|---|
| Admin bootstrap | PASS | Admin login, membuat kategori `Kategori UI 2D3-1330`, dan aset `Aset UI 2D3-1330` stok 5 |
| Member borrowing | PASS | Member login, melihat aset, membuat peminjaman quantity 2 dengan tanggal `dd-MM-yyyy`, dan duplicate borrowing memunculkan popup active borrowing |
| Admin approve | PASS | Pengajuan ditemukan, disetujui, status menjadi dipinjam, stok turun dari 5 ke 3 |
| Dashboard/laporan setelah approve | PASS | Ringkasan dan aktivitas backend refresh |
| Member return request | PASS | Peminjaman Saya menampilkan status dipinjam, date picker return memilih tanggal `12-07-2026`, submit return request sukses |
| Admin verify GOOD | PASS | Pengembalian tampil setelah bug fix, verify GOOD sukses, stok naik dari 3 ke 5 |
| Dashboard/laporan setelah return | PASS | Aktivitas `RETURN VERIFIED` tampil dan ringkasan stok refresh |
| Notifikasi read | PASS | Member melihat "Pengembalian berhasil dikonfirmasi" dan tombol Tandai Dibaca sukses |
| Cleanup | PARTIAL | Data uji `Kategori UI 2D3-1330` dan `Aset UI 2D3-1330` dibiarkan sebagai data regression lokal karena sudah terkait riwayat borrowing |

### Error, Retry, dan Session

| Area | Hasil | Catatan |
|---|---|---|
| Backend mati dengan session aktif | PASS | Layar Jelajahi Aset menampilkan "Server tidak dapat dijangkau" dan tombol "Coba lagi" |
| Retry setelah backend hidup | PASS | Setelah server hidup kembali, tombol "Coba lagi" memuat daftar aset tanpa menghapus session |
| Session/token invalid | PASS | Session Server API invalid menampilkan popup "Sesi Berakhir" dan kembali ke Login API |
| Local Demo setelah error Server API | PASS | Local Demo tetap tersedia |

### Return Condition Variation

| Kondisi | Hasil | Catatan |
|---|---|---|
| GOOD | PASS | Diuji lewat klik UI Web, stok tersedia bertambah kembali |
| DAMAGED | PARTIAL | Dicakup test/API sebelumnya; tidak diklik manual pada Phase 2D-3 |
| LOST | PARTIAL | Dicakup test/API sebelumnya; tidak diklik manual pada Phase 2D-3 |

### Android Emulator

| Area | Hasil | Catatan |
|---|---|---|
| AVD boot | PASS | `Medium_Phone` boot sebagai `emulator-5554` |
| Install APK | PASS | `:app:androidApp:installDebug` berhasil |
| Launch app | PASS | Mode chooser tampil |
| Server API login Member | PASS | Setelah fix manifest Android, login Nadia berhasil melalui `http://10.0.2.2:8091` |
| Daftar aset | PASS | Tab Aset/Jelajahi Aset memuat aset backend dan tombol Ajukan Peminjaman |
| Peminjaman Saya | PASS | Tab Pinjam memuat data peminjaman backend |
| Logout Server API | PASS | Dialog logout tampil dan kembali ke mode chooser |
| Local Demo | PASS | Local Demo Admin membuka Dashboard lokal |
| Ajukan borrowing Android | PARTIAL | Form terbuka, tetapi input otomatis emulator menggeser field; form dibatalkan agar tidak mengirim data buruk |

### Bug yang Ditemukan dan Diperbaiki

| Bug | Fix |
|---|---|
| Layar Pengembalian Admin Web kosong walaupun borrowing sudah `RETURN_REQUESTED` | Filter list di `RemoteAdminReturnMutationScreen` sekarang memakai `canAdminVerifyReturn()` dan tidak mewajibkan `returnRequest != null` |
| Android Server API gagal menjangkau HTTP dev backend | Manifest Android menambahkan `INTERNET` dan `usesCleartextTraffic=true` untuk local HTTP dev server |

### Status Platform

| Platform | Hasil | Catatan |
|---|---|---|
| Web/Wasm | PASS | Full approve-return workflow selesai lewat klik UI |
| Web/JS fallback | BUILD ONLY | Build final dijalankan, manual interactive utama memakai Wasm |
| Android emulator | PASS/PARTIAL | Login/read/navigation/logout/local demo PASS; create borrowing Android PARTIAL |
| iOS | NOT RUN | Membutuhkan macOS/Xcode |

## Dokumen Portfolio Phase 2D-4

Dokumen pendukung portfolio:

- [README root](../README.md) untuk quick start dan ringkasan project.
- [PROJECT_STATUS.md](PROJECT_STATUS.md) untuk status verified, partial, not run, dan known warnings.
- [DEMO_SCRIPT.md](DEMO_SCRIPT.md) untuk naskah demo 5-7 menit.
- [SCREENSHOT_GUIDE.md](SCREENSHOT_GUIDE.md) untuk daftar screenshot portfolio.
- [DEV_DATA_CLEANUP.md](DEV_DATA_CLEANUP.md) untuk cleanup data regression yang aman.

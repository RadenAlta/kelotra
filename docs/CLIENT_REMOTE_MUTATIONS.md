# Client Remote Mutations Kelotra

Dokumen ini menjelaskan Client Phase 2C-5: integrasi mutation Server API pada aplikasi Kelotra.

## Update Phase 2D-1

Phase 2D-1 berfokus pada stabilisasi, audit full workflow, dan bug fixing tanpa menambah fitur besar. Perbaikan mencakup:

- tombol tambah tetap tersedia ketika kategori atau aset Server API masih kosong;
- feedback validasi borrowing tampil pada field kontak, kegiatan, dan jumlah;
- tombol submit/konfirmasi disabled selama request;
- fallback error tidak menampilkan pesan mentah server;
- test isolasi Local Demo dan Server API diperkuat;
- input tanggal tetap `dd-MM-yyyy`, sedangkan request backend tetap ISO `yyyy-MM-dd`.

Local Demo dan Server API tetap terpisah. Server API sudah mendukung full workflow MVP lokal, tetapi belum memiliki offline sync, deployment production, WebSocket/polling, atau export PDF/Excel.

## Update Phase 2D-2

Phase 2D-2 memverifikasi manual UI regression pada Web/Wasm dan fallback Web JS. Hasil penting:

- Web/Wasm berhasil menampilkan mode chooser dan flow utama.
- Web/JS fallback berhasil dibangun dan dijalankan setelah `kotlin-js-store/yarn.lock` diperbarui.
- Local Demo tetap berjalan terpisah dari Server API.
- Logout Local Demo diperbaiki agar user dapat kembali ke pilihan mode.
- Field tanggal kosong kini menampilkan placeholder `dd-MM-yyyy` secara jelas.
- Mutation remote Admin untuk kategori dan aset berhasil diuji manual.
- Mutation remote Member untuk create borrowing dan duplicate borrowing berhasil diuji manual.
- Full approve-return workflow melalui klik UI masih partial pada fase ini; workflow API penuh sudah dicakup pada Phase 2D-1.

Catatan Web: jika fallback JS berjalan pada port baru seperti `8082`, tambahkan origin itu ke `CORS_ALLOWED_ORIGINS`. Tanpa origin tersebut, Server API akan menampilkan popup "Server tidak dapat dijangkau" walaupun backend sehat.

## Tujuan

Server API mode tidak lagi hanya read-only untuk workflow utama. Aksi Admin dan Member sekarang memanggil backend Ktor + PostgreSQL melalui remote repository.

Local Demo tetap terpisah:

- tetap memakai `InMemoryInventoryRepository`;
- tetap memakai local persistence demo;
- tidak menerima data Server API;
- tidak membutuhkan backend;
- reset demo hanya berlaku untuk Local Demo.

## Mutation Yang Terhubung

| Area | Endpoint | Role |
|---|---|---|
| Create category | `POST /api/v1/categories` | Admin |
| Update category | `PUT /api/v1/categories/{id}` | Admin |
| Delete category | `DELETE /api/v1/categories/{id}` | Admin |
| Create asset | `POST /api/v1/assets` | Admin |
| Update asset | `PUT /api/v1/assets/{id}` | Admin |
| Delete asset | `DELETE /api/v1/assets/{id}` | Admin |
| Create borrowing | `POST /api/v1/borrowings` | Member |
| Approve borrowing | `POST /api/v1/borrowings/{id}/approve` | Admin |
| Reject borrowing | `POST /api/v1/borrowings/{id}/reject` | Admin |
| Return request | `POST /api/v1/borrowings/{id}/return-request` | Member owner |
| Verify return | `POST /api/v1/borrowings/{id}/verify-return` | Admin |
| Mark notification read | `POST /api/v1/notifications/{id}/read` | Admin/Member owner |

## Role Matrix

Admin Server API:

- dapat tambah/edit/hapus kategori;
- dapat tambah/edit/hapus aset;
- dapat approve/reject peminjaman berstatus `PENDING`;
- dapat verifikasi pengembalian yang memiliki return request;
- tidak menampilkan form create borrowing.

Member Server API:

- dapat mengajukan peminjaman dari halaman Jelajahi Aset;
- tidak mengirim `borrowerName`; backend mengambil actor dari JWT;
- dapat mengajukan pengembalian untuk peminjaman `BORROWED` atau `OVERDUE`;
- dapat menandai notifikasi sebagai dibaca;
- tidak dapat CRUD aset/kategori atau approve/reject.

Server tetap menjadi sumber kebenaran untuk authorization. Jika UI salah atau token tidak sesuai, response `403` tetap dipetakan ke popup "Akses tidak diizinkan."

## Validasi Client

Validasi ringan dilakukan sebelum request:

- Category: nama wajib.
- Asset: nama, kode aset, kategori, total quantity, available quantity, kondisi, dan lokasi divalidasi; available tidak boleh melebihi total.
- Borrowing: kontak, kegiatan, aset, quantity, tanggal pinjam, dan due date divalidasi.
- Reject: alasan wajib.
- Return request: jumlah kembali harus sama dengan jumlah pinjam bila data tersedia, dan tanggal kembali tidak boleh sebelum tanggal pinjam.
- Verify return: jumlah diterima harus sama dengan jumlah pinjam bila data tersedia, kondisi akhir harus `GOOD`, `DAMAGED`, atau `LOST`.

Validasi server tetap sumber kebenaran utama.

## Error Mapping

Client memakai `ApiError` dan popup Indonesia:

- `INVALID_CREDENTIALS`: "Email atau kata sandi tidak valid."
- `TOKEN_INVALID`, `TOKEN_EXPIRED`, `USER_INACTIVE`, `UNAUTHORIZED`: "Sesi Berakhir" dan session API dibersihkan.
- `FORBIDDEN`: "Akses tidak diizinkan."
- `VALIDATION_ERROR`: "Data tidak valid. Periksa kembali isian Anda."
- `NOT_FOUND`: "Data tidak ditemukan."
- `CONFLICT`: "Data tidak dapat diproses karena konflik."
- `ACTIVE_BORROWING_EXISTS`: "Anda masih memiliki pengajuan atau peminjaman aktif untuk aset ini."
- `ACTIVE_RETURN_EXISTS`: "Pengajuan pengembalian untuk peminjaman ini sudah ada."
- `INSUFFICIENT_STOCK`: "Stok aset tidak mencukupi."
- network unavailable: "Server tidak dapat dijangkau."
- timeout: "Koneksi terlalu lama."
- server error: "Terjadi kesalahan server."

Client tidak menampilkan stack trace, raw response, token, password, atau Authorization header.

## Refresh Strategy

Setelah mutation sukses, layar terkait melakukan fetch ulang:

- Category: refresh daftar kategori.
- Asset: refresh daftar aset.
- Create borrowing: refresh daftar aset dan trigger notifikasi.
- Approve/reject borrowing: refresh daftar peminjaman dan trigger read terkait aset/dashboard/notifikasi.
- Return request: refresh Peminjaman Saya dan trigger notifikasi.
- Verify return: refresh daftar pengembalian dan trigger read aset/dashboard/report/notifikasi.
- Mark notification read: refresh notifikasi.

Tidak ada polling, WebSocket, atau offline cache server mode pada phase ini.

## Cara Test Manual Web

Jalankan backend:

```powershell
docker compose up -d postgres
$env:SERVER_PORT="8091"
$env:JWT_SECRET="<secret-lokal-minimal-32-karakter>"
.\gradlew.bat :server:run --console=plain
```

Jalankan Web:

```powershell
.\gradlew.bat :app:webApp:wasmJsBrowserDevelopmentRun --console=plain
```

Skenario:

- pilih Local Demo dan pastikan workflow lama masih berjalan lokal;
- pilih Server API Admin lalu create/edit/delete category dan asset;
- approve/reject borrowing;
- verify return;
- pilih Server API Member lalu create borrowing, request return, dan mark notification read.

## Cara Test Manual Android Emulator

Backend tetap berjalan pada laptop port `8091`. Android emulator memakai:

```text
http://10.0.2.2:8091
```

Build Android:

```powershell
.\gradlew.bat :app:androidApp:assembleDebug --console=plain --stacktrace
```

Lalu login Member, ajukan peminjaman, dan cek Peminjaman Saya.

## Keterbatasan

- Server API mode belum memiliki offline cache.
- Tidak ada WebSocket atau polling otomatis.
- Export PDF/Excel belum tersedia.
- iOS belum diverifikasi di Windows.
- Production deployment belum dilakukan.
- Beberapa refresh lintas layar masih berupa fetch ulang saat layar dibuka atau aksi selesai, bukan global state cache.

## Phase 2D-3 Mutation Regression Notes

Tanggal eksekusi: 11-13 Juli 2026.

### Hasil Mutation Web/Wasm

| Workflow | Hasil | Catatan |
|---|---|---|
| Create category | PASS | Admin membuat `Kategori UI 2D3-1330` |
| Create asset | PASS | Admin membuat `Aset UI 2D3-1330` dengan stok 5 |
| Create borrowing | PASS | Member membuat peminjaman quantity 2 dengan tanggal display `dd-MM-yyyy` |
| Duplicate borrowing | PASS | Popup active borrowing Indonesia tampil |
| Approve borrowing | PASS | Admin approve, stok turun dari 5 ke 3 |
| Return request | PASS | Member memilih tanggal return dari date picker dan submit |
| Verify return GOOD | PASS | Admin verify GOOD, stok naik dari 3 ke 5 |
| Mark notification read | PASS | Member menandai notifikasi return verified sebagai dibaca |
| Backend down + retry | PASS | Network error tidak menghapus session; retry memuat data lagi |
| Session invalid | PASS | Popup "Sesi Berakhir" tampil dan kembali ke Login API |

### Fix Phase 2D-3

- `RemoteAdminReturnMutationScreen` sebelumnya menghitung empty state memakai `canAdminVerifyReturn()`, tetapi render list masih memfilter `returnRequest != null`.
- Pada response backend, borrowing yang siap diverifikasi dapat memiliki `borrowingStatus == RETURN_REQUESTED` tanpa objek `returnRequest` lengkap di list response.
- Filter render sekarang memakai `canAdminVerifyReturn()`.
- Helper `canAdminVerifyReturn()` sekarang menerima `borrowingStatus == RETURN_REQUESTED` atau `returnRequest.status == PENDING`.

### Android Emulator

Android remote API memakai `http://10.0.2.2:8091`. Phase 2D-3 menemukan bahwa APK perlu deklarasi network dev yang eksplisit:

- `android.permission.INTERNET`
- `android:usesCleartextTraffic="true"`

Setelah fix manifest, Android emulator dapat login Member, membaca Beranda, membuka Jelajahi Aset, membuka Peminjaman Saya, logout Server API, dan kembali ke Local Demo.

Status mutation Android:

- Create borrowing Android: PARTIAL. Form terbuka dan field tanggal `dd-MM-yyyy` tampil, tetapi input otomatis emulator menggeser field sehingga form dibatalkan. Jangan klaim PASS sampai pengajuan berhasil dikirim lewat klik/tap bersih.

## Link Portfolio Phase 2D-4

- [README root](../README.md) merangkum cara menjalankan Server API dan client.
- [PROJECT_STATUS.md](PROJECT_STATUS.md) mencatat status Web, Android, iOS, dan warning.
- [DEMO_SCRIPT.md](DEMO_SCRIPT.md) menyediakan narasi mutation workflow.
- [SCREENSHOT_GUIDE.md](SCREENSHOT_GUIDE.md) mencantumkan screenshot form borrowing, date picker, approve, return, dan notifikasi.
- [DEV_DATA_CLEANUP.md](DEV_DATA_CLEANUP.md) menjelaskan cleanup data regression tanpa hard delete.

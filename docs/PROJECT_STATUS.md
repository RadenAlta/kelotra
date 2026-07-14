# Project Status Kelotra

Tanggal status: 14 Juli 2026.

## Status Umum

Kelotra sudah berada pada status full-stack MVP lokal. Aplikasi memiliki dua mode yang sengaja dipisahkan:

- Local Demo: berjalan tanpa backend dengan data lokal.
- Server API: memakai Ktor Server, PostgreSQL, Flyway, JWT, dan remote client.

Project siap dipresentasikan sebagai portfolio dengan catatan batasan teknis yang jujur.

## Screenshot Portfolio

Screenshot prioritas Web sudah tersedia di `docs/screenshots/` per 14 Juli 2026:

- Mode chooser.
- Local Demo role selector.
- Local Demo Admin dashboard.
- Local Demo reset dialog.
- Login Server API.
- Admin dashboard.
- Admin kategori.
- Admin data aset.
- Form aset Admin.
- Pengajuan peminjaman pending Admin.
- Verifikasi pengembalian Admin.
- Laporan inventory Admin.
- Member beranda.
- Member jelajahi aset.
- Form peminjaman dengan date picker.
- Duplicate borrowing popup.
- Peminjaman Saya.
- Form pengembalian Member dengan date picker.
- Notifikasi Member.
- Server API tidak dapat dijangkau.
- Session ended popup.

Screenshot Android belum tersedia karena tidak ada emulator/device aktif saat pengecekan `adb`.

## Video Demo dan Publikasi

Video demo belum direkam dan belum tersedia. File yang direncanakan adalah `docs/videos/kelotra-demo-3min.mp4` dengan durasi target 3-5 menit. Status video dicatat di `docs/videos/README.md`.

Copy final publikasi tersedia untuk:

- GitHub repository description, About, topics, dan caption screenshot di `docs/PUBLISH_READY_COPY.md`.
- LinkedIn final post siap copy-paste di `docs/LINKEDIN_FINAL_POST.md`.

## Verified

| Area | Status | Catatan |
|---|---|---|
| Web/Wasm mode chooser | PASS | Mode Local Demo dan Server API tampil |
| Web/JS fallback | PASS | Build/run fallback berhasil pada fase regression sebelumnya |
| Local Demo | PASS | Role selector, Admin dashboard, reset demo, logout |
| Server API Web workflow GOOD | PASS | Admin create kategori/aset, Member borrow, Admin approve, Member return request, Admin verify GOOD |
| Stok workflow | PASS | Stok regression 5 -> 3 -> 5 |
| Duplicate borrowing protection | PASS | Popup active borrowing tampil |
| Dashboard/laporan refresh | PASS | Ringkasan backend refresh setelah workflow |
| Notification read | PASS | Notifikasi Member dapat ditandai dibaca |
| Backend mati + Retry | PASS | Error Indonesia tampil dan retry memuat data lagi |
| Session invalid | PASS | Popup "Sesi Berakhir" tampil |
| Screenshot gallery Web Phase 2D-9 | PASS | Local Demo, Admin workflow, Member workflow, error/session states tersedia |
| Android emulator smoke login/read | PASS | Login Member, Beranda, Jelajahi Aset, Peminjaman Saya, logout, Local Demo Admin |
| Backend API smoke | PASS | Health, auth, assets, categories, borrowings, reports, notifications diuji pada fase sebelumnya |
| Build/test final Phase 2D-3 | PASS | Shared JVM test, Android, Web/Wasm, Web/JS, Server build, diff check |

## Partial

| Area | Status | Catatan |
|---|---|---|
| Return condition `DAMAGED` manual UI | PARTIAL | Dicakup API/test sebelumnya, belum diklik manual UI |
| Return condition `LOST` manual UI | PARTIAL | Dicakup API/test sebelumnya, belum diklik manual UI |
| Android submit borrowing | PARTIAL | Form terbuka, tetapi input otomatis emulator belum stabil; tidak diklaim PASS |
| Cleanup data regression | PARTIAL | Data regression dibiarkan karena sudah terkait riwayat borrowing |
| Web/JS interactive full workflow | PARTIAL | Build/fallback terverifikasi, full interactive utama memakai Wasm |

## Not Run

| Area | Status | Catatan |
|---|---|---|
| iOS manual | NOT RUN | Membutuhkan macOS/Xcode |
| Production deployment | NOT RUN | Belum masuk scope |
| Desktop manual full workflow | NOT RUN | Target tersedia, bukan fokus regression terakhir |

## Known Warnings

- iOS simulator target disabled di Windows.
- Webpack warning `Critical dependency: the request of a dependency is an expression`.
- Gradle `jsNpmAggregated` atau `wasmJsNpmAggregated` resolved during configuration time.
- CRLF Windows warning pada `git diff --check`; tidak ada whitespace error.

## Not Included

- Offline sync untuk Server API.
- Polling atau WebSocket.
- Export PDF/Excel.
- QR scanner.
- Upload foto aset.
- Production deployment.
- Multi organisasi production-grade.

## Data Demo Development

Data regression lokal dapat tertinggal di PostgreSQL, misalnya kategori/aset uji dari Phase 2D-2 atau 2D-3. Ini aman untuk regression lokal. Jangan hard delete data yang sudah terkait borrowing history.

Panduan cleanup aman tersedia di `docs/DEV_DATA_CLEANUP.md`.

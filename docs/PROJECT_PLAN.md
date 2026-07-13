# Kelotra Project Plan

Kelotra adalah aplikasi Asset & Inventory Management System untuk organisasi,
kampus, sekolah, atau kepanitiaan. Target utama aplikasi adalah Android, iOS,
Web, dan Desktop dengan Kotlin Multiplatform dan Compose Multiplatform, memakai
shared UI sebanyak mungkin.

Dokumen ini dibuat sebagai rencana teknis awal. Tidak ada perubahan UI, fitur,
atau dependensi aplikasi pada tahap ini.

## 1. Analisis Struktur Project Saat Ini

Project menggunakan struktur Kotlin Multiplatform dengan beberapa modul:

```text
Kelotra/
  app/
    androidApp/   Android application host
    desktopApp/   Compose Desktop JVM host
    iosApp/       Xcode SwiftUI host untuk framework Shared
    shared/       Shared Compose Multiplatform UI
    webApp/       Browser host untuk JS dan Wasm JS
  core/           Kotlin Multiplatform library untuk logic bersama
  server/         Ktor JVM backend
  gradle/         Version catalog dan wrapper Gradle
```

Kondisi saat ini masih berupa template awal Compose Multiplatform:

- `app/shared` berisi `App()` sebagai composable utama.
- `core` berisi fungsi sederhana `sayHello`.
- `server` berisi Ktor route `/` sederhana.
- Semua host client memanggil shared UI dari `app/shared`.

## 2. Target Platform, Source Set, dan Entry Point

### Modul dan target

| Area       | Modul / folder                              | Target                                                         | Entry point                                                                    |
|------------|---------------------------------------------|----------------------------------------------------------------|--------------------------------------------------------------------------------|
| Android    | `:app:androidApp` + `:app:shared`           | Android application, min SDK 24, target SDK 36, compile SDK 36 | `MainActivity.kt` memanggil `setContent { App() }`                             |
| iOS        | `app/iosApp` + framework dari `:app:shared` | `iosArm64`, `iosSimulatorArm64`                                | `iOSApp.swift` -> `ContentView.swift` -> `MainViewController()` -> `App()`     |
| Web        | `:app:webApp`                               | Kotlin/JS browser dan Kotlin/Wasm browser                      | `main.kt` memakai `ComposeViewport { App() }`; `index.html` memuat `webApp.js` |
| Desktop    | `:app:desktopApp`                           | JVM Compose Desktop                                            | `main.kt` membuat `Window(title = "Kelotra") { App() }`                        |
| Shared UI  | `:app:shared`                               | Android library, iOS framework, JVM, JS, Wasm JS               | `App.kt`                                                                       |
| Core logic | `:core`                                     | Android library, iOS, JVM, JS, Wasm JS                         | Library common code, saat ini `GreetingUtil.kt`                                |
| Server     | `:server`                                   | JVM Ktor server                                                | `Application.kt`, `main()` menjalankan Netty di port 8080                      |

Catatan iOS: target simulator yang aktif adalah `iosSimulatorArm64`. Jika perlu
dukungan iOS simulator Intel lama, target `iosX64` dapat dipertimbangkan nanti.

### Source set utama

`app/shared`:

- `commonMain`: shared Compose UI, shared state, dan logic presentasi lintas
  platform.
- `androidMain`: actual Android dan tooling preview Android.
- `iosMain`: `MainViewController()` untuk menghubungkan Compose ke SwiftUI.
- `jvmMain`: actual JVM/Desktop.
- `jsMain`: actual JS browser, termasuk akses browser wrapper.
- `wasmJsMain`: actual Wasm JS.
- `commonTest`, `jvmTest`, `iosTest`, `androidHostTest`: test lintas platform
  dan platform tertentu.

`core`:

- `commonMain`: tempat terbaik untuk domain model, use case, kontrak repository,
  validasi, dan utilitas murni Kotlin.
- Platform source set dapat dipakai nanti hanya jika ada kebutuhan platform
  khusus.

`server`:

- `src/main/kotlin`: backend Ktor JVM.
- `src/test/kotlin`: test backend.

## 3. Dependensi Saat Ini

Versi utama di `gradle/libs.versions.toml`:

- Kotlin `2.4.0`
- Compose Multiplatform `1.11.1`
- Android Gradle Plugin `9.2.1`
- Ktor `3.5.0`
- Kotlinx Coroutines `1.11.0`
- AndroidX Activity Compose `1.13.0`
- AndroidX Lifecycle Compose `2.11.0-beta01`
- Compose Material3 `1.11.0-alpha07`

Dependensi per area:

- `app/shared`: Compose runtime, foundation, UI, Material3, resources,
  tooling preview, lifecycle ViewModel Compose, lifecycle runtime Compose, dan
  `api(projects.core)`.
- `app/androidApp`: shared UI, AndroidX Activity Compose, Compose tooling.
- `app/desktopApp`: shared UI, Compose Desktop current OS, coroutines Swing.
- `app/webApp`: shared UI dan Compose UI untuk target browser.
- `core`: belum memiliki dependensi production tambahan.
- `server`: Ktor server core, Ktor Netty, Logback, dan test host Ktor.

Pada tahap dokumentasi awal tidak ada dependensi baru yang ditambahkan.

Update Client Phase 2C-3:

- `:app:shared` sekarang memiliki fondasi Remote API berbasis Ktor Client dan `kotlinx.serialization`.
- Dependency baru hanya berada pada client shared/version catalog: Ktor Client core, content negotiation, engine Android/JVM/iOS/JS, MockEngine test, serialization plugin, serialization JSON, dan coroutines test.
- Default aplikasi tetap `LOCAL_DEMO`; remote API container tersedia lazy dan belum mengganti UI/repository demo.
- Detail phase ada di `docs/CLIENT_API_FOUNDATION.md`.

Update Client Phase 2C-4:

- Startup UI sekarang memiliki pilihan **Local Demo** dan **Server API**.
- Local Demo tetap memakai role selector, `InMemoryInventoryRepository`, dan local persistence demo.
- Server API memakai login backend, session restore, role routing backend, dan layar read-only remote.
- Mutation remote belum diaktifkan; CRUD, approval, reject, return request, dan verify return tetap tidak diarahkan ke API.
- Detail phase ada di `docs/CLIENT_REMOTE_READONLY.md`.

Update Client Phase 2C-5:

- Server API mode sekarang menghubungkan mutation workflow utama ke backend.
- Admin dapat CRUD kategori/aset, approve/reject peminjaman, dan verify return.
- Member dapat create borrowing, request return, dan mark notification read.
- Local Demo tetap memakai repository lokal dan tidak tercampur dengan data server.
- Detail phase ada di `docs/CLIENT_REMOTE_MUTATIONS.md`.

Jika nanti Kelotra membutuhkan dependensi tambahan, setiap kandidat perlu
dijelaskan alasan dan kompatibilitasnya, misalnya:

- `kotlinx.serialization`: cocok untuk model API lintas Android, iOS, Web,
  Desktop, dan server.
- Ktor Client: cocok untuk HTTP client multiplatform bila aplikasi mulai
  berbicara dengan backend.
- SQLDelight atau solusi persistence multiplatform lain: dipertimbangkan untuk
  offline cache lintas platform, tetapi perlu evaluasi dukungan Web/Wasm.
- Library QR/barcode: perlu dipilih hati-hati karena dukungan kamera dan scanner
  berbeda antara Android, iOS, Web, dan Desktop.

## 4. Arsitektur Aplikasi yang Direkomendasikan

Arsitektur yang disarankan adalah layered architecture ringan:

```text
Compose UI
  -> Presentation state / ViewModel
  -> Use case
  -> Repository interface
  -> Data source local / remote
  -> Server API
```

Pembagian tanggung jawab:

- `app/shared`: UI Compose, navigation, screen state, platform bridge yang
  dibutuhkan UI, dan adapter presentasi.
- `core`: domain model, use case, repository interface, validation rule,
  error/result type, dan kontrak data lintas platform.
- `server`: API, autentikasi, otorisasi, persistence server, audit log, dan
  integrasi eksternal.
- `app/androidApp`, `app/iosApp`, `app/webApp`, `app/desktopApp`: host platform
  setipis mungkin, berisi bootstrap platform dan konfigurasi runtime.

Prinsip teknis:

- UI utama tetap di `commonMain` agar Android, iOS, Web, dan Desktop berbagi
  tampilan serta perilaku.
- Kode platform khusus hanya masuk ke source set platform bila benar-benar
  membutuhkan API platform.
- Domain model tidak bergantung pada Compose atau Ktor.
- Server dapat memakai sebagian model/kontrak dari `core`, tetapi logic server
  seperti database dan security tetap di modul `server`.
- Mulai dengan dependency injection manual sederhana sebelum menambah framework
  DI.

## 5. Struktur Folder yang Direkomendasikan

Struktur berikut dapat diterapkan bertahap ketika fitur mulai dibangun:

```text
core/src/commonMain/kotlin/com/kelotra/app/core/
  model/
    Asset.kt
    AssetCategory.kt
    InventoryItem.kt
    Location.kt
    OrganizationUnit.kt
    Person.kt
    Assignment.kt
    MaintenanceRecord.kt
    StockMovement.kt
  repository/
    AssetRepository.kt
    InventoryRepository.kt
    LocationRepository.kt
    UserRepository.kt
  usecase/
    asset/
    inventory/
    maintenance/
    report/
  validation/
  result/

app/shared/src/commonMain/kotlin/com/kelotra/app/
  App.kt
  presentation/
    navigation/
    theme/
    component/
    dashboard/
    asset/
    inventory/
    location/
    maintenance/
    report/
    settings/
  platform/
  di/

app/shared/src/androidMain/kotlin/com/kelotra/app/platform/
app/shared/src/iosMain/kotlin/com/kelotra/app/platform/
app/shared/src/jsMain/kotlin/com/kelotra/app/platform/
app/shared/src/wasmJsMain/kotlin/com/kelotra/app/platform/
app/shared/src/jvmMain/kotlin/com/kelotra/app/platform/

server/src/main/kotlin/com/kelotra/app/server/
  route/
  service/
  persistence/
  auth/
  config/
```

Package saat ini masih `com.kelotra.app`. Saat fitur bertambah, package
`com.kelotra.app.core` dan `com.kelotra.app.server` dapat dipakai untuk
memperjelas batas modul.

## 6. Model Data Awal

Model minimum yang cocok untuk Kelotra:

```kotlin
data class Asset(
    val id: AssetId,
    val code: String,
    val name: String,
    val categoryId: CategoryId,
    val locationId: LocationId?,
    val custodianId: PersonId?,
    val serialNumber: String?,
    val purchaseDate: LocalDate?,
    val purchasePrice: Money?,
    val status: AssetStatus,
    val condition: AssetCondition,
)

data class InventoryItem(
    val id: InventoryItemId,
    val sku: String,
    val name: String,
    val categoryId: CategoryId,
    val unit: String,
    val currentQuantity: Double,
    val minimumQuantity: Double,
    val locationId: LocationId?,
)

data class StockMovement(
    val id: StockMovementId,
    val itemId: InventoryItemId,
    val type: StockMovementType,
    val quantity: Double,
    val occurredAt: Instant,
    val note: String?,
)

data class Assignment(
    val id: AssignmentId,
    val assetId: AssetId,
    val assigneeId: PersonId,
    val assignedAt: Instant,
    val returnedAt: Instant?,
    val note: String?,
)
```

Entitas pendukung:

- `AssetCategory`: kategori aset atau barang.
- `Location`: kampus, gedung, lantai, ruangan, gudang, atau area kegiatan.
- `OrganizationUnit`: fakultas, jurusan, divisi, kelas, atau panitia.
- `Person`: pengguna, penanggung jawab, peminjam, teknisi, atau admin.
- `MaintenanceRecord`: jadwal dan riwayat perawatan aset.
- `AuditLog`: jejak perubahan data penting.

Enum awal:

- `AssetStatus`: `AVAILABLE`, `ASSIGNED`, `MAINTENANCE`, `RETIRED`, `LOST`.
- `AssetCondition`: `GOOD`, `MINOR_DAMAGE`, `DAMAGED`, `MISSING`.
- `StockMovementType`: `IN`, `OUT`, `ADJUSTMENT`, `TRANSFER`.

Catatan implementasi: tipe seperti `LocalDate`, `Instant`, dan `Money` perlu
dipilih dengan mempertimbangkan kompatibilitas multiplatform. Untuk tahap awal,
value object sederhana berbasis `String`, `Long`, atau `Double` dapat dipakai
sampai dependensi waktu/serialization diputuskan.

## 7. Daftar Fitur Kelotra

Fitur inti:

- Dashboard ringkasan aset, stok rendah, aset dipinjam, dan aset bermasalah.
- Manajemen aset tetap: tambah, ubah, lihat detail, status, kondisi, lokasi,
  penanggung jawab, dan riwayat.
- Manajemen inventory habis pakai: stok masuk, stok keluar, penyesuaian stok,
  minimum stock alert.
- Manajemen lokasi: kampus, gedung, ruangan, gudang, atau venue kegiatan.
- Manajemen kategori aset dan inventory.
- Peminjaman dan pengembalian aset.
- Maintenance dan inspeksi kondisi aset.
- Pencarian, filter, dan sorting data.
- Laporan sederhana untuk aset, stock movement, dan maintenance.

Fitur lanjutan:

- Role dan permission: admin, operator, viewer, auditor.
- QR/barcode untuk identifikasi aset.
- Import/export CSV atau spreadsheet.
- Attachment foto atau dokumen aset.
- Offline cache dan sinkronisasi.
- Audit trail untuk perubahan penting.
- Notifikasi maintenance dan stok rendah.
- Multi organisasi atau multi event.

## 8. Roadmap Pengembangan Bertahap

### Tahap 0 - Fondasi

- Rapikan package dan folder sesuai arsitektur.
- Tetapkan domain model awal di `core`.
- Tambahkan use case sederhana tanpa backend.
- Buat fake repository untuk pengembangan UI.
- Pertahankan host platform tetap tipis.

### Tahap 1 - MVP Local Demo

- Dashboard dengan data contoh.
- List dan detail aset.
- List dan detail inventory item.
- Form tambah/ubah aset dan inventory.
- Filter dasar berdasarkan kategori, lokasi, status, dan kondisi.

### Tahap 2 - Workflow Inventory

- Stock movement masuk, keluar, adjustment, dan transfer.
- Peminjaman dan pengembalian aset.
- Maintenance record.
- Validasi domain untuk status dan jumlah stok.

### Tahap 3 - Backend dan Sinkronisasi Dasar

- Rancang API Ktor untuk asset, inventory, location, user, dan report.
- Tambahkan serialization setelah format API diputuskan.
- Hubungkan client ke server lewat repository remote.
- Tambahkan auth sederhana dan role awal.
- Jalankan integrasi client secara bertahap: read-only lebih dulu, lalu mutation kecil per workflow.
- Pertahankan pemisahan Local Demo dan Server API sampai strategi sync/cache diputuskan.

### Tahap 4 - Persistence dan Offline

- Pilih strategi storage multiplatform setelah mengevaluasi Android, iOS, Web,
  dan Desktop.
- Tambahkan cache lokal untuk data utama.
- Buat mekanisme sync dan konflik sederhana.
- Tambahkan audit log server-side.

### Tahap 5 - Polish Portofolio

- Responsive layout untuk mobile, tablet, desktop, dan web.
- Empty state, loading state, error state, dan form validation yang konsisten.
- Laporan visual dan export dasar.
- Test use case, repository fake, dan UI state.
- Dokumentasi demo dan skenario penggunaan.

## 9. Perintah Build dan Test yang Direkomendasikan

Perintah dari root project:

```bash
./gradlew :app:androidApp:assembleDebug
./gradlew :app:desktopApp:run
./gradlew :app:webApp:wasmJsBrowserDevelopmentRun
./gradlew :app:webApp:jsBrowserDevelopmentRun
./gradlew :server:run
```

Perintah test:

```bash
./gradlew :app:shared:testAndroidHostTest
./gradlew :app:shared:jvmTest
./gradlew :app:shared:wasmJsTest
./gradlew :app:shared:jsTest
./gradlew :app:shared:iosSimulatorArm64Test
./gradlew :server:test
```

Untuk iOS, buka `app/iosApp` di Xcode dan jalankan target iOS dari sana.

## 10. Keputusan Saat Ini

- Tidak mengubah UI atau fitur aplikasi.
- Tidak menambah dependensi.
- `app/shared` tetap menjadi pusat shared UI.
- `core` direkomendasikan menjadi pusat domain logic Kelotra.
- `server` tetap menjadi backend Ktor JVM.
- Pengembangan fitur dilakukan bertahap mulai dari model domain dan fake data
  sebelum backend, persistence, dan offline sync.

## 11. Phase 2D-1 - Stabilisasi Full-Stack MVP Lokal

Fokus Phase 2D-1 adalah quality audit, full workflow testing, validasi UX, dan bug fixing. Tidak ada fitur besar baru.

Status:

- Local Demo tetap memakai `InMemoryInventoryRepository` dan local persistence.
- Server API memakai JWT dan remote repository untuk read/mutation workflow utama.
- Kedua mode tetap terpisah dan tidak saling menulis storage.
- Form, error mapping, empty/loading/error/retry state, double-submit guard, serta format tanggal diaudit.
- Manual test plan tersedia di `docs/MANUAL_TEST_PLAN.md`.

Server API sudah menjadi full workflow MVP lokal. Batasan yang sengaja tetap ada:

- belum ada offline sync;
- belum ada WebSocket atau polling;
- belum ada deployment production;
- belum ada export PDF/Excel;
- iOS tetap perlu diverifikasi di macOS.

## 12. Phase 2D-2 - Manual UI Regression dan Web Loading

Fokus Phase 2D-2 adalah memverifikasi loading Web, fallback JS, flow UI utama, dan regresi UX tanpa menambah fitur besar.

Status:

- Web/Wasm development berhasil menampilkan aplikasi.
- Web/JS fallback berhasil dibangun dan dijalankan.
- Local Demo tetap berjalan tanpa backend dan tetap memakai local persistence.
- Server API mode tetap memakai backend Ktor + PostgreSQL.
- Logout Local Demo diperbaiki agar user bisa kembali ke pilihan mode.
- Placeholder tanggal `dd-MM-yyyy` dibuat eksplisit pada reusable date field.
- Manual UI Admin sudah mencakup login, dashboard, kategori, aset, peminjaman list, dan laporan.
- Manual UI Member sudah mencakup login, jelajah aset, ajukan peminjaman, duplicate borrowing error, peminjaman saya, dan notifikasi.

Batasan yang masih terbuka:

- approve-return penuh lewat klik UI masih perlu satu sesi regression lanjutan;
- skenario backend benar-benar mati lalu Retry belum diuji lengkap;
- Android emulator/device belum diuji manual, walaupun build APK diverifikasi;
- iOS tetap perlu diverifikasi di macOS;
- port fallback Web baru perlu diselaraskan dengan `CORS_ALLOWED_ORIGINS` untuk Server API.

## 13. Phase 2D-3 - Final Interactive Workflow dan Android Smoke

Fokus Phase 2D-3 adalah menutup gap manual regression dari Phase 2D-2 tanpa menambah fitur besar.

Status yang sudah dicapai:

- Web/Wasm menjalankan full approve-return workflow lewat klik UI.
- Local Demo tetap terpisah dari Server API.
- Server API Admin dapat membuat kategori/aset uji, approve peminjaman, verify return GOOD, dan melihat dashboard/laporan refresh.
- Server API Member dapat membuat peminjaman, melihat duplicate borrowing feedback, mengajukan pengembalian dengan date picker `dd-MM-yyyy`, melihat Peminjaman Saya, dan menandai notifikasi dibaca.
- Backend down + retry diuji manual: error Indonesia tampil, session tidak hilang, dan retry memuat data setelah backend hidup lagi.
- Session invalid diuji manual: popup "Sesi Berakhir" tampil dan user kembali ke Login API.
- Android emulator `Medium_Phone` berhasil menjalankan APK, login Server API Member, membaca data, membuka Peminjaman Saya, logout, dan membuka Local Demo.
- Android manifest sekarang eksplisit mengizinkan internet dan cleartext traffic untuk local HTTP dev backend.

Bug kecil yang diperbaiki:

- Admin Pengembalian Web tidak merender borrowing `RETURN_REQUESTED` tertentu karena filter list terlalu ketat.
- Android emulator tidak dapat login ke HTTP local dev backend sebelum manifest mengizinkan network/cleartext secara eksplisit.

Batasan yang masih terbuka:

- Create borrowing Android masih PARTIAL karena input otomatis emulator ke form belum stabil; jangan klaim PASS sampai berhasil dikirim lewat tap manual/emulator yang bersih.
- Return condition `DAMAGED` dan `LOST` belum diklik manual di Web Phase 2D-3, walaupun dicakup test/API sebelumnya.
- Web/JS fallback diverifikasi lewat build final, bukan full interactive regression.
- iOS belum diverifikasi karena environment Windows.
- Data regression lokal masih tertinggal di PostgreSQL untuk histori dan pengujian berikutnya.

Prioritas berikutnya:

- Bersihkan atau tandai data regression lokal lewat workflow Admin yang aman.
- Tambahkan test UI/instrumented kecil untuk Android Server API login dan form borrowing bila tooling sudah siap.
- Verifikasi iOS di macOS/Xcode.
- Setelah stabil, rancang offline/cache server mode secara terpisah tanpa mencampur Local Demo.

## 14. Phase 2D-4 - Portfolio Polish dan Dokumentasi Demo

Fokus Phase 2D-4 adalah membuat project mudah dijalankan, mudah dipresentasikan, dan jujur tentang status teknis.

Dokumen portfolio:

- [README root](../README.md): ringkasan project, fitur, quick start, akun demo, status, batasan, dan roadmap.
- [docs/README.md](README.md): index dokumentasi.
- [PROJECT_STATUS.md](PROJECT_STATUS.md): status verified, partial, not run, warning, dan fitur yang belum termasuk.
- [DEMO_SCRIPT.md](DEMO_SCRIPT.md): naskah demo 5-7 menit.
- [SCREENSHOT_GUIDE.md](SCREENSHOT_GUIDE.md): daftar screenshot portfolio Web dan Android.
- [DEV_DATA_CLEANUP.md](DEV_DATA_CLEANUP.md): panduan cleanup data regression development yang aman.

Klaim yang tetap dijaga:

- iOS belum diverifikasi manual pada Windows.
- Android submit borrowing belum PASS.
- Return condition `DAMAGED` dan `LOST` belum PASS manual UI.
- Local Demo dan Server API tetap terpisah.
- Tidak ada offline sync, WebSocket/polling, export PDF/Excel, QR scanner, upload foto, atau deployment production pada phase ini.

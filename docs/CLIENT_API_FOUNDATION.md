# Client API Foundation Kelotra

Dokumen ini menjelaskan Client Phase 2C-3: fondasi Remote API untuk aplikasi Kotlin Multiplatform Kelotra.

## Tujuan Phase 2C-3

Phase ini menyiapkan client KMP agar nanti Android, Web, Desktop, dan iOS dapat memakai backend Ktor Kelotra melalui Ktor Client.

Yang sudah disiapkan:

- Ktor Client multiplatform.
- DTO client dengan `kotlinx.serialization`.
- Mapper DTO ke model domain yang sudah aman dipakai saat ini.
- Session/token storage multiplatform yang terpisah dari persistence demo lokal.
- Konfigurasi base URL per platform.
- `ApiAuthRepository`.
- Remote data source/repository untuk Categories, Assets, Borrowings, Notifications, dan Reports.
- `ApiResult` dan `ApiError` untuk popup UI nanti.
- Unit test dengan Ktor MockEngine.
- Mode chooser Local Demo vs Server API.
- Login UI Server API, session restore, role routing backend, dan logout API.
- Layar read-only Server API untuk dashboard, aset, kategori, peminjaman, pengembalian, riwayat, laporan, notifikasi, dan profil.
- Mutation Server API untuk CRUD kategori/aset, borrowing, approval/reject, return request, verify return, dan mark notification read.

Yang belum dilakukan:

- Server API belum menjadi mode default.
- Offline cache, polling, dan sinkronisasi background belum dibuat.

Detail Phase 2C-4 ada di `docs/CLIENT_REMOTE_READONLY.md`.
Detail Phase 2C-5 ada di `docs/CLIENT_REMOTE_MUTATIONS.md`.

Phase 2D-1 mempertahankan fondasi ini dan hanya melakukan stabilisasi. Audit memastikan remote repository tidak memiliki dependency ke `InMemoryInventoryRepository`, key session API tetap berbeda dari key persistence demo, dan mutation Server API tidak menulis snapshot remote ke persistence Local Demo.

## Target Aktif

Target client yang aktif pada `:app:shared`:

- Android library untuk `:app:androidApp`.
- Desktop JVM untuk `:app:desktopApp`.
- JS browser.
- Wasm JS browser.
- iOS `iosArm64` dan `iosSimulatorArm64`.

## Dependency Client Baru

Dependency ditambahkan hanya pada client shared dan version catalog.

- `org.jetbrains.kotlin.plugin.serialization`: compiler plugin untuk DTO `@Serializable`.
- `kotlinx-serialization-json`: JSON serializer multiplatform, dipakai pada DTO client.
- `ktor-client-core`: HTTP client API multiplatform.
- `ktor-client-content-negotiation`: konfigurasi JSON content negotiation Ktor.
- `ktor-serialization-kotlinx-json`: integrasi Ktor dengan `kotlinx.serialization`.
- `ktor-client-okhttp`: engine Android.
- `ktor-client-cio`: engine Desktop/JVM.
- `ktor-client-darwin`: engine iOS.
- `ktor-client-js`: engine browser JS/Wasm.
- `ktor-client-mock`: MockEngine untuk unit test network layer.
- `kotlinx-coroutines-test`: menjalankan suspend test client dengan stabil.

Versi Ktor mengikuti server, yaitu `3.5.0`, agar API Ktor client/server tetap selaras. Tidak ada dependency server yang diubah.

## Struktur Package Remote API

```text
app/shared/src/commonMain/kotlin/com/kelotra/app/
  core/config/
    ApiConfig.kt
  core/time/
    PlatformClock.kt
  data/remote/
    KelotraRemoteApiContainer.kt
    dto/
      ApiDtos.kt
    mapper/
      RemoteDtoMappers.kt
    network/
      ApiError.kt
      ApiResult.kt
      KelotraApiClient.kt
      KelotraHttpClientFactory.kt
    repository/
      ApiAuthRepository.kt
      ApiAssetRepository.kt
      ApiBorrowingRepository.kt
      ApiCategoryRepository.kt
      ApiNotificationRepository.kt
      ApiReportsRepository.kt
    session/
      ApiSessionStorage.kt
    source/
      ApiAssetDataSource.kt
      ApiBorrowingDataSource.kt
      ApiCategoryDataSource.kt
      ApiNotificationDataSource.kt
      ApiReportsDataSource.kt
      ApiAuthDataSource.kt
```

Platform actual:

```text
app/shared/src/androidMain/.../core/config/ApiConfig.android.kt
app/shared/src/jvmMain/.../core/config/ApiConfig.jvm.kt
app/shared/src/iosMain/.../core/config/ApiConfig.ios.kt
app/shared/src/jsMain/.../core/config/ApiConfig.js.kt
app/shared/src/wasmJsMain/.../core/config/ApiConfig.wasmJs.kt
```

Session storage actual juga berada pada source set Android, JVM, iOS, JS, dan Wasm JS.

## Mode Data

Mode aplikasi ada di `KelotraAppContainer`:

```kotlin
val dataMode: KelotraDataMode = KelotraDataMode.LOCAL_DEMO
```

Default tetap `LOCAL_DEMO`. Remote container tersedia secara lazy:

```kotlin
val remoteApi: KelotraRemoteApiContainer by lazy { ... }
```

Karena lazy, local demo tetap bisa berjalan tanpa server hidup. Tidak ada screen yang otomatis memakai API pada phase ini.

Update Client Phase 2C-4: UI sekarang menampilkan pilihan mode saat startup. Local Demo tetap memakai `InMemoryInventoryRepository`, sedangkan Server API memakai `KelotraRemoteApiContainer` untuk login dan read-only data. Dua mode ini tidak saling menyimpan data.

Update Client Phase 2C-5: Server API mode sekarang juga memakai remote repository untuk mutation workflow utama. Data server tetap tidak disimpan ke localStorage demo.

## API Environment dan Base URL

`ApiEnvironment`:

- `LOCAL_DEMO`
- `LOCAL_SERVER`
- `CUSTOM_SERVER`

`ApiConfig` menyimpan:

- `environment`
- `baseUrl`
- `connectTimeoutMillis`
- `requestTimeoutMillis`

Default development:

| Platform | Base URL |
|---|---|
| Web browser | `http://127.0.0.1:8091` |
| Desktop JVM | `http://127.0.0.1:8091` |
| Android emulator | `http://10.0.2.2:8091` |
| iOS simulator | `http://127.0.0.1:8091` |

Android device fisik perlu override ke IP LAN laptop, misalnya:

```text
http://192.168.x.x:8091
```

iOS device fisik juga perlu alamat LAN yang dapat dijangkau dan konfigurasi network/ATS saat integrasi native berikutnya.

## Session dan Token Storage

Session API disimpan dalam `ApiSessionStorage`, terpisah dari `KelotraPersistence` demo.

Data session:

- token
- token type
- expiry epoch millis
- user id
- name
- email
- role
- unit
- contact optional

Implementasi:

- Web/Wasm: `localStorage` key `kelotra.remote.session.v1`.
- Desktop JVM: Java Preferences untuk development.
- iOS: `NSUserDefaults`.
- Android: tersedia `AndroidApiSessionStorage(SharedPreferences)`. Default shared fallback memakai in-memory karena shared module tidak memiliki global `Context`.

Password, JWT secret, dan database credential tidak disimpan di client source code.

## HTTP Client

`KelotraHttpClientFactory` membuat Ktor `HttpClient` dengan:

- JSON content negotiation.
- `Content-Type: application/json`.
- timeout default 15 detik connect dan 30 detik request.
- `expectSuccess = false` agar error body backend bisa dipetakan sendiri.

`KelotraApiClient` menambahkan `Authorization: Bearer <token>` pada protected request jika session tersedia. Login request memakai `requiresAuth = false`, sehingga Authorization tidak dikirim.

Tidak ada dev actor header yang dikirim default dari client.

## Error Mapping

Backend error dipetakan ke `ApiError`:

| Backend code | Client error |
|---|---|
| `INVALID_CREDENTIALS` | `ApiError.InvalidCredentials` |
| `TOKEN_INVALID` | `ApiError.TokenInvalid` |
| `TOKEN_EXPIRED` | `ApiError.TokenExpired` |
| `USER_INACTIVE` | `ApiError.UserInactive` |
| `UNAUTHORIZED` | `ApiError.Unauthorized` |
| `FORBIDDEN` | `ApiError.Forbidden` |
| `VALIDATION_ERROR` | `ApiError.Validation` |
| `NOT_FOUND` | `ApiError.NotFound` |
| `CONFLICT` | `ApiError.Conflict` |
| `ACTIVE_BORROWING_EXISTS` | `ApiError.ActiveBorrowingExists` |
| `ACTIVE_RETURN_EXISTS` | `ApiError.ActiveReturnExists` |
| `INSUFFICIENT_STOCK` | `ApiError.InsufficientStock` |
| `INTERNAL_ERROR` | `ApiError.ServerError` |

Network failure menjadi `ApiError.NetworkUnavailable`, timeout menjadi `ApiError.Timeout`, dan response JSON yang tidak bisa dibaca menjadi `ApiError.SerializationFailure`.

`ApiSession.toString()` dan `LoginRequestDto.toString()` meredaksi token/password agar tidak bocor di log test atau log development.

## Cara Menjalankan Backend dan Web

Jalankan backend:

```powershell
$env:SERVER_PORT="8091"
.\gradlew.bat :server:run
```

Jalankan Web setelah backend hidup:

```powershell
.\gradlew.bat :app:webApp:wasmJsBrowserDevelopmentRun
```

Phase ini belum mengarahkan UI Web ke API, tetapi CORS backend sudah siap untuk origin development.
Pada Client Phase 2C-4, pilih **Server API** di startup screen untuk memakai login API dan layar read-only remote.

## Cara Menjalankan Backend dan Android Emulator

Jalankan backend di laptop pada port 8091. Android emulator memakai:

```text
http://10.0.2.2:8091
```

Jalankan Android:

```powershell
.\gradlew.bat :app:androidApp:assembleDebug
```

Untuk device fisik, gunakan IP LAN laptop sebagai `CUSTOM_SERVER` pada wiring bootstrap berikutnya.

## Test

Unit test client ada di:

```text
app/shared/src/commonTest/kotlin/com/kelotra/app/RemoteApiFoundationTest.kt
```

Test memakai Ktor MockEngine dan tidak membutuhkan server Docker.

Coverage test:

- login sukses menyimpan session.
- login tidak mengirim Authorization.
- protected request mengirim Bearer token.
- logout membersihkan session.
- logout Server API tidak membersihkan role Local Demo.
- categories dan assets dipetakan ke domain.
- dashboard, borrowings, dan notifications remote dapat dibaca melalui repository read-only.
- mutation repository memanggil endpoint backend yang sesuai.
- validasi client untuk mutation remote.
- error mutation seperti active borrowing, active return, insufficient stock, forbidden, dan token expired dipetakan ke pesan Indonesia.
- base URL bisa dioverride.
- kode error backend dipetakan ke tipe error spesifik.
- error login/session dipetakan ke popup user-facing.
- role backend diarahkan ke start destination Admin atau Member.
- session expired saat restore membersihkan session API.
- local demo mode tidak membutuhkan server.
- token/password tidak muncul pada `toString()`.

## Keterbatasan Phase Ini

- Local Demo masih memakai `InMemoryInventoryRepository` dan local persistence.
- Server API mode sudah mendukung mutation workflow utama.
- Tidak ada sinkronisasi data remote ke local demo state.
- Offline cache server mode belum ada.
- Tidak ada polling/WebSocket.
- Borrowing repository remote masih mengekspos DTO backend untuk read-only foundation karena model UI lokal saat ini tidak mewakili `borrowingStatus = null` pada pending/rejected backend response.

## Tahap Berikutnya

Urutan aman Client Phase berikutnya:

1. Tambahkan pengaturan base URL yang bisa diubah aman untuk device fisik.
2. Tambahkan global refresh/cache ringan jika data lintas layar perlu lebih sinkron.
3. Tambahkan attachment/export setelah workflow mutation stabil.
4. Evaluasi offline cache dan conflict handling.
5. Verifikasi iOS di macOS.

# Kelotra - Asset & Inventory Management System

Kelotra adalah aplikasi manajemen aset dan inventaris untuk organisasi, kampus, sekolah, atau kepanitiaan. Project ini dibuat sebagai portfolio Kotlin Multiplatform dengan shared UI Compose Multiplatform, mode demo lokal, dan mode full-stack Server API.

Status saat ini: Kelotra adalah full-stack MVP lokal untuk portfolio. Project belum production-ready, belum production deployment, iOS belum manual verified, dan Android submit borrowing masih dicatat partial.

## Tech Stack

- Kotlin Multiplatform
- Compose Multiplatform
- Android
- Web/Wasm
- Web/JS fallback
- Desktop target tersedia
- iOS target tersedia, tetapi belum diverifikasi manual di Windows
- Ktor Server
- PostgreSQL
- Flyway
- JWT Auth
- Ktor Client
- Docker Compose

## Fitur Utama

### Local Demo

- Berjalan tanpa backend.
- Role Admin dan Anggota.
- Data dummy lokal.
- Local persistence browser/perangkat.
- Reset data demo.
- Tetap terpisah dari Server API.

### Server API

- Login JWT.
- Role Admin dan Member.
- CRUD kategori.
- CRUD aset.
- Pengajuan peminjaman.
- Duplicate borrowing protection.
- Approval dan reject peminjaman.
- Return request.
- Verify return.
- Notifications.
- Dashboard.
- Inventory report.
- Retry saat backend mati.
- Session expired handling.

## Akun Demo Development

| Role | Email | Password |
|---|---|---|
| Admin | `admin@kelotra.local` | `Kelotra123!` |
| Member | `nadia@kelotra.local` | `Kelotra123!` |

Kredensial di atas hanya untuk local development/demo, bukan production.

## Arsitektur Ringkas

- `app/shared`: shared Compose UI, navigation, screen, component, role/session UI, repository client, dan state presentation.
- `app/androidApp`: host Android.
- `app/webApp`: host Web/Wasm dan Web/JS fallback.
- `app/desktopApp`: host Desktop JVM.
- `app/iosApp`: host iOS, tersedia tetapi belum diverifikasi manual pada environment Windows.
- `core`: model/domain yang dapat dipakai lintas target.
- `server`: backend Ktor JVM.
- PostgreSQL: persistence server untuk mode Server API.
- Flyway: migration schema database.
- Local Demo dan Server API sengaja dipisahkan supaya demo offline tidak tercampur dengan data backend.

## Quick Start Backend Lokal

Jalankan PostgreSQL:

```powershell
docker compose up -d postgres
```

Load `.env` ke PowerShell bila file `.env` sudah ada:

```powershell
Get-Content .env |
  Where-Object { $_ -match '^[A-Za-z_][A-Za-z0-9_]*=' } |
  ForEach-Object {
      $name, $value = $_ -split '=', 2
      Set-Item -Path "Env:$name" -Value $value
  }
```

Set environment development:

```powershell
$env:APP_ENV = "development"
$env:SERVER_HOST = "0.0.0.0"
$env:SERVER_PORT = "8091"
$env:POSTGRES_HOST = "127.0.0.1"
$env:POSTGRES_PORT = "5432"
$env:CORS_ALLOWED_ORIGINS = "http://localhost:8080,http://127.0.0.1:8080,http://localhost:8081,http://127.0.0.1:8081,http://localhost:8082,http://127.0.0.1:8082"
```

Buat `JWT_SECRET` lokal minimal 32 karakter. Contoh kompatibel PowerShell 5.1:

```powershell
$bytes = New-Object Byte[] 48
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
```

Jalankan server:

```powershell
.\gradlew.bat :server:run --console=plain --stacktrace
```

Health check:

```powershell
Invoke-RestMethod http://127.0.0.1:8091/health
Invoke-RestMethod http://127.0.0.1:8091/health/db
```

## Menjalankan Web/Wasm

```powershell
.\gradlew.bat :app:webApp:wasmJsBrowserDevelopmentRun --console=plain --stacktrace
```

Buka:

```text
http://localhost:8080
```

Jika port berubah ke `8081` atau `8082`, pastikan origin tersebut ada di `CORS_ALLOWED_ORIGINS` sebelum memakai Server API.

## Menjalankan Web/JS Fallback

```powershell
.\gradlew.bat :app:webApp:jsBrowserDevelopmentRun --console=plain --stacktrace
```

Fallback JS berguna bila browser atau environment bermasalah dengan Wasm.

## Build Android

```powershell
.\gradlew.bat :app:androidApp:assembleDebug --console=plain --stacktrace
```

Untuk emulator Android, backend lokal di laptop diakses dari:

```text
http://10.0.2.2:8091
```

## Menjalankan Android Emulator

Contoh dari Windows SDK default:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -list-avds
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd Medium_Phone
```

Install debug build:

```powershell
.\gradlew.bat :app:androidApp:installDebug --console=plain --stacktrace
```

Status terakhir: Android emulator berhasil login Member, membaca data, membuka Jelajahi Aset, membuka Peminjaman Saya, logout, dan membuka Local Demo Admin. Submit borrowing Android belum diklaim PASS.

## Menjalankan Test

```powershell
.\gradlew.bat :app:shared:jvmTest --console=plain --stacktrace
.\gradlew.bat :server:build --console=plain --stacktrace
```

Build verifikasi tambahan:

```powershell
.\gradlew.bat :app:androidApp:assembleDebug --console=plain --stacktrace
.\gradlew.bat :app:webApp:wasmJsBrowserDevelopmentExecutable --console=plain --stacktrace
.\gradlew.bat :app:webApp:jsBrowserDevelopmentExecutable --console=plain --stacktrace
```

## Status Verifikasi

| Area | Status |
|---|---|
| Web/Wasm mode chooser | PASS |
| Web/JS fallback build/run | PASS |
| Local Demo Web | PASS |
| Server API Web workflow GOOD | PASS |
| Backend mati + Retry UI | PASS |
| Session expired handling | PASS |
| Android emulator login/read/navigation/logout/local demo | PASS |
| Android submit borrowing | PARTIAL |
| Return condition `DAMAGED` dan `LOST` manual UI | PARTIAL |
| iOS manual | NOT RUN |
| Production deployment | NOT RUN |

## Batasan Project

- Belum ada offline sync untuk Server API.
- Belum ada polling atau WebSocket.
- Belum ada export PDF/Excel.
- Belum ada QR scanner.
- Belum ada upload foto aset.
- Belum ada production deployment.
- iOS belum diverifikasi manual karena environment pengujian saat ini Windows.
- Android create borrowing perlu diuji ulang secara manual dengan input emulator/device yang lebih stabil.

## Roadmap Berikutnya

- Bersihkan atau tandai data regression lokal secara aman.
- Lengkapi manual UI untuk return condition `DAMAGED` dan `LOST`.
- Tambahkan Android instrumented test untuk login, read data, dan form borrowing.
- Verifikasi iOS di macOS/Xcode.
- Rancang cache/offline server mode secara terpisah dari Local Demo.
- Siapkan deployment production setelah konfigurasi secret, database, dan CORS matang.

## Dokumentasi

Mulai dari index dokumentasi:

- [docs/README.md](docs/README.md)

Dokumen portfolio:

- [Project Status](docs/PROJECT_STATUS.md)
- [Demo Script](docs/DEMO_SCRIPT.md)
- [Screenshot Guide](docs/SCREENSHOT_GUIDE.md)
- [Dev Data Cleanup](docs/DEV_DATA_CLEANUP.md)
- [GitHub Repository Copy](docs/GITHUB_REPOSITORY_COPY.md)
- [LinkedIn Post](docs/LINKEDIN_POST.md)
- [LinkedIn Final Post](docs/LINKEDIN_FINAL_POST.md)
- [Video Demo Outline](docs/VIDEO_DEMO_OUTLINE.md)
- [Video Recording Checklist](docs/VIDEO_RECORDING_CHECKLIST.md)
- [Video Demo Status](docs/videos/README.md)
- [Portfolio Summary](docs/PORTFOLIO_SUMMARY.md)
- [Portfolio Checklist](docs/PORTFOLIO_CHECKLIST.md)
- [Publish Ready Copy](docs/PUBLISH_READY_COPY.md)

## Screenshots

Screenshot portfolio ditempatkan di `docs/screenshots/`. README menampilkan beberapa screenshot utama yang sudah tersedia; daftar lengkap dan status pending ada di [docs/screenshots/README.md](docs/screenshots/README.md).

### Mode Chooser

![Mode Chooser](docs/screenshots/01-mode-chooser.png)

### Admin Dashboard

![Admin Dashboard](docs/screenshots/06-admin-dashboard.png)

### Local Demo Admin

![Local Demo Admin](docs/screenshots/03-local-admin-dashboard.png)

### Data Aset Admin

![Data Aset Admin](docs/screenshots/08-admin-assets.png)

### Pengajuan Peminjaman Admin

![Pengajuan Peminjaman Admin](docs/screenshots/10-admin-borrowing-pending.png)

### Verifikasi Pengembalian Admin

![Verifikasi Pengembalian Admin](docs/screenshots/11-admin-return-verification.png)

### Laporan Inventory

![Laporan Inventory](docs/screenshots/12-admin-inventory-report.png)

### Form Peminjaman dan Date Picker

![Form Peminjaman dan Date Picker](docs/screenshots/15-member-borrowing-form-date-picker.png)

### Form Pengembalian dan Date Picker

![Form Pengembalian dan Date Picker](docs/screenshots/18-member-return-request-date-picker.png)

### Notifikasi Member

![Notifikasi Member](docs/screenshots/19-member-notifications.png)

### Duplicate Borrowing

![Duplicate Borrowing](docs/screenshots/16-member-duplicate-borrowing-popup.png)

### Server Tidak Dapat Dijangkau

![Server Tidak Dapat Dijangkau](docs/screenshots/20-error-server-unreachable.png)

### Sesi Berakhir

![Sesi Berakhir](docs/screenshots/21-error-session-ended.png)

Panduan lengkap pengambilan screenshot ada di [docs/SCREENSHOT_GUIDE.md](docs/SCREENSHOT_GUIDE.md).

## Video Demo

Video demo 3-5 menit direncanakan dengan nama `kelotra-demo-3min.mp4`, tetapi belum direkam dan belum tersedia di repository. Status video dan rencana upload eksternal dicatat di [docs/videos/README.md](docs/videos/README.md).

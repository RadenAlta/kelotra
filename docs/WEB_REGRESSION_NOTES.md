# Web Regression Notes Kelotra

Dokumen ini mencatat hasil Phase 2D-2: manual UI regression dan stabilisasi loading Web.

## Hasil Eksekusi

- Web/Wasm berhasil menampilkan mode chooser.
- Web/JS fallback berhasil dibangun dan dijalankan.
- Local Demo berhasil dibuka, reset dan logout dikonfirmasi.
- Server API Admin berhasil login, membuat/mengubah kategori, membuat/mengubah aset, membuka peminjaman, dan membuka laporan.
- Server API Member berhasil login, menjelajahi aset, membuat pengajuan peminjaman, melihat duplicate borrowing feedback, membuka Peminjaman Saya, dan membuka Notifikasi.
- Date field menampilkan placeholder `dd-MM-yyyy`; validasi format, tanggal invalid, dan due date sebelum tanggal pinjam berhasil diverifikasi manual.

Yang belum diklaim PASS:

- approve-return penuh lewat klik UI;
- return request date field melalui klik UI;
- backend dimatikan lalu tombol Retry;
- Android emulator/device;
- iOS.

## Ringkasan Loading

- Web/Wasm development berhasil dimuat di `http://127.0.0.1:8080`.
- Web/JS fallback berhasil dimuat melalui `:app:webApp:jsBrowserDevelopmentRun`.
- Saat port `8080` dan `8081` sudah dipakai, Gradle Webpack dev server otomatis memakai port berikutnya, misalnya `8082`.
- Backend development pada Phase 2D-2 dikonfigurasi untuk CORS `8080` dan `8081`. Jika fallback JS pindah ke `8082`, Server API akan menampilkan popup "Server tidak dapat dijangkau" sampai origin itu ditambahkan ke `CORS_ALLOWED_ORIGINS`.

## Cara Menjalankan Backend Lokal

```powershell
docker compose up -d postgres

$env:APP_ENV="development"
$env:SERVER_PORT="8091"
$env:POSTGRES_HOST="127.0.0.1"
$env:POSTGRES_PORT="5432"
$env:CORS_ALLOWED_ORIGINS="http://localhost:8080,http://127.0.0.1:8080,http://localhost:8081,http://127.0.0.1:8081"
$env:JWT_SECRET="<secret-lokal-minimal-32-karakter>"

.\gradlew.bat :server:run --console=plain --stacktrace
```

Verifikasi:

```powershell
Invoke-RestMethod http://127.0.0.1:8091/health
Invoke-RestMethod http://127.0.0.1:8091/health/db
```

## Cara Menjalankan Web/Wasm

```powershell
.\gradlew.bat :app:webApp:wasmJsBrowserDevelopmentRun --console=plain --stacktrace
```

Target demo utama tetap Web/Wasm. Pada Phase 2D-2, mode chooser dapat dimuat dan tampil stabil.

Warning yang masih muncul pada build/dev Webpack:

- `Critical dependency: the request of a dependency is an expression`

Warning ini berasal dari generated Kotlin/Compose Webpack bundle dan tidak memblokir loading UI.

## Cara Menjalankan Fallback Web JS

```powershell
.\gradlew.bat :app:webApp:jsBrowserDevelopmentRun --console=plain --stacktrace
```

Jika port `8080` sudah dipakai oleh Wasm, fallback JS dapat berjalan di `8081`. Jika `8081` juga sudah dipakai, dev server dapat pindah ke `8082`.

Untuk memakai Server API pada port selain `8080` dan `8081`, tambahkan origin tersebut ke `CORS_ALLOWED_ORIGINS` sebelum menjalankan server.

## Troubleshooting CORS

Gejala:

- Login Server API gagal.
- Popup menampilkan "Server tidak dapat dijangkau".
- Backend sehat, tetapi Web berjalan dari port baru seperti `8082`.

Solusi:

```powershell
$env:CORS_ALLOWED_ORIGINS="http://localhost:8080,http://127.0.0.1:8080,http://localhost:8081,http://127.0.0.1:8081,http://localhost:8082,http://127.0.0.1:8082"
```

Jalankan ulang server Ktor setelah mengubah environment.

## Troubleshooting Server Mati

Jika backend mati atau tidak dapat dijangkau, Server API mode seharusnya menampilkan pesan Indonesia "Server tidak dapat dijangkau" dan tidak menampilkan stack trace/token/raw response.

Local Demo tetap dapat dipakai tanpa backend karena masih memakai `InMemoryInventoryRepository` dan local persistence.

## Troubleshooting Browser Loading Timeout

Pada Compose Multiplatform Web, UI dirender melalui surface Compose sehingga inspeksi DOM tidak selalu stabil untuk manual automation. Saat DOM snapshot timeout atau tidak representatif, gunakan screenshot dan interaksi visual.

Audit Phase 2D-2 tidak menemukan loop startup, infinite recomposition, atau remote session restore berulang pada root app. Timeout sebelumnya lebih mungkin terjadi karena kombinasi bundle development Compose/Wasm dan pendekatan inspeksi DOM, bukan karena loop aplikasi.

## Android Emulator

Build Android tetap memakai:

```powershell
.\gradlew.bat :app:androidApp:assembleDebug --console=plain --stacktrace
```

Jika backend dijalankan di laptop pada port `8091`, Android emulator memakai:

```text
http://10.0.2.2:8091
```

Manual Android hanya boleh ditandai PASS setelah APK benar-benar dijalankan pada emulator/device.

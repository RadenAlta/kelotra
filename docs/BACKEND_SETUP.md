# Backend Setup Kelotra

Dokumen ini menjelaskan setup backend Kelotra sampai Backend Phase 2C-2. Client Android/Web masih memakai local demo repository dan belum diarahkan ke API.

## Status Modul Server

Modul `:server` adalah aplikasi Ktor JVM dengan Netty.

- Entry point: `server/src/main/kotlin/com/kelotra/app/Application.kt`
- Main class Gradle: `com.kelotra.app.ApplicationKt`
- Package backend: `com.kelotra.app.server`
- Endpoint aktif:
  - `GET /`
  - `GET /health`
  - `GET /health/db`
  - `POST /api/v1/auth/login`
  - `GET /api/v1/auth/me`
  - `GET /api/v1/categories`
  - `POST /api/v1/categories`
  - `PUT /api/v1/categories/{id}`
  - `DELETE /api/v1/categories/{id}`
  - `GET /api/v1/assets`
  - `GET /api/v1/assets/{id}`
  - `POST /api/v1/assets`
  - `PUT /api/v1/assets/{id}`
  - `DELETE /api/v1/assets/{id}`
  - `GET /api/v1/borrowings`
  - `GET /api/v1/borrowings/me`
  - `GET /api/v1/borrowings/{id}`
  - `POST /api/v1/borrowings`
  - `POST /api/v1/borrowings/{id}/approve`
  - `POST /api/v1/borrowings/{id}/reject`
  - `POST /api/v1/borrowings/{id}/return-request`
  - `POST /api/v1/borrowings/{id}/verify-return`
  - `GET /api/v1/notifications`
  - `POST /api/v1/notifications/{id}/read`
  - `GET /api/v1/reports/dashboard`
  - `GET /api/v1/reports/inventory`

## Dependency Server

Dependency baru hanya ditambahkan ke modul `:server`.

- Ktor Content Negotiation dan Ktor Jackson: response/request JSON standar tanpa menyentuh client KMP.
- Ktor Status Pages: error response konsisten dan aman.
- Exposed JDBC 1.3.1: transaction boundary Kotlin yang ringan dan cocok untuk Ktor.
- PostgreSQL JDBC 42.7.12: driver resmi PostgreSQL.
- HikariCP 7.1.0: connection pool produksi yang umum dipakai di JVM.
- Flyway Core dan Flyway PostgreSQL 12.10.0: migration runner saat server startup.
- Ktor CORS 3.5.0: plugin resmi Ktor untuk mengizinkan browser Web memanggil API dengan header Authorization.
- Ktor Auth dan Ktor Auth JWT 3.5.0: authentication plugin resmi Ktor, versi sama dengan Ktor server.
- jBCrypt 0.4: BCrypt password verification di JVM.

Kelotra memilih Exposed dibanding jOOQ untuk phase ini karena lebih sederhana untuk portofolio mahasiswa, mudah dipahami pada project Kotlin/Ktor, tidak membutuhkan code generation, dan cukup untuk CRUD serta transaksi stok pada Phase 2B.

Phase 2C-2 hanya menambahkan dependency server untuk CORS. Tidak ada dependency client KMP yang ditambahkan.

## Environment

Buat file `.env` lokal dari template:

```powershell
Copy-Item .env.example .env
```

Jangan commit `.env`. `.gitignore` sudah mengabaikan `.env`, `.env.local`, dan `.env.*.local`.

Variable utama:

- `APP_ENV`
- `SERVER_HOST`
- `SERVER_PORT`
- `POSTGRES_HOST`
- `POSTGRES_PORT`
- `POSTGRES_DB`
- `POSTGRES_USER`
- `POSTGRES_PASSWORD`
- `POSTGRES_POOL_SIZE`
- `JWT_SECRET`
- `JWT_ISSUER`
- `JWT_AUDIENCE`
- `JWT_REALM`
- `JWT_EXPIRES_IN_MINUTES`
- `CORS_ALLOWED_ORIGINS`
- `CORS_ALLOW_CREDENTIALS`

`JWT_SECRET` wajib minimal 32 karakter. Jangan memakai secret production yang sama dengan development.

Contoh membuat secret lokal PowerShell:

```powershell
[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(48))
```

`CORS_ALLOWED_ORIGINS` adalah list comma-separated. Untuk Web development lokal:

```text
CORS_ALLOWED_ORIGINS=http://localhost:8080,http://127.0.0.1:8080,http://localhost:8081,http://127.0.0.1:8081
CORS_ALLOW_CREDENTIALS=false
```

Android native tidak membutuhkan CORS, tetapi Web browser membutuhkannya saat memanggil API lintas origin. Jangan gunakan wildcard `*` untuk production.

## Menjalankan PostgreSQL Lokal

```powershell
docker compose up -d postgres
docker compose ps
```

Docker Compose hanya menyiapkan PostgreSQL. Migration tidak lagi bergantung pada folder Docker init.

Lokasi source migration:

```text
server/db/migrations
```

Saat build/run, Gradle mengemas folder tersebut ke classpath:

```text
classpath:migrations
```

Flyway selalu membaca `classpath:migrations`, sehingga aman untuk `:server:run`, fat jar, Windows, dan deployment. Jangan mengaktifkan lokasi filesystem kedua untuk migration.

Untuk menambah migration baru, tambahkan file SQL baru di `server/db/migrations` dengan urutan versi berikutnya:

```text
005_nama_migration.sql
```

Jangan mengubah ulang `001_initial_schema.sql`, `002_borrowing_lifecycle_mvp.sql`, `003_borrowing_workflow_indexes.sql`, atau `004_auth_password_hashes.sql` setelah database lokal sudah mencatat version tersebut.

Cara cek Flyway history:

```powershell
$db = (Select-String -Path .env -Pattern '^POSTGRES_DB=').Line.Split('=',2)[1]
$user = (Select-String -Path .env -Pattern '^POSTGRES_USER=').Line.Split('=',2)[1]
docker exec kelotra-postgres psql -U $user -d $db -c "select installed_rank, version, description, success from flyway_schema_history order by installed_rank;"
```

Jika schema lokal sudah berada di version tertentu, cukup jalankan server dengan migration terbaru tersedia di `server/db/migrations`. Flyway akan menjalankan hanya migration yang versinya lebih baru.

Seed data development tetap manual:

```powershell
Get-Content .env | ForEach-Object {
  if ($_ -match '^\s*([^#][^=]+)=(.*)$') {
    [Environment]::SetEnvironmentVariable($matches[1].Trim(), $matches[2].Trim(), 'Process')
  }
}
Get-Content server/db/seeds/001_dev_seed.sql | docker exec -i kelotra-postgres psql -U $env:POSTGRES_USER -d $env:POSTGRES_DB
```

Seed berisi 1 Admin, 2 Member, kategori aset, Stand Mic, Kabel Roll, Proyektor Epson, Kursi Lipat, dan Banner Event.

## Menjalankan Ktor Server

Jalankan lewat Gradle:

```powershell
$env:SERVER_PORT="8091"
$env:JWT_SECRET="<secret-lokal-minimal-32-karakter>"
.\gradlew.bat :server:run
```

Atau jalankan fat jar setelah build:

```powershell
$env:SERVER_PORT="8091"
$env:JWT_SECRET="<secret-lokal-minimal-32-karakter>"
& "C:\Users\raden\.gradle\jdks\amazon_com_inc_-21-amd64-windows.2\bin\java.exe" -jar server\build\libs\server-all.jar
```

Health check:

```powershell
Invoke-WebRequest http://127.0.0.1:8091/health -UseBasicParsing
Invoke-WebRequest http://127.0.0.1:8091/health/db -UseBasicParsing
```

## JWT Login

Kredensial development lokal:

- Admin: `admin@kelotra.local` / `Kelotra123!`
- Member: `nadia@kelotra.local` / `Kelotra123!`

Kredensial ini hanya untuk local development/demo dan tidak boleh digunakan pada production.

Contoh login:

```powershell
$base = "http://127.0.0.1:8091"
$login = Invoke-RestMethod "$base/api/v1/auth/login" `
  -Method POST `
  -ContentType "application/json" `
  -Body '{"email":"admin@kelotra.local","password":"Kelotra123!"}'

$token = $login.token
$headers = @{Authorization = "Bearer $token"}
Invoke-RestMethod "$base/api/v1/auth/me" -Headers $headers
```

Gunakan `$headers` untuk endpoint protected:

```powershell
Invoke-RestMethod "$base/api/v1/categories" -Headers $headers
Invoke-RestMethod "$base/api/v1/reports/dashboard" -Headers $headers
Invoke-RestMethod "$base/api/v1/reports/inventory" -Headers $headers
```

Member tidak boleh mengakses Reports API dan akan mendapat `403`.

Contoh preflight CORS:

```powershell
Invoke-WebRequest "$base/api/v1/reports/dashboard" `
  -Method OPTIONS `
  -Headers @{
    Origin = "http://localhost:8080"
    "Access-Control-Request-Method" = "GET"
    "Access-Control-Request-Headers" = "Authorization, Content-Type"
  } `
  -UseBasicParsing
```

## Development Actor Fallback

Endpoint role-protected tetap mendukung actor development sementara dan hanya aktif saat:

```text
APP_ENV=development
```

Gunakan header:

```text
X-Kelotra-Dev-User-Id: <uuid user seed>
```

UUID seed:

- Admin: `00000000-0000-0000-0000-000000000001`
- Member: `00000000-0000-0000-0000-000000000002`
- Member kedua: `00000000-0000-0000-0000-000000000003`

Role selalu dibaca dari tabel `users`, bukan dari header role. Jika header hilang atau user tidak ditemukan, server mengembalikan `401`. Jika role tidak sesuai endpoint, server mengembalikan `403`.

Prioritas actor:

1. `Authorization: Bearer <jwt-token>` valid.
2. `X-Kelotra-Dev-User-Id` hanya saat `APP_ENV=development`.

Pada production, dev actor header ditolak/diabaikan dan semua protected endpoint wajib memakai JWT valid. Fallback ini wajib dihapus sebelum production release.

## Build dan Test

```powershell
.\gradlew.bat :server:test --console=plain --stacktrace
.\gradlew.bat :server:build --console=plain --stacktrace
```

## Verifikasi Workflow Phase 2B

Setelah server berjalan di `8091`, gunakan header development:

```powershell
$base = "http://127.0.0.1:8091"
$adminHeaders = @{"X-Kelotra-Dev-User-Id"="00000000-0000-0000-0000-000000000001"}
$memberHeaders = @{"X-Kelotra-Dev-User-Id"="00000000-0000-0000-0000-000000000002"}
```

Cek endpoint dasar:

```powershell
Invoke-WebRequest "$base/health" -UseBasicParsing
Invoke-WebRequest "$base/health/db" -UseBasicParsing
Invoke-WebRequest "$base/api/v1/categories?page=1&pageSize=2" -Headers $memberHeaders -UseBasicParsing
Invoke-WebRequest "$base/api/v1/assets?page=1&pageSize=2" -Headers $memberHeaders -UseBasicParsing
Invoke-WebRequest "$base/api/v1/borrowings?page=1&pageSize=2" -Headers $adminHeaders -UseBasicParsing
Invoke-WebRequest "$base/api/v1/notifications?page=1&pageSize=2" -Headers $memberHeaders -UseBasicParsing
```

Workflow yang perlu tetap lolos setelah Phase 2C-2:

- Member membuat borrowing baru: status `PENDING`, stok belum berkurang.
- Duplicate borrowing aktif untuk aset dan member yang sama mengembalikan `409 ACTIVE_BORROWING_EXISTS`.
- Admin approve borrowing: status menjadi `APPROVED/BORROWED`, stok tersedia berkurang.
- Approve kedua pada borrowing yang sama mengembalikan `409`.
- Member mengajukan return: status menjadi `RETURN_REQUESTED`.
- Duplicate return request mengembalikan `409 ACTIVE_RETURN_EXISTS`.
- Admin verify return `GOOD`: stok tersedia bertambah.
- Admin verify return `DAMAGED`: stok tersedia tidak bertambah dan kondisi aset menjadi `DAMAGED`.
- Admin verify return `LOST`: stok tersedia tidak bertambah dan total quantity berkurang.
- Delete aset dengan borrowing aktif mengembalikan `409`.

## Catatan Keamanan

- Password database tidak ditulis ke source code.
- Password tidak dikirim pada API response.
- Error response tidak menampilkan stack trace, SQL query mentah, connection string, atau detail internal server.
- Local demo repository client tetap ada dan belum dihubungkan ke backend.
- JWT secret wajib dari environment dan tidak dilog.
- Header actor development hanya fallback untuk `APP_ENV=development`.
- Refresh token, password reset, dan integrasi client belum dibuat.

## Catatan Client API Foundation

Client Phase 2C-3 menambahkan fondasi Ktor Client di `:app:shared`, tetapi default aplikasi tetap `LOCAL_DEMO`.

Base URL development client:

- Web/Desktop/iOS simulator: `http://127.0.0.1:8091`
- Android emulator: `http://10.0.2.2:8091`
- Android/iOS device fisik: gunakan override ke IP LAN laptop, misalnya `http://192.168.x.x:8091`

Detail dependency, session storage, error mapping, dan batasan phase ini ada di `docs/CLIENT_API_FOUNDATION.md`.

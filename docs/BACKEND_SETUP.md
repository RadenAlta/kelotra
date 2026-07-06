# Backend Setup Kelotra

Dokumen ini menjelaskan setup backend Kelotra sampai Backend Phase 2B. Client Android/Web masih memakai local demo repository dan belum diarahkan ke API.

## Status Modul Server

Modul `:server` adalah aplikasi Ktor JVM dengan Netty.

- Entry point: `server/src/main/kotlin/com/kelotra/app/Application.kt`
- Main class Gradle: `com.kelotra.app.ApplicationKt`
- Package backend: `com.kelotra.app.server`
- Endpoint aktif:
  - `GET /`
  - `GET /health`
  - `GET /health/db`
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

## Dependency Server

Dependency baru hanya ditambahkan ke modul `:server`.

- Ktor Content Negotiation dan Ktor Jackson: response/request JSON standar tanpa menyentuh client KMP.
- Ktor Status Pages: error response konsisten dan aman.
- Exposed JDBC 1.3.1: transaction boundary Kotlin yang ringan dan cocok untuk Ktor.
- PostgreSQL JDBC 42.7.12: driver resmi PostgreSQL.
- HikariCP 7.1.0: connection pool produksi yang umum dipakai di JVM.
- Flyway Core dan Flyway PostgreSQL 12.10.0: migration runner saat server startup.

Kelotra memilih Exposed dibanding jOOQ untuk phase ini karena lebih sederhana untuk portofolio mahasiswa, mudah dipahami pada project Kotlin/Ktor, tidak membutuhkan code generation, dan cukup untuk CRUD serta transaksi stok pada Phase 2B.

Phase 2B tidak menambahkan dependency baru. Workflow borrowing memakai Ktor, Exposed JDBC transaction runner, PostgreSQL JDBC, HikariCP, dan Flyway yang sudah dipasang pada Phase 2A.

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
004_nama_migration.sql
```

Jangan mengubah ulang `001_initial_schema.sql`, `002_borrowing_lifecycle_mvp.sql`, atau `003_borrowing_workflow_indexes.sql` setelah database lokal sudah mencatat version tersebut.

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
.\gradlew.bat :server:run
```

Atau jalankan fat jar setelah build:

```powershell
$env:SERVER_PORT="8091"
& "C:\Users\raden\.gradle\jdks\amazon_com_inc_-21-amd64-windows.2\bin\java.exe" -jar server\build\libs\server-all.jar
```

Health check:

```powershell
Invoke-WebRequest http://127.0.0.1:8091/health -UseBasicParsing
Invoke-WebRequest http://127.0.0.1:8091/health/db -UseBasicParsing
```

## Development Actor

JWT production belum dibuat. Endpoint role-protected memakai actor development sementara dan hanya aktif saat:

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

Workflow yang perlu tetap lolos sebelum Phase 2C:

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
- JWT production belum dibuat; header actor development hanya untuk `APP_ENV=development`.

# Backend Phase 2A

Phase 2A membuat backend Ktor terhubung ke PostgreSQL dan mengaktifkan API Categories serta Assets. Client Android/Web belum dihubungkan ke backend.

## Dependency yang Ditambahkan

Semua dependency hanya ada di modul `:server`.

- `ktor-server-content-negotiation`: mengaktifkan response/request JSON.
- `ktor-serialization-jackson`: serializer JSON untuk DTO Kotlin.
- `ktor-server-status-pages`: error response konsisten.
- `exposed-jdbc`: transaction boundary database.
- `postgresql`: driver JDBC PostgreSQL.
- `HikariCP`: connection pool.
- `flyway-core`: migration runner.
- `flyway-database-postgresql`: dukungan PostgreSQL untuk Flyway versi baru.

## Pilihan Database Access Layer

Kelotra memilih Exposed + PostgreSQL JDBC + Flyway.

Alasan:

- Lebih ringan dan mudah dipelajari daripada jOOQ untuk project portofolio.
- Cocok dengan Ktor dan Kotlin.
- Tidak membutuhkan code generation.
- Cukup untuk CRUD dan transaksi stok pada Phase 2B.
- Tetap memungkinkan query SQL terparameter di repository ketika perlu kontrol penuh.

## Menjalankan PostgreSQL

```powershell
Copy-Item .env.example .env
docker compose up -d postgres
docker compose ps
```

Pastikan `.env` berisi nilai lokal untuk `POSTGRES_DB`, `POSTGRES_USER`, dan `POSTGRES_PASSWORD`.

## Menjalankan Migration

Migration dijalankan otomatis saat server startup melalui Flyway.

Lokasi source migration:

```text
server/db/migrations
```

Lokasi runtime Flyway:

```text
classpath:migrations
```

Gradle task `processResources` mengemas file SQL dari `server/db/migrations` ke classpath `migrations/`. Dengan cara ini `.\gradlew.bat :server:run` tetap aman walaupun working directory proses berada di modul `server`, dan fat jar juga memakai migration yang sama.

Jangan mengaktifkan `filesystem:server/db/migrations` sebagai lokasi Flyway. Path itu bergantung working directory dan dapat berubah menjadi `server/server/db/migrations` saat `:server:run`.

Cara menambah migration baru:

```text
server/db/migrations/003_nama_perubahan.sql
```

Jangan membuat migration kosong. Jangan mengubah ulang migration 001 atau 002 jika database lokal sudah mencatat version tersebut.

Cara cek Flyway history:

```powershell
$db = (Select-String -Path .env -Pattern '^POSTGRES_DB=').Line.Split('=',2)[1]
$user = (Select-String -Path .env -Pattern '^POSTGRES_USER=').Line.Split('=',2)[1]
docker exec kelotra-postgres psql -U $user -d $db -c "select installed_rank, version, description, success from flyway_schema_history order by installed_rank;"
```

Seed data development tetap manual:

```powershell
Get-Content .env | ForEach-Object {
  if ($_ -match '^\s*([^#][^=]+)=(.*)$') {
    [Environment]::SetEnvironmentVariable($matches[1].Trim(), $matches[2].Trim(), 'Process')
  }
}

Get-Content server/db/seeds/001_dev_seed.sql | docker exec -i kelotra-postgres psql -U $env:POSTGRES_USER -d $env:POSTGRES_DB
```

## Menjalankan Server pada Port 8091

```powershell
Get-Content .env | ForEach-Object {
  if ($_ -match '^\s*([^#][^=]+)=(.*)$') {
    [Environment]::SetEnvironmentVariable($matches[1].Trim(), $matches[2].Trim(), 'Process')
  }
}

$env:SERVER_PORT="8091"
.\gradlew.bat :server:run
```

Health check:

```powershell
Invoke-WebRequest http://127.0.0.1:8091/health -UseBasicParsing
Invoke-WebRequest http://127.0.0.1:8091/health/db -UseBasicParsing
```

## Development Actor Header

JWT belum dibuat. Gunakan header development:

```text
X-Kelotra-Dev-User-Id: <uuid user seed>
```

Actor seed:

- Admin: `00000000-0000-0000-0000-000000000001`
- Member: `00000000-0000-0000-0000-000000000002`

Header ini hanya aktif saat `APP_ENV=development`. Role diambil dari database, bukan dari header.

## Contoh Test Categories API

```powershell
$base = "http://127.0.0.1:8091"
$admin = "00000000-0000-0000-0000-000000000001"
$member = "00000000-0000-0000-0000-000000000002"

Invoke-WebRequest "$base/api/v1/categories" `
  -Headers @{"X-Kelotra-Dev-User-Id"=$member} `
  -UseBasicParsing

Invoke-WebRequest "$base/api/v1/categories" `
  -Method POST `
  -Headers @{"X-Kelotra-Dev-User-Id"=$admin} `
  -ContentType "application/json" `
  -Body '{"name":"Dokumentasi","description":"Peralatan dokumentasi","iconName":"camera"}' `
  -UseBasicParsing
```

Member mencoba create category:

```powershell
Invoke-WebRequest "$base/api/v1/categories" `
  -Method POST `
  -Headers @{"X-Kelotra-Dev-User-Id"=$member} `
  -ContentType "application/json" `
  -Body '{"name":"Tidak Boleh"}' `
  -SkipHttpErrorCheck `
  -UseBasicParsing
```

Expected: `403 FORBIDDEN`.

## Contoh Test Assets API

```powershell
Invoke-WebRequest "$base/api/v1/assets?page=1&pageSize=20" `
  -Headers @{"X-Kelotra-Dev-User-Id"=$member} `
  -UseBasicParsing

Invoke-WebRequest "$base/api/v1/assets" `
  -Method POST `
  -Headers @{"X-Kelotra-Dev-User-Id"=$admin} `
  -ContentType "application/json" `
  -Body '{
    "name":"Tripod Kamera",
    "assetCode":"AST-900",
    "categoryId":"10000000-0000-0000-0000-000000000001",
    "totalQuantity":3,
    "availableQuantity":3,
    "condition":"GOOD",
    "location":"Gudang Media",
    "description":"Tripod untuk dokumentasi"
  }' `
  -UseBasicParsing
```

Validasi stok:

```powershell
Invoke-WebRequest "$base/api/v1/assets" `
  -Method POST `
  -Headers @{"X-Kelotra-Dev-User-Id"=$admin} `
  -ContentType "application/json" `
  -Body '{
    "name":"Aset Tidak Valid",
    "assetCode":"AST-901",
    "categoryId":"10000000-0000-0000-0000-000000000001",
    "totalQuantity":1,
    "availableQuantity":2,
    "condition":"GOOD"
  }' `
  -SkipHttpErrorCheck `
  -UseBasicParsing
```

Expected: `400 VALIDATION_ERROR`.

## Keterbatasan Phase 2A

- JWT production belum dibuat.
- Android/Web/Desktop/iOS belum terhubung ke API.
- Borrowing dan Return API belum diimplementasikan.
- Delete aset belum memblokir borrowing aktif karena workflow borrowing server belum aktif.
- Seed data tidak otomatis dijalankan di production.
- Pengembalian parsial belum didukung pada rancangan Phase 2B.

## Belum Boleh Dilakukan Sebelum Phase 2B

- Jangan menghapus `InMemoryInventoryRepository`.
- Jangan mengganti local persistence client.
- Jangan menghubungkan client KMP ke backend.
- Jangan menambahkan JWT setengah matang.
- Jangan mengimplementasikan transaksi stok borrowing tanpa test integrasi.
- Jangan menjalankan seed development otomatis di production.

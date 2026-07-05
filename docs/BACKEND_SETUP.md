# Backend Setup Kelotra

Dokumen ini menjelaskan Backend Phase 1 untuk Kelotra. Phase ini hanya menyiapkan fondasi Ktor dan PostgreSQL. Aplikasi Android/Web belum diarahkan ke API dan local demo repository tetap dipertahankan.

## Status Modul Server

Modul `:server` saat ini adalah aplikasi Ktor JVM dengan Netty.

- Entry point: `server/src/main/kotlin/com/kelotra/app/Application.kt`
- Main class Gradle: `com.kelotra.app.ApplicationKt`
- Package backend baru: `com.kelotra.app.server`
- Endpoint aktif:
  - `GET /`
  - `GET /health`

Tidak ada dependency baru pada phase ini. Endpoint `/health` mengembalikan JSON dengan `respondText`, sehingga belum membutuhkan dependency content negotiation atau serialization.

## Struktur Backend

Struktur yang disiapkan:

```text
server/src/main/kotlin/com/kelotra/app/server/
  auth/
  config/
  database/
  dto/
  model/
  repository/
  route/
  service/
server/db/migrations/
server/db/seeds/
```

Peran folder:

- `auth`: konteks user terautentikasi dan rancangan auth phase berikutnya.
- `config`: konfigurasi server dari environment.
- `database`: konfigurasi koneksi database dari environment.
- `dto`: response/request DTO API.
- `model`: enum/domain model backend.
- `repository`: kontrak akses data.
- `route`: Ktor routes.
- `service`: business service layer.

## Environment

File `.env.example` tersedia sebagai template. Buat file `.env` lokal berdasarkan template tersebut:

```powershell
Copy-Item .env.example .env
```

Isi nilai lokal di `.env`. Jangan commit `.env`.

`.gitignore` sudah mengabaikan:

```text
.env
.env.local
.env.*.local
```

Variable utama:

- `APP_ENV`
- `SERVER_HOST`
- `SERVER_PORT`
- `POSTGRES_HOST`
- `POSTGRES_PORT`
- `POSTGRES_DB`
- `POSTGRES_USER`
- `POSTGRES_PASSWORD`
- `PGADMIN_EMAIL`
- `PGADMIN_PASSWORD`

## Menjalankan PostgreSQL Lokal

1. Pastikan Docker Desktop berjalan.
2. Buat `.env` dari `.env.example`.
3. Jalankan PostgreSQL:

```powershell
docker compose up -d postgres
```

4. Cek status:

```powershell
docker compose ps
```

Migration `server/db/migrations/001_initial_schema.sql` akan dijalankan otomatis saat volume PostgreSQL pertama kali dibuat. Jika volume sudah pernah dibuat, migration di folder init tidak otomatis dijalankan ulang.

Untuk reset database development lokal:

```powershell
docker compose down -v
docker compose up -d postgres
```

## pgAdmin Opsional

pgAdmin tidak wajib. Jika ingin menjalankannya:

```powershell
docker compose --profile tools up -d pgadmin
```

Buka `http://localhost:5050`, lalu login memakai nilai lokal dari `.env`.

## Seed Data Development

Seed SQL disediakan di:

```text
server/db/seeds/001_dev_seed.sql
```

Seed ini berisi:

- 1 Admin
- 2 Member
- Kategori aset
- Stand Mic
- Kabel Roll
- Proyektor Epson
- Kursi Lipat
- Banner Event

Jalankan seed secara manual setelah database aktif:

```powershell
Get-Content server/db/seeds/001_dev_seed.sql | docker exec -i kelotra-postgres psql -U $env:POSTGRES_USER -d $env:POSTGRES_DB
```

Alternatif praktis: buka pgAdmin atau client SQL lokal, lalu jalankan isi `server/db/seeds/001_dev_seed.sql`.

## Menjalankan Ktor Server

Jalankan server:

```powershell
.\gradlew.bat :server:run
```

Jika ingin memakai port lain:

```powershell
$env:SERVER_PORT="8090"
.\gradlew.bat :server:run
```

Health check:

```powershell
Invoke-WebRequest http://127.0.0.1:8080/health -UseBasicParsing
```

Response:

```json
{"status":"ok","service":"kelotra-server"}
```

## Build dan Test

```powershell
.\gradlew.bat :server:test --console=plain --stacktrace
.\gradlew.bat :server:build --console=plain --stacktrace
```

## Catatan Kompatibilitas

- Tidak ada dependency baru pada phase ini.
- PostgreSQL berjalan lewat Docker Compose, bukan dependency Gradle.
- Ktor tetap memakai dependency yang sudah tersedia di katalog Gradle.
- Android/Web belum membaca API, sehingga UI dan local persistence tidak berubah.

## Backend Phase 2 yang Aman

Urutan yang disarankan:

1. Tambahkan dependency database secara eksplisit, misalnya Exposed atau jOOQ plus PostgreSQL JDBC, setelah dipilih dan didokumentasikan.
2. Tambahkan migration runner, misalnya Flyway, agar migration tidak bergantung pada Docker init folder.
3. Implement repository PostgreSQL berdampingan dengan repository in-memory server test.
4. Tambahkan auth demo berbasis session/token lokal server, lalu baru JWT sungguhan.
5. Implement endpoint assets dan categories terlebih dahulu.
6. Tambahkan borrowings/return workflow dengan transaksi database.
7. Tambahkan integration test API.
8. Baru buat client API repository di shared module sebagai pilihan, tanpa menghapus local demo mode.

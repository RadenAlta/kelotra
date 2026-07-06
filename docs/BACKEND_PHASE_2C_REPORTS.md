# Backend Phase 2C-2 Reports dan CORS

Phase 2C-2 menyiapkan backend Kelotra agar siap dipanggil client Web/Android nanti, tanpa menghubungkan client KMP ke API. Fokus phase ini adalah CORS backend dan Reports API untuk Admin.

## Scope

- Menambahkan CORS pada modul `:server`.
- Mengaktifkan `GET /api/v1/reports/dashboard`.
- Mengaktifkan `GET /api/v1/reports/inventory`.
- Menambahkan read model activity log untuk dashboard.
- Menambahkan test role access, response summary, soft delete, overdue refresh, dan CORS preflight.

Tidak ada migration database baru pada phase ini.

## Dependency Baru

Dependency baru hanya pada modul `:server`:

- `ktor-server-cors`: plugin resmi Ktor, versi sama dengan Ktor server `3.5.0`.

Tidak ada dependency client KMP yang ditambahkan.

## CORS Configuration

Environment:

```text
CORS_ALLOWED_ORIGINS=http://localhost:8080,http://127.0.0.1:8080,http://localhost:8081,http://127.0.0.1:8081
CORS_ALLOW_CREDENTIALS=false
```

Aturan:

- `CORS_ALLOWED_ORIGINS` dibaca sebagai list comma-separated.
- Method yang diizinkan: `GET`, `POST`, `PUT`, `DELETE`, `OPTIONS`.
- Header yang diizinkan: `Authorization`, `Content-Type`, `X-Kelotra-Dev-User-Id`.
- Wildcard `*` tidak boleh dipakai pada production.
- Pada production, origin kosong membuat server gagal startup dengan pesan aman.
- Pada development, server boleh log daftar origin yang diizinkan, tanpa token.
- Android native tidak membutuhkan CORS; Web browser membutuhkannya.

Contoh preflight:

```powershell
$base = "http://127.0.0.1:8091"
Invoke-WebRequest "$base/api/v1/reports/dashboard" `
  -Method OPTIONS `
  -Headers @{
    Origin = "http://localhost:8080"
    "Access-Control-Request-Method" = "GET"
    "Access-Control-Request-Headers" = "Authorization, Content-Type"
  } `
  -UseBasicParsing
```

## Reports Dashboard

Endpoint:

```text
GET /api/v1/reports/dashboard
Authorization: Bearer <admin-token>
```

Role:

- Admin: boleh.
- Member: `403 FORBIDDEN`.
- Token hilang/invalid/expired: `401`.

Definisi angka:

- `totalAssets`: total unit aset aktif, `SUM(assets.total_quantity)`.
- `availableAssets`: total unit tersedia, `SUM(assets.available_quantity)`.
- `borrowedAssets`: `SUM(GREATEST(total_quantity - available_quantity, 0))`.
- `damagedAssets`: total unit aset aktif dengan kondisi `DAMAGED`.
- `lostAssets`: total unit aset aktif dengan kondisi `LOST`.
- `pendingBorrowings`: jumlah borrowing dengan `request_status = PENDING`.
- `activeBorrowings`: jumlah borrowing `APPROVED` dengan status `BORROWED`, `RETURN_REQUESTED`, atau `OVERDUE`.
- `pendingReturns`: jumlah return request `PENDING`.
- `overdueBorrowings`: jumlah borrowing `APPROVED/OVERDUE`.
- `totalCategories`: jumlah kategori aktif.
- `recentActivities`: maksimal 10 activity terbaru, join actor user bila tersedia.
- `assetsByCategory`: agregasi aset aktif per kategori aktif, urut nama kategori.

Dashboard melakukan refresh overdue sebelum menghitung summary.

## Reports Inventory

Endpoint:

```text
GET /api/v1/reports/inventory
Authorization: Bearer <admin-token>
```

Query optional:

- `categoryId`
- `condition`: `GOOD`, `DAMAGED`, `LOST`
- `availability`: `ALL`, `AVAILABLE`, `UNAVAILABLE`

Definisi angka:

- `assetCount`: jumlah baris aset aktif dalam kategori.
- `totalAssets` pada summary: total `assetCount`, bukan total unit.
- `totalQuantity`: total unit aset aktif.
- `availableQuantity`: total unit tersedia.
- `borrowedQuantity`: `SUM(GREATEST(total_quantity - available_quantity, 0))`.
- `damagedQuantity`: total unit aset aktif dengan kondisi `DAMAGED`.
- `lostQuantity`: total unit aset aktif dengan kondisi `LOST`.

Kategori aktif tetap tampil walaupun tidak memiliki aset aktif, dengan nilai `0`. Soft deleted assets dan categories tidak dihitung.

## Contoh PowerShell

Jalankan server:

```powershell
docker compose up -d postgres
$env:SERVER_PORT="8091"
$env:JWT_SECRET="<secret-lokal-minimal-32-karakter>"
.\gradlew.bat :server:run --console=plain
```

Login Admin dan panggil reports:

```powershell
$base = "http://127.0.0.1:8091"
$adminLogin = Invoke-RestMethod "$base/api/v1/auth/login" `
  -Method POST `
  -ContentType "application/json" `
  -Body '{"email":"admin@kelotra.local","password":"Kelotra123!"}'

$adminHeaders = @{Authorization = "Bearer $($adminLogin.token)"}
Invoke-RestMethod "$base/api/v1/reports/dashboard" -Headers $adminHeaders
Invoke-RestMethod "$base/api/v1/reports/inventory" -Headers $adminHeaders
```

Member ditolak:

```powershell
$memberLogin = Invoke-RestMethod "$base/api/v1/auth/login" `
  -Method POST `
  -ContentType "application/json" `
  -Body '{"email":"nadia@kelotra.local","password":"Kelotra123!"}'

$memberHeaders = @{Authorization = "Bearer $($memberLogin.token)"}
Invoke-WebRequest "$base/api/v1/reports/dashboard" -Headers $memberHeaders -SkipHttpErrorCheck -UseBasicParsing
Invoke-WebRequest "$base/api/v1/reports/inventory" -Headers $memberHeaders -SkipHttpErrorCheck -UseBasicParsing
```

Expected: `403 FORBIDDEN`.

## Keterbatasan

- Belum ada export PDF/Excel.
- Belum ada real-time dashboard.
- Belum ada client KMP remote integration.
- Belum ada deployment production.
- Belum ada endpoint public activity log.

# API Contract Kelotra

Base path:

```text
/api/v1
```

Backend Phase 2A sudah mengimplementasikan Health, Categories, dan Assets. Endpoint lain masih kontrak untuk phase berikutnya.

## Development Actor

Sebelum JWT dibuat, endpoint protected memakai header development:

```text
X-Kelotra-Dev-User-Id: <uuid user seed>
```

Mekanisme ini hanya aktif saat `APP_ENV=development`. Server mengambil role dari tabel `users`. Header kosong atau user tidak ditemukan menghasilkan `401`; role tidak sesuai menghasilkan `403`.

## Format Error

```json
{
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Data tidak valid.",
    "details": {}
  }
}
```

Error code Phase 2A:

- `UNAUTHORIZED`
- `FORBIDDEN`
- `NOT_FOUND`
- `VALIDATION_ERROR`
- `CONFLICT`
- `INTERNAL_ERROR`

Response error tidak boleh berisi password, stack trace, SQL query, connection string, atau detail internal server.

## Health

### GET /health

Role: Public

Response `200`:

```json
{
  "status": "ok",
  "service": "kelotra-server"
}
```

### GET /health/db

Role: Public

Response `200`:

```json
{
  "status": "ok",
  "database": "connected"
}
```

Status:

- `200` database terhubung
- `503` database tidak siap atau tidak bisa dihubungi

## Authentication

### POST /api/v1/auth/login

Role: Public

Status kontrak: belum diimplementasikan pada Phase 2A.

Request:

```json
{
  "email": "admin@kelotra.local",
  "password": "string"
}
```

Response `200`:

```json
{
  "user": {
    "id": "uuid",
    "name": "Dimas Arya",
    "email": "admin@kelotra.local",
    "role": "ADMIN"
  },
  "token": "jwt-token-phase-berikutnya"
}
```

### GET /api/v1/auth/me

Role: Admin, Member

Status kontrak: belum diimplementasikan pada Phase 2A.

Response `200`:

```json
{
  "id": "uuid",
  "name": "Nadia Putri",
  "email": "nadia@kelotra.local",
  "role": "MEMBER"
}
```

## Categories

### GET /api/v1/categories

Role: Admin, Member

Response `200`:

```json
[
  {
    "id": "uuid",
    "name": "Audio",
    "description": "Perangkat audio dan kelengkapan suara.",
    "iconName": "audio",
    "assetCount": 1,
    "createdAt": "2026-07-06T00:00:00Z",
    "updatedAt": "2026-07-06T00:00:00Z"
  }
]
```

Aturan bisnis:

- Hanya kategori aktif (`deleted_at IS NULL`) yang ditampilkan.
- `assetCount` menghitung aset aktif.
- Urutan berdasarkan nama kategori.

### POST /api/v1/categories

Role: Admin

Request:

```json
{
  "name": "Dokumentasi",
  "description": "Peralatan dokumentasi kegiatan.",
  "iconName": "camera"
}
```

Response `201`: category detail.

Status:

- `201` berhasil
- `400` nama kosong atau body tidak valid
- `401` actor development tidak valid
- `403` bukan Admin
- `409` nama kategori aktif sudah dipakai secara case-insensitive

Aturan bisnis:

- `name` wajib.
- Nama kategori aktif harus unik case-insensitive.
- Mencatat activity log `CATEGORY_CREATED`.

### PUT /api/v1/categories/{id}

Role: Admin

Request: sama seperti create category.

Response `200`: category detail terbaru.

Status:

- `200` berhasil
- `400` data tidak valid
- `401`
- `403`
- `404` kategori tidak ditemukan atau sudah soft deleted
- `409` nama aktif duplikat

Aturan bisnis:

- Perubahan nama kategori langsung terlihat di asset list melalui join.
- Mencatat activity log `CATEGORY_UPDATED`.

### DELETE /api/v1/categories/{id}

Role: Admin

Response `200`:

```json
{
  "deleted": true
}
```

Status:

- `200` berhasil
- `401`
- `403`
- `404` kategori tidak ditemukan atau sudah soft deleted
- `409` kategori masih dipakai aset aktif

Aturan bisnis:

- Delete memakai soft delete pada `deleted_at`.
- Mencatat activity log `CATEGORY_DELETED`.

## Assets

### GET /api/v1/assets

Role: Admin, Member

Query:

- `search`: nama atau kode aset
- `categoryId`: UUID kategori
- `condition`: `GOOD`, `DAMAGED`, `LOST`
- `availability`: `ALL`, `AVAILABLE`, `UNAVAILABLE`
- `page`: default `1`
- `pageSize`: default `20`, maksimal `100`

Response `200`:

```json
{
  "items": [
    {
      "id": "uuid",
      "name": "Stand Mic",
      "assetCode": "AST-001",
      "categoryId": "uuid",
      "categoryName": "Audio",
      "totalQuantity": 12,
      "availableQuantity": 8,
      "condition": "GOOD",
      "location": "Gudang Event",
      "description": "Stand microphone untuk panggung dan seminar.",
      "createdAt": "2026-07-06T00:00:00Z",
      "updatedAt": "2026-07-06T00:00:00Z"
    }
  ],
  "pagination": {
    "page": 1,
    "pageSize": 20,
    "totalItems": 1,
    "totalPages": 1
  }
}
```

Aturan bisnis:

- Hanya aset aktif (`deleted_at IS NULL`) yang ditampilkan.
- `categoryName` berasal dari join kategori aktif.
- Filter ketersediaan `AVAILABLE` berarti `available_quantity > 0`.
- Filter `UNAVAILABLE` berarti `available_quantity = 0`.

### GET /api/v1/assets/{id}

Role: Admin, Member

Response `200`: asset detail.

Status:

- `200` berhasil
- `401`
- `403`
- `404` aset tidak ditemukan atau sudah soft deleted

### POST /api/v1/assets

Role: Admin

Request:

```json
{
  "name": "Stand Mic",
  "assetCode": "AST-001",
  "categoryId": "uuid",
  "totalQuantity": 12,
  "availableQuantity": 8,
  "condition": "GOOD",
  "location": "Gudang Event",
  "description": "Stand microphone untuk panggung dan seminar."
}
```

Response `201`: asset detail.

Status:

- `201` berhasil
- `400` data tidak valid
- `401`
- `403`
- `409` asset code sudah dipakai

Aturan bisnis:

- `name` wajib.
- `assetCode` wajib dan unik.
- `categoryId` harus kategori aktif.
- `totalQuantity > 0`.
- `availableQuantity >= 0`.
- `availableQuantity <= totalQuantity`.
- Mencatat activity log `ASSET_CREATED`.

### PUT /api/v1/assets/{id}

Role: Admin

Request: sama seperti create asset.

Response `200`: asset detail terbaru.

Status:

- `200` berhasil
- `400` data tidak valid
- `401`
- `403`
- `404` aset tidak ditemukan atau sudah soft deleted
- `409` asset code duplikat

Aturan bisnis:

- `categoryId` harus kategori aktif.
- `availableQuantity` tidak boleh melebihi `totalQuantity`.
- Mencatat activity log `ASSET_UPDATED`.

### DELETE /api/v1/assets/{id}

Role: Admin

Response `200`:

```json
{
  "deleted": true
}
```

Status:

- `200` berhasil
- `401`
- `403`
- `404` aset tidak ditemukan atau sudah soft deleted

Aturan bisnis Phase 2A:

- Delete memakai soft delete pada `deleted_at`.
- Belum memblokir aset dengan borrowing aktif karena Borrowing API belum aktif.
- Repository sudah menyediakan method `hasActiveBorrowing` untuk enforcement Phase 2B.
- Mencatat activity log `ASSET_DELETED`.

## Borrowings

Endpoint Borrowings belum diimplementasikan pada Phase 2A. Kontrak berikut dipakai untuk Phase 2B.

### Lifecycle Borrowing MVP

1. Member mengirim pengajuan:
   - `requestStatus = PENDING`
   - `borrowingStatus = null`
2. Admin menyetujui:
   - `requestStatus = APPROVED`
   - `borrowingStatus = BORROWED`
3. Admin menolak:
   - `requestStatus = REJECTED`
   - `borrowingStatus = null`
4. Member mengajukan pengembalian:
   - `requestStatus = APPROVED`
   - `borrowingStatus = RETURN_REQUESTED`
5. Admin memverifikasi pengembalian:
   - `requestStatus = APPROVED`
   - `borrowingStatus = RETURNED`
6. Melewati due date dan belum dikembalikan:
   - `requestStatus = APPROVED`
   - `borrowingStatus = OVERDUE`

Keterbatasan MVP:

- Pengembalian parsial belum didukung.
- `returnedQuantity` harus sama dengan `borrowings.quantity`.
- `acceptedQuantity` harus sama dengan `borrowings.quantity`.
- Semua unit pada satu pengembalian memakai satu `finalCondition`.

### GET /api/v1/borrowings

Role: Admin

Query: `search`, `requestStatus`, `borrowingStatus`, `page`, `pageSize`.

### GET /api/v1/borrowings/me

Role: Member

Aturan bisnis: Member hanya melihat borrowing miliknya sendiri.

### POST /api/v1/borrowings

Role: Member

Request:

```json
{
  "assetId": "uuid",
  "borrowerName": "Nadia Putri",
  "borrowerContact": "0812-3456-7890",
  "eventName": "Seminar Nasional",
  "quantity": 2,
  "borrowDate": "2026-07-06",
  "dueDate": "2026-07-08",
  "notes": "Untuk panggung utama."
}
```

Aturan bisnis:

- Quantity harus lebih dari 0.
- Quantity tidak boleh melebihi `available_quantity`.
- Status awal mengikuti lifecycle MVP: `PENDING` dan `borrowingStatus = null`.

### POST /api/v1/borrowings/{id}/approve

Role: Admin

Aturan bisnis:

- Hanya borrowing `PENDING` yang bisa disetujui.
- `available_quantity` aset berkurang dalam transaksi yang sama.
- Status menjadi `APPROVED` dan `BORROWED`.

### POST /api/v1/borrowings/{id}/reject

Role: Admin

Request:

```json
{
  "reason": "Bentrok dengan jadwal pemakaian lain."
}
```

Aturan bisnis:

- Alasan penolakan wajib.
- Status menjadi `REJECTED` dan `borrowingStatus = null`.

### POST /api/v1/borrowings/{id}/return-request

Role: Member

Request:

```json
{
  "returnDate": "2026-07-08",
  "returnedQuantity": 2,
  "returnCondition": "GOOD",
  "notes": "Lengkap."
}
```

Aturan bisnis:

- Tidak ada pengembalian parsial pada MVP.
- `returnedQuantity` harus sama dengan quantity borrowing.
- Status menjadi `RETURN_REQUESTED`.

### POST /api/v1/borrowings/{id}/verify-return

Role: Admin

Request:

```json
{
  "acceptedQuantity": 2,
  "finalCondition": "GOOD",
  "notes": "Diterima baik."
}
```

Aturan bisnis:

- Tidak ada penerimaan parsial pada MVP.
- `acceptedQuantity` harus sama dengan quantity borrowing.
- Jika `GOOD`, stok tersedia bertambah.
- Jika `DAMAGED` atau `LOST`, kondisi aset diperbarui.
- Status menjadi `RETURNED`.

## Notifications

### GET /api/v1/notifications

Role: Member

Status kontrak: belum diimplementasikan pada Phase 2A.

### POST /api/v1/notifications/{id}/read

Role: Member

Status kontrak: belum diimplementasikan pada Phase 2A.

## Reports

### GET /api/v1/reports/dashboard

Role: Admin

Status kontrak: belum diimplementasikan pada Phase 2A.

### GET /api/v1/reports/inventory

Role: Admin

Status kontrak: belum diimplementasikan pada Phase 2A.

# API Contract Kelotra

Base path:

```text
/api/v1
```

Phase 1 hanya mendokumentasikan kontrak. Implementasi endpoint selain `/health` belum dibuat dan client Android/Web belum diarahkan ke API.

## Format Error

Response error standar:

```json
{
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Data tidak valid.",
    "details": {}
  }
}
```

Error code umum:

- `UNAUTHORIZED`
- `FORBIDDEN`
- `NOT_FOUND`
- `VALIDATION_ERROR`
- `CONFLICT`
- `INSUFFICIENT_STOCK`
- `ACTIVE_BORROWING_EXISTS`
- `ACTIVE_RETURN_EXISTS`
- `INTERNAL_ERROR`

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

## Authentication

### POST /api/v1/auth/login

Role: Public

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
  "token": "phase-2-token"
}
```

Status:

- `200` login berhasil
- `400` body tidak valid
- `401` kredensial salah

Aturan bisnis:

- JWT sungguhan belum diimplementasikan pada Phase 1.
- Phase 2 harus mengganti token demo dengan auth aman.

### GET /api/v1/auth/me

Role: Admin, Member

Response `200`:

```json
{
  "id": "uuid",
  "name": "Nadia Putri",
  "email": "nadia@kelotra.local",
  "role": "MEMBER",
  "unit": "Anggota / Peminjam"
}
```

Status:

- `200` user aktif
- `401` token/session tidak valid

## Assets

### GET /api/v1/assets

Role: Admin, Member

Query:

- `search`
- `categoryId`
- `condition`
- `availability`: `ALL`, `AVAILABLE`, `UNAVAILABLE`
- `page`
- `pageSize`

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
      "description": "Stand microphone untuk panggung dan seminar."
    }
  ],
  "page": 1,
  "pageSize": 20,
  "total": 1
}
```

Status:

- `200`
- `401`

Aturan bisnis:

- Member hanya melihat aset aktif.
- Default query mengecualikan `deleted_at`.

### GET /api/v1/assets/{id}

Role: Admin, Member

Response `200`: asset detail.

Status:

- `200`
- `401`
- `404` asset tidak ditemukan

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

- `201`
- `400` data tidak valid
- `401`
- `403`
- `409` asset code sudah dipakai

Aturan bisnis:

- `assetCode` wajib unik.
- `totalQuantity > 0`.
- `availableQuantity <= totalQuantity`.
- Mencatat activity log `ASSET_CREATED`.

### PUT /api/v1/assets/{id}

Role: Admin

Request: sama seperti create asset.

Response `200`: asset detail terbaru.

Status:

- `200`
- `400`
- `401`
- `403`
- `404`
- `409`

Aturan bisnis:

- Update kategori harus memperbarui relasi asset.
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

- `200`
- `401`
- `403`
- `404`
- `409` aset masih memiliki peminjaman aktif

Aturan bisnis:

- Aset dengan peminjaman aktif tidak boleh dihapus.
- Production memakai soft delete `deleted_at`.
- Mencatat activity log `ASSET_DELETED`.

## Categories

### GET /api/v1/categories

Role: Admin, Member

Response `200`:

```json
{
  "items": [
    {
      "id": "uuid",
      "name": "Audio",
      "description": "Perangkat audio dan kelengkapan suara.",
      "iconName": "audio",
      "assetCount": 12
    }
  ]
}
```

### POST /api/v1/categories

Role: Admin

Request:

```json
{
  "name": "Audio",
  "description": "Perangkat audio dan kelengkapan suara.",
  "iconName": "audio"
}
```

Response `201`: category detail.

Status:

- `201`
- `400`
- `401`
- `403`
- `409` nama kategori aktif sudah dipakai

Aturan bisnis:

- Nama kategori wajib.
- Mencatat activity log `CATEGORY_CREATED`.

### PUT /api/v1/categories/{id}

Role: Admin

Request: sama seperti create category.

Response `200`: category detail terbaru.

Status:

- `200`
- `400`
- `401`
- `403`
- `404`
- `409`

Aturan bisnis:

- Perubahan nama kategori langsung terlihat pada asset list melalui join.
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

- `200`
- `401`
- `403`
- `404`
- `409` kategori masih dipakai aset aktif

Aturan bisnis:

- Kategori yang masih dipakai aset aktif tidak boleh dihapus.
- Production memakai soft delete.
- Mencatat activity log `CATEGORY_DELETED`.

## Borrowings

### GET /api/v1/borrowings

Role: Admin

Query:

- `search`
- `requestStatus`
- `borrowingStatus`
- `page`
- `pageSize`

Response `200`:

```json
{
  "items": [
    {
      "id": "uuid",
      "assetId": "uuid",
      "assetName": "Proyektor Epson",
      "borrowerId": "uuid",
      "borrowerName": "Nadia Putri",
      "eventName": "Rapat Koordinasi BEM",
      "quantity": 1,
      "borrowDate": "2026-07-06",
      "dueDate": "2026-07-08",
      "requestStatus": "PENDING",
      "borrowingStatus": "BORROWED"
    }
  ]
}
```

### GET /api/v1/borrowings/me

Role: Member

Response `200`: list borrowing milik user aktif.

Aturan bisnis:

- Member hanya boleh melihat data miliknya sendiri.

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
  "borrowDate": "2026-07-05",
  "dueDate": "2026-07-08",
  "notes": "Untuk panggung utama."
}
```

Response `201`: borrowing detail.

Status:

- `201`
- `400`
- `401`
- `403`
- `404` asset tidak ditemukan
- `409` `ACTIVE_BORROWING_EXISTS`
- `422` `INSUFFICIENT_STOCK`

Aturan bisnis:

- Quantity harus lebih dari 0.
- Quantity tidak boleh melebihi `available_quantity`.
- Member tidak boleh punya peminjaman aktif untuk asset yang sama.
- Status awal `PENDING` dan `BORROWED`.
- Membuat notifikasi Member dan activity log Admin.

### POST /api/v1/borrowings/{id}/approve

Role: Admin

Request: empty body.

Response `200`: borrowing detail terbaru.

Status:

- `200`
- `401`
- `403`
- `404`
- `409` pengajuan sudah diproses
- `422` stok tidak cukup

Aturan bisnis:

- Hanya borrowing `PENDING` yang bisa disetujui.
- `available_quantity` aset berkurang dalam transaksi yang sama.
- Membuat notifikasi Member dan activity log `BORROWING_APPROVED`.

### POST /api/v1/borrowings/{id}/reject

Role: Admin

Request:

```json
{
  "reason": "Bentrok dengan jadwal pemakaian lain."
}
```

Response `200`: borrowing detail terbaru.

Status:

- `200`
- `400` alasan kosong
- `401`
- `403`
- `404`
- `409`

Aturan bisnis:

- Alasan penolakan wajib.
- Membuat notifikasi Member dan activity log `BORROWING_REJECTED`.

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

Response `201`: return request detail.

Status:

- `201`
- `400`
- `401`
- `403` borrowing bukan milik user aktif
- `404`
- `409` `ACTIVE_RETURN_EXISTS`

Aturan bisnis:

- Hanya borrowing approved dengan status `BORROWED` atau `OVERDUE`.
- Satu borrowing hanya boleh punya satu return request pending.
- Membuat notifikasi dan activity log `RETURN_REQUESTED`.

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

Response `200`: borrowing dan return request terbaru.

Status:

- `200`
- `400`
- `401`
- `403`
- `404`
- `409` return request belum pending

Aturan bisnis:

- Jika kondisi `GOOD`, `available_quantity` bertambah.
- Jika `DAMAGED` atau `LOST`, kondisi aset diperbarui.
- Borrowing berubah menjadi `RETURNED`.
- Membuat notifikasi Member dan activity log `RETURN_VERIFIED`.

## Notifications

### GET /api/v1/notifications

Role: Member

Response `200`:

```json
{
  "items": [
    {
      "id": "uuid",
      "title": "Pengajuan disetujui",
      "message": "Stand Mic sudah disetujui.",
      "readAt": null,
      "createdAt": "2026-07-05T10:00:00Z"
    }
  ]
}
```

Aturan bisnis:

- Member hanya melihat notifikasi miliknya.

### POST /api/v1/notifications/{id}/read

Role: Member

Response `200`:

```json
{
  "read": true
}
```

Status:

- `200`
- `401`
- `403`
- `404`

Aturan bisnis:

- Member hanya bisa menandai notifikasi miliknya sendiri.

## Reports

### GET /api/v1/reports/dashboard

Role: Admin

Response `200`:

```json
{
  "totalAssets": 92,
  "availableAssets": 71,
  "borrowedAssets": 21,
  "damagedAssets": 1,
  "recentActivities": [],
  "assetsByCategory": []
}
```

Aturan bisnis:

- Mengambil agregasi dari assets, borrowings, dan activity_logs.

### GET /api/v1/reports/inventory

Role: Admin

Response `200`:

```json
{
  "items": [
    {
      "categoryName": "Audio",
      "totalQuantity": 12,
      "availableQuantity": 8,
      "borrowedQuantity": 4,
      "damagedQuantity": 0
    }
  ]
}
```

Aturan bisnis:

- Dipakai untuk laporan inventaris dan export pada phase berikutnya.

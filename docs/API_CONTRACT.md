# API Contract Kelotra

Base path:

```text
/api/v1
```

Backend Phase 2C-2 sudah mengimplementasikan Health, Authentication JWT, Categories, Assets, Borrowings, Return workflow, Notifications, dan Reports.

## Authorization

Endpoint protected menerima JWT:

```text
Authorization: Bearer <jwt-token>
```

JWT didapat dari `POST /api/v1/auth/login`. Server selalu mengambil user terbaru dari tabel `users` berdasarkan subject token. Jika user sudah nonaktif atau soft deleted setelah token dibuat, endpoint mengembalikan `401 USER_INACTIVE`.

Fallback sementara untuk compatibility testing:

```text
X-Kelotra-Dev-User-Id: <uuid user seed>
```

Aturan fallback:

- Hanya aktif saat `APP_ENV=development`.
- Tidak dipakai jika `Authorization: Bearer <token>` tersedia.
- Pada production, protected endpoint wajib memakai JWT valid.
- Role tetap dibaca dari database.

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

Error code aktif:

- `UNAUTHORIZED`
- `FORBIDDEN`
- `NOT_FOUND`
- `VALIDATION_ERROR`
- `CONFLICT`
- `ACTIVE_BORROWING_EXISTS`
- `ACTIVE_RETURN_EXISTS`
- `INSUFFICIENT_STOCK`
- `INVALID_CREDENTIALS`
- `TOKEN_EXPIRED`
- `TOKEN_INVALID`
- `USER_INACTIVE`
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

Request:

```json
{
  "email": "admin@kelotra.local",
  "password": "Kelotra123!"
}
```

Response `200`:

```json
{
  "token": "jwt-token",
  "tokenType": "Bearer",
  "expiresInMinutes": 60,
  "user": {
    "id": "uuid",
    "name": "Dimas Arya",
    "email": "admin@kelotra.local",
    "role": "ADMIN",
    "unit": "Admin / Divisi Logistik"
  }
}
```

Status:

- `200` berhasil
- `400` email atau password kosong
- `401 INVALID_CREDENTIALS` email atau password salah

Aturan bisnis:

- Email dicari case-insensitive.
- User harus aktif dan belum soft deleted.
- Password dibandingkan dengan `password_hash` BCrypt.
- Response tidak pernah mengembalikan `password_hash`.
- JWT memuat subject user id, email, role, issuer, audience, dan expiration.
- JWT tidak memuat password, hash password, atau secret.
- Login sukses mencatat activity log `AUTH_LOGIN_SUCCESS`.
- Login gagal tidak membuat activity log.

### GET /api/v1/auth/me

Role: Admin, Member

Authorization: Bearer token.

Response `200`:

```json
{
  "id": "uuid",
  "name": "Nadia Putri",
  "email": "nadia@kelotra.local",
  "role": "MEMBER",
  "unit": "Anggota / Peminjam",
  "contact": "0812-3456-7890"
}
```

Status:

- `200` berhasil
- `401 TOKEN_INVALID` token hilang atau tidak valid
- `401 TOKEN_EXPIRED` token kedaluwarsa
- `401 USER_INACTIVE` user token sudah nonaktif atau soft deleted

Aturan bisnis:

- User berasal dari JWT subject.
- Data response diambil ulang dari database.
- Response tidak pernah mengembalikan `password_hash`.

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
- `409` aset masih memiliki pengajuan atau peminjaman aktif

Aturan bisnis:

- Delete memakai soft delete pada `deleted_at`.
- Delete diblokir jika aset masih memiliki borrowing aktif: `PENDING`, `APPROVED/BORROWED`, `APPROVED/RETURN_REQUESTED`, atau `APPROVED/OVERDUE`.
- Mencatat activity log `ASSET_DELETED`.

## Borrowings

Endpoint Borrowings aktif pada Phase 2B.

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

Query:

- `search`: nama peminjam, nama aset, atau nama kegiatan
- `requestStatus`: `PENDING`, `APPROVED`, `REJECTED`
- `borrowingStatus`: `BORROWED`, `RETURN_REQUESTED`, `RETURNED`, `OVERDUE`
- `page`: default `1`
- `pageSize`: default `20`, maksimal `100`

Response `200`:

```json
{
  "items": [
    {
      "id": "uuid",
      "assetId": "uuid",
      "assetName": "Stand Mic",
      "borrowerId": "uuid",
      "borrowerName": "Nadia Putri",
      "borrowerContact": "0812-3456-7890",
      "eventName": "Seminar Nasional",
      "quantity": 2,
      "borrowDate": "2026-07-06",
      "dueDate": "2026-07-08",
      "requestStatus": "PENDING",
      "borrowingStatus": null,
      "notes": "Untuk panggung utama.",
      "rejectionReason": null,
      "returnRequest": null,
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

- Sebelum list diambil, server menyegarkan status overdue untuk borrowing `APPROVED/BORROWED` yang `dueDate` sudah lewat.
- Admin bisa melihat seluruh borrowing.

### GET /api/v1/borrowings/me

Role: Member

Query: sama seperti Admin list.

Response `200`: format sama seperti Admin list.

Aturan bisnis:

- Member hanya melihat borrowing miliknya sendiri.
- Status overdue disegarkan sebelum list diambil.

### GET /api/v1/borrowings/{id}

Role: Admin, Member

Response `200`: borrowing detail.

Status:

- `200` berhasil
- `401`
- `403` member mencoba melihat borrowing user lain
- `404` borrowing tidak ditemukan

Aturan bisnis:

- Admin dapat melihat semua borrowing.
- Member hanya dapat melihat miliknya sendiri.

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
- Pengajuan tidak mengurangi stok.
- `borrowerName` tidak dikirim dari client; server memakai nama user dari actor database.
- Satu user tidak boleh memiliki pengajuan/peminjaman aktif untuk aset yang sama.
- Membuat notifikasi untuk member dan semua admin aktif.
- Mencatat activity log `BORROWING_REQUESTED`.

Status:

- `201` berhasil
- `400` body tidak valid atau tanggal tidak valid
- `401`
- `403` bukan Member
- `404` aset tidak ditemukan
- `409 ACTIVE_BORROWING_EXISTS`
- `422 INSUFFICIENT_STOCK`

### POST /api/v1/borrowings/{id}/approve

Role: Admin

Response `200`: borrowing detail terbaru.

Aturan bisnis:

- Hanya borrowing `PENDING` yang bisa disetujui.
- `available_quantity` aset berkurang dalam transaksi yang sama.
- Stok tidak boleh menjadi negatif.
- Status menjadi `APPROVED` dan `BORROWED`.
- Membuat notifikasi untuk member.
- Mencatat activity log `BORROWING_APPROVED`.

Status:

- `200` berhasil
- `401`
- `403` bukan Admin
- `404` borrowing tidak ditemukan
- `409` borrowing sudah diproses atau bukan `PENDING`
- `422 INSUFFICIENT_STOCK`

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
- Tidak mengubah stok.
- Membuat notifikasi untuk member.
- Mencatat activity log `BORROWING_REJECTED`.

Status:

- `200` berhasil
- `400` alasan kosong
- `401`
- `403` bukan Admin
- `404` borrowing tidak ditemukan
- `409` borrowing sudah diproses atau bukan `PENDING`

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
- Hanya owner borrowing yang dapat membuat return request.
- Hanya borrowing `APPROVED/BORROWED` atau `APPROVED/OVERDUE` yang dapat diajukan kembali.
- Hanya boleh ada satu return request `PENDING`.
- Status menjadi `RETURN_REQUESTED`.
- Membuat notifikasi untuk member dan semua admin aktif.
- Mencatat activity log `RETURN_REQUESTED`.

Status:

- `201` berhasil
- `400` quantity tidak sesuai atau body tidak valid
- `401`
- `403` bukan owner borrowing
- `404` borrowing tidak ditemukan
- `409 ACTIVE_RETURN_EXISTS`
- `409` status borrowing tidak memungkinkan return request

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
- Jika `GOOD`, stok tersedia bertambah dan kondisi aset menjadi `GOOD`.
- Jika `DAMAGED`, stok tersedia tidak bertambah dan kondisi aset menjadi `DAMAGED`.
- Jika `LOST`, stok tersedia tidak bertambah, total quantity berkurang, dan kondisi aset menjadi `LOST`.
- Mutasi stok dilakukan dalam transaksi yang sama dengan update return request.
- `available_quantity` tidak boleh melebihi `total_quantity`.
- Status menjadi `RETURNED`.
- Membuat notifikasi untuk member.
- Mencatat activity log `RETURN_VERIFIED`.
- Jika kondisi akhir `DAMAGED` atau `LOST`, mencatat activity log tambahan untuk perubahan kondisi aset.

Status:

- `200` berhasil
- `400` quantity tidak sesuai atau body tidak valid
- `401`
- `403` bukan Admin
- `404` borrowing tidak ditemukan
- `409` pending return request tidak ditemukan, sudah diverifikasi, atau status borrowing tidak sesuai

## Notifications

### GET /api/v1/notifications

Role: Admin, Member

Query:

- `page`: default `1`
- `pageSize`: default `20`, maksimal `100`

Response `200`:

```json
{
  "items": [
    {
      "id": "uuid",
      "type": "BORROWING_APPROVED",
      "title": "Peminjaman disetujui",
      "message": "Pengajuan Stand Mic telah disetujui.",
      "relatedAssetId": "uuid",
      "relatedBorrowingId": "uuid",
      "readAt": null,
      "createdAt": "2026-07-06T00:00:00Z"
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

- User hanya melihat notifikasi miliknya sendiri.

### POST /api/v1/notifications/{id}/read

Role: Admin, Member

Response `200`:

```json
{
  "read": true
}
```

Aturan bisnis:

- User hanya dapat menandai notifikasi miliknya sendiri.
- Operasi idempotent. Notifikasi yang sudah dibaca tetap mengembalikan `read: true`.

Status:

- `200` berhasil
- `401`
- `403` notifikasi milik user lain
- `404` notifikasi tidak ditemukan

## Reports

### GET /api/v1/reports/dashboard

Role: Admin

Authorization: Bearer token Admin.

Response `200`:

```json
{
  "totalAssets": 92,
  "availableAssets": 71,
  "borrowedAssets": 21,
  "damagedAssets": 1,
  "lostAssets": 0,
  "pendingBorrowings": 4,
  "activeBorrowings": 12,
  "pendingReturns": 2,
  "overdueBorrowings": 1,
  "totalCategories": 8,
  "recentActivities": [
    {
      "id": "uuid",
      "type": "BORROWING_APPROVED",
      "description": "Admin menyetujui peminjaman Stand Mic.",
      "actorName": "Dimas Arya",
      "relatedAssetId": "uuid",
      "relatedBorrowingId": "uuid",
      "createdAt": "2026-07-06T00:00:00Z"
    }
  ],
  "assetsByCategory": [
    {
      "categoryId": "uuid",
      "categoryName": "Audio",
      "totalQuantity": 12,
      "availableQuantity": 8,
      "borrowedQuantity": 4,
      "damagedQuantity": 0,
      "lostQuantity": 0
    }
  ]
}
```

Aturan bisnis:

- Hanya Admin.
- Member mendapat `403 FORBIDDEN`.
- Token hilang, invalid, atau expired mendapat `401`.
- Overdue borrowing disegarkan sebelum summary dihitung.
- Soft deleted assets dan categories tidak masuk agregasi utama.
- `totalAssets` adalah total unit aset aktif, sama dengan `SUM(assets.total_quantity)`.
- `availableAssets` adalah total unit tersedia.
- `borrowedAssets` adalah `SUM(GREATEST(total_quantity - available_quantity, 0))` untuk aset aktif.
- `damagedAssets` dan `lostAssets` adalah total unit aset aktif berdasarkan kondisi asset row saat ini.
- `pendingBorrowings` menghitung borrowing `PENDING`.
- `activeBorrowings` menghitung borrowing `APPROVED` dengan status `BORROWED`, `RETURN_REQUESTED`, atau `OVERDUE`.
- `pendingReturns` menghitung return request `PENDING`.
- `overdueBorrowings` menghitung borrowing `APPROVED/OVERDUE`.
- `recentActivities` maksimal 10 activity terbaru. Jika actor tidak tersedia, `actorName` menjadi `User tidak aktif`.
- `assetsByCategory` diurutkan berdasarkan nama kategori.

### GET /api/v1/reports/inventory

Role: Admin

Authorization: Bearer token Admin.

Query optional:

- `categoryId`: UUID kategori
- `condition`: `GOOD`, `DAMAGED`, `LOST`
- `availability`: `ALL`, `AVAILABLE`, `UNAVAILABLE`

Response `200`:

```json
{
  "items": [
    {
      "categoryId": "uuid",
      "categoryName": "Audio",
      "assetCount": 3,
      "totalQuantity": 12,
      "availableQuantity": 8,
      "borrowedQuantity": 4,
      "damagedQuantity": 0,
      "lostQuantity": 0
    }
  ],
  "summary": {
    "totalCategories": 8,
    "totalAssets": 92,
    "totalQuantity": 120,
    "availableQuantity": 90,
    "borrowedQuantity": 30,
    "damagedQuantity": 2,
    "lostQuantity": 1
  }
}
```

Aturan bisnis:

- Hanya Admin.
- Member mendapat `403 FORBIDDEN`.
- Query invalid mendapat `400 VALIDATION_ERROR`.
- Soft deleted assets dan categories tidak dihitung.
- `assetCount` adalah jumlah baris aset aktif dalam kategori.
- `totalAssets` pada `summary` adalah total `assetCount`, bukan total unit.
- `totalQuantity` adalah total unit aset.
- `borrowedQuantity` adalah `SUM(GREATEST(total_quantity - available_quantity, 0))`.
- Kategori aktif tetap ditampilkan walaupun tidak memiliki asset aktif, dengan angka `0`.
- Export PDF/Excel belum dibuat pada phase ini.

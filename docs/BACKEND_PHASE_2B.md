# Backend Phase 2B

Phase 2B mengaktifkan workflow peminjaman dan pengembalian aset di backend Ktor + PostgreSQL. Client Android/Web tetap memakai local demo repository; belum ada penggantian repository client.

## Scope yang Diimplementasikan

- Borrowing API untuk Admin dan Member.
- Approval dan rejection oleh Admin.
- Return request oleh Member.
- Return verification oleh Admin.
- Notification API per user.
- Activity log untuk event workflow.
- Refresh status overdue sebelum list borrowing dan sebelum return request.
- Blokir delete aset jika masih memiliki borrowing aktif.
- Migration 003 untuk index workflow borrowing.

## Endpoint Aktif

Borrowings:

- `GET /api/v1/borrowings`: Admin melihat seluruh borrowing dengan search, filter, dan pagination.
- `GET /api/v1/borrowings/me`: Member melihat borrowing miliknya sendiri.
- `GET /api/v1/borrowings/{id}`: Admin semua borrowing, Member hanya miliknya sendiri.
- `POST /api/v1/borrowings`: Member membuat pengajuan `PENDING`.
- `POST /api/v1/borrowings/{id}/approve`: Admin menyetujui pengajuan.
- `POST /api/v1/borrowings/{id}/reject`: Admin menolak pengajuan dengan alasan.
- `POST /api/v1/borrowings/{id}/return-request`: Member mengajukan pengembalian.
- `POST /api/v1/borrowings/{id}/verify-return`: Admin memverifikasi pengembalian.

Notifications:

- `GET /api/v1/notifications`: Admin/Member melihat notifikasi miliknya sendiri.
- `POST /api/v1/notifications/{id}/read`: Admin/Member menandai notifikasi miliknya sendiri sebagai dibaca.

## Aturan Bisnis Utama

- Pengajuan baru berstatus `PENDING` dan belum mengurangi stok.
- Quantity borrowing harus lebih dari 0 dan tidak boleh melebihi stok tersedia.
- User tidak boleh memiliki borrowing aktif ganda untuk aset yang sama.
- Approve hanya berlaku untuk borrowing `PENDING`.
- Saat approve, `available_quantity` berkurang dalam transaksi yang sama.
- Reject wajib memiliki alasan dan tidak mengubah stok.
- Return request hanya dapat dibuat oleh owner borrowing.
- Return request hanya berlaku untuk `APPROVED/BORROWED` atau `APPROVED/OVERDUE`.
- Pengembalian parsial belum didukung; `returnedQuantity` dan `acceptedQuantity` harus sama dengan `borrowings.quantity`.
- Duplicate pending return request diblokir dengan `409 ACTIVE_RETURN_EXISTS`.
- Verify return `GOOD` menambah stok tersedia.
- Verify return `DAMAGED` tidak menambah stok tersedia dan menandai aset `DAMAGED`.
- Verify return `LOST` tidak menambah stok tersedia, mengurangi total quantity, dan menandai aset `LOST`.
- Delete aset diblokir jika masih ada borrowing aktif.

## Migration 003

File:

```text
server/db/migrations/003_borrowing_workflow_indexes.sql
```

Perubahan:

- Drop dan recreate `uq_borrowings_active_asset_per_borrower`.
- Status aktif mencakup:
  - `PENDING`
  - `APPROVED/BORROWED`
  - `APPROVED/RETURN_REQUESTED`
  - `APPROVED/OVERDUE`
- Status yang tidak aktif:
  - `REJECTED`
  - `APPROVED/RETURNED`
- Tambah index untuk list, active lookup, overdue refresh, dan pending return lookup.
- Constraint `assets.total_quantity` menjadi `>= 0` agar verifikasi `LOST` dapat mengurangi total sampai 0.

Flyway tetap membaca migration dari:

```text
classpath:migrations
```

Source SQL tetap di:

```text
server/db/migrations
```

Jangan membuat sumber migration aktif kedua dan jangan mengubah migration 001, 002, atau 003 setelah pernah dijalankan di database lokal.

## Development Actor

JWT production belum dibuat. Gunakan header berikut saat `APP_ENV=development`:

```text
X-Kelotra-Dev-User-Id: <uuid user seed>
```

Seed utama:

- Admin: `00000000-0000-0000-0000-000000000001`
- Member Nadia: `00000000-0000-0000-0000-000000000002`
- Member Raka: `00000000-0000-0000-0000-000000000003`

## Verifikasi Manual

Jalankan PostgreSQL:

```powershell
docker compose up -d postgres
```

Jalankan server:

```powershell
$env:SERVER_PORT="8091"
.\gradlew.bat :server:run --console=plain
```

Cek endpoint dasar:

```powershell
$base = "http://127.0.0.1:8091"
$admin = @{"X-Kelotra-Dev-User-Id"="00000000-0000-0000-0000-000000000001"}
$member = @{"X-Kelotra-Dev-User-Id"="00000000-0000-0000-0000-000000000002"}

Invoke-WebRequest "$base/health" -UseBasicParsing
Invoke-WebRequest "$base/health/db" -UseBasicParsing
Invoke-WebRequest "$base/api/v1/categories?page=1&pageSize=2" -Headers $member -UseBasicParsing
Invoke-WebRequest "$base/api/v1/assets?page=1&pageSize=2" -Headers $member -UseBasicParsing
Invoke-WebRequest "$base/api/v1/borrowings?page=1&pageSize=2" -Headers $admin -UseBasicParsing
Invoke-WebRequest "$base/api/v1/notifications?page=1&pageSize=2" -Headers $member -UseBasicParsing
```

Cek Flyway history:

```powershell
$db = (Select-String -Path .env -Pattern '^POSTGRES_DB=').Line.Split('=',2)[1]
$user = (Select-String -Path .env -Pattern '^POSTGRES_USER=').Line.Split('=',2)[1]
docker exec kelotra-postgres psql -U $user -d $db -c "select installed_rank, version, description, success from flyway_schema_history order by installed_rank;"
```

Build dan test:

```powershell
.\gradlew.bat :server:test --console=plain --stacktrace
.\gradlew.bat :server:build --console=plain --stacktrace
```

## Test yang Dijaga

Unit/integration-style test server memakai fake repository dan Ktor test host untuk memverifikasi:

- Tidak bisa meminjam melebihi stok.
- Pengajuan `PENDING` tidak mengurangi stok.
- Duplicate active borrowing diblokir.
- Stok berkurang setelah approve.
- Double approve diblokir.
- Reject wajib alasan dan tidak mengubah stok.
- Member tidak dapat melihat borrowing user lain.
- Status overdue disegarkan.
- Duplicate return request diblokir.
- Return `GOOD` menambah stok tersedia.
- Return `DAMAGED` menandai aset rusak.
- Return `LOST` mengurangi total quantity.
- Delete aset aktif diblokir.
- Mark notification read bersifat idempotent.

## Batasan Phase 2B

- JWT production belum dibuat.
- Client KMP belum diarahkan ke API.
- Local persistence dan `InMemoryInventoryRepository` tetap dipertahankan.
- Belum ada scheduler production untuk overdue; refresh dilakukan saat endpoint workflow tertentu dipanggil.
- Pengembalian parsial belum didukung.
- Reports API belum diimplementasikan.
- Seed development belum otomatis untuk production.

## Urutan Aman Phase 2C

1. Tambahkan integration test PostgreSQL terisolasi atau testcontainer-equivalent sebelum memperluas transaksi.
2. Implementasikan Auth API development-safe, lalu rancang JWT production dengan secret dari environment.
3. Tambahkan remote repository client sebagai opsi, tanpa menghapus local repository.
4. Buat feature flag atau konfigurasi base URL untuk memilih local demo vs API backend.
5. Sinkronkan model DTO client dengan API contract.
6. Hubungkan endpoint read-only terlebih dahulu: categories, assets, notifications.
7. Hubungkan workflow mutation secara bertahap: create borrowing, approve/reject, return request, verify return.
8. Tambahkan conflict handling UI untuk `ACTIVE_BORROWING_EXISTS`, `ACTIVE_RETURN_EXISTS`, dan `INSUFFICIENT_STOCK`.
9. Baru setelah stabil, rancang reports API dan export.

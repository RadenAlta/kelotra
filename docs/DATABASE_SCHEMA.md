# Database Schema Kelotra

Schema awal berada di:

```text
server/db/migrations/001_initial_schema.sql
```

Target database: PostgreSQL.

## Extension dan Enum

Migration mengaktifkan `pgcrypto` untuk `gen_random_uuid()`.

Enum yang dibuat:

- `user_role`: `ADMIN`, `MEMBER`
- `asset_condition`: `GOOD`, `DAMAGED`, `LOST`
- `borrow_request_status`: `PENDING`, `APPROVED`, `REJECTED`
- `borrowing_status`: `BORROWED`, `RETURN_REQUESTED`, `RETURNED`, `OVERDUE`
- `return_request_status`: `PENDING`, `VERIFIED`, `REJECTED`
- `notification_type`
- `activity_type`

## Tabel

### users

Menyimpan akun Admin dan Member.

Kolom penting:

- `id UUID PRIMARY KEY`
- `name`
- `email UNIQUE`
- `password_hash` nullable untuk phase berikutnya
- `role user_role`
- `unit`
- `contact`
- `is_active`
- `deleted_at`

Catatan: Phase 1 belum mengimplementasikan login JWT, sehingga `password_hash` belum wajib.

### asset_categories

Menyimpan kategori aset.

Kolom penting:

- `id UUID PRIMARY KEY`
- `name`
- `description`
- `icon_name`
- `created_by`
- `updated_by`
- `deleted_at`

Index:

- Unique active category name via `lower(name)` saat `deleted_at IS NULL`.

### assets

Menyimpan data aset inventaris.

Kolom penting:

- `id UUID PRIMARY KEY`
- `asset_code UNIQUE`
- `name`
- `category_id`
- `total_quantity`
- `available_quantity`
- `condition`
- `location`
- `description`
- `deleted_at`

Constraint penting:

- `total_quantity > 0`
- `available_quantity >= 0`
- `available_quantity <= total_quantity`
- `asset_code` unik

### borrowings

Menyimpan pengajuan dan status peminjaman.

Kolom penting:

- `asset_id`
- `borrower_id`
- `borrower_name_snapshot`
- `borrower_contact_snapshot`
- `event_name`
- `quantity`
- `borrow_date`
- `due_date`
- `request_status`
- `borrowing_status`
- `rejection_reason`
- `approved_by`
- `rejected_by`

Constraint penting:

- `quantity > 0`
- `due_date >= borrow_date`

Index penting:

- Asset
- Borrower
- Request status
- Borrowing status
- Due date

Ada unique partial index untuk mencegah user yang sama memiliki peminjaman aktif pada aset yang sama:

```sql
uq_borrowings_active_asset_per_borrower
```

Status aktif:

- `PENDING`
- `APPROVED` dengan `BORROWED`, `RETURN_REQUESTED`, atau `OVERDUE`

### return_requests

Menyimpan pengajuan pengembalian.

Kolom penting:

- `borrowing_id`
- `requested_by`
- `return_date`
- `returned_quantity`
- `return_condition`
- `status`
- `verified_by`
- `accepted_quantity`
- `final_condition`
- `verification_notes`

Constraint penting:

- `returned_quantity > 0`
- `accepted_quantity IS NULL OR accepted_quantity > 0`

Ada unique partial index agar satu borrowing hanya punya satu return request pending.

### notifications

Menyimpan notifikasi per user.

Kolom penting:

- `user_id`
- `type`
- `title`
- `message`
- `related_asset_id`
- `related_borrowing_id`
- `read_at`

### activity_logs

Menyimpan riwayat aktivitas Admin/Member.

Kolom penting:

- `actor_user_id`
- `type`
- `description`
- `related_asset_id`
- `related_borrowing_id`
- `metadata JSONB`
- `created_at`

Tabel ini dirancang untuk audit UI dan laporan aktivitas.

## Relasi Penting

- `assets.category_id -> asset_categories.id`
- `borrowings.asset_id -> assets.id`
- `borrowings.borrower_id -> users.id`
- `return_requests.borrowing_id -> borrowings.id`
- `notifications.user_id -> users.id`
- `activity_logs.actor_user_id -> users.id`

## Soft Delete vs Hard Delete

Phase 1 memilih soft delete untuk `assets`, `asset_categories`, dan `users` melalui kolom `deleted_at`.

Alasan:

- Peminjaman lama tetap bisa diaudit.
- Activity log tidak kehilangan konteks.
- Aset/kategori yang pernah dipakai tidak hilang dari riwayat.
- Lebih aman untuk organisasi karena data inventaris biasanya perlu jejak perubahan.

Hard delete tetap bisa dipakai untuk data transaksional tertentu pada development, tetapi untuk production sebaiknya dibatasi.

Aturan yang disarankan:

- Aset dengan borrowing aktif tidak boleh dihapus.
- Kategori dengan aset aktif tidak boleh dihapus.
- Delete pada aset/kategori production mengisi `deleted_at`, bukan menghapus row.
- Query list default harus menambahkan filter `deleted_at IS NULL`.

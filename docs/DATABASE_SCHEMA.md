# Database Schema Kelotra

Target database: PostgreSQL.

Sumber file migration:

```text
server/db/migrations
```

Lokasi runtime Flyway:

```text
classpath:migrations
```

Server menjalankan migration otomatis lewat Flyway saat startup. Gradle mengemas file SQL dari `server/db/migrations` ke classpath `migrations/`, sehingga Flyway tidak bergantung pada working directory. Docker Compose tidak menjalankan migration dari `docker-entrypoint-initdb.d`, sehingga sumber migration aktif hanya satu.

## Migration

- `001_initial_schema.sql`: schema awal users, categories, assets, borrowings, return requests, notifications, dan activity logs.
- `002_borrowing_lifecycle_mvp.sql`: menyesuaikan lifecycle borrowing MVP dengan `borrowing_status` nullable.

Jika database development sudah pernah dibuat melalui Docker init sebelum Flyway aktif, Flyway memakai baseline version `1`, lalu menjalankan migration setelahnya.

Untuk menambah migration baru, buat file SQL baru di `server/db/migrations` dengan version berikutnya, misalnya:

```text
003_add_borrowing_indexes.sql
```

Jika schema lokal sudah berada di version tertentu, jangan membuat ulang migration lama. Jalankan server dengan migration terbaru tersedia; Flyway akan membaca `flyway_schema_history` dan menjalankan hanya version yang belum terpasang.

Cara cek Flyway history:

```powershell
$db = (Select-String -Path .env -Pattern '^POSTGRES_DB=').Line.Split('=',2)[1]
$user = (Select-String -Path .env -Pattern '^POSTGRES_USER=').Line.Split('=',2)[1]
docker exec kelotra-postgres psql -U $user -d $db -c "select installed_rank, version, description, success from flyway_schema_history order by installed_rank;"
```

## Extension dan Enum

Migration mengaktifkan `pgcrypto` untuk `gen_random_uuid()`.

Enum:

- `user_role`: `ADMIN`, `MEMBER`
- `asset_condition`: `GOOD`, `DAMAGED`, `LOST`
- `borrow_request_status`: `PENDING`, `APPROVED`, `REJECTED`
- `borrowing_status`: `BORROWED`, `RETURN_REQUESTED`, `RETURNED`, `OVERDUE`
- `return_request_status`: `PENDING`, `VERIFIED`, `REJECTED`
- `notification_type`
- `activity_type`

## users

Menyimpan akun Admin dan Member.

Kolom penting:

- `id UUID PRIMARY KEY`
- `name`
- `email UNIQUE`
- `password_hash`
- `role user_role`
- `unit`
- `contact`
- `is_active`
- `created_at`
- `updated_at`
- `deleted_at`

Phase 2A belum memakai login JWT. Development actor mengambil user dari tabel ini berdasarkan header `X-Kelotra-Dev-User-Id`.

## asset_categories

Menyimpan kategori aset.

Kolom penting:

- `id UUID PRIMARY KEY`
- `name`
- `description`
- `icon_name`
- `created_by`
- `updated_by`
- `created_at`
- `updated_at`
- `deleted_at`

Index:

```sql
CREATE UNIQUE INDEX uq_asset_categories_active_name
    ON asset_categories (lower(name))
    WHERE deleted_at IS NULL;
```

Nama kategori aktif unik case-insensitive. Kategori memakai soft delete.

## assets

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
- `created_by`
- `updated_by`
- `created_at`
- `updated_at`
- `deleted_at`

Constraint:

- `total_quantity > 0`
- `available_quantity >= 0`
- `available_quantity <= total_quantity`
- `asset_code` unik

Index:

- `idx_assets_category_id`
- `idx_assets_condition`
- `idx_assets_deleted_at`

Phase 2A memakai soft delete untuk aset. Pengecekan borrowing aktif belum dipakai untuk memblokir delete karena Borrowing API belum aktif, tetapi method repository sudah disiapkan.

## borrowings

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
- `notes`
- `rejection_reason`
- `approved_by`
- `approved_at`
- `rejected_by`
- `rejected_at`

Constraint:

- `quantity > 0`
- `due_date >= borrow_date`

Lifecycle MVP:

| Event | request_status | borrowing_status |
| --- | --- | --- |
| Member mengirim pengajuan | `PENDING` | `null` |
| Admin menyetujui | `APPROVED` | `BORROWED` |
| Admin menolak | `REJECTED` | `null` |
| Member mengajukan pengembalian | `APPROVED` | `RETURN_REQUESTED` |
| Admin verifikasi pengembalian | `APPROVED` | `RETURNED` |
| Lewat due date dan belum kembali | `APPROVED` | `OVERDUE` |

Index:

- `idx_borrowings_asset_id`
- `idx_borrowings_borrower_id`
- `idx_borrowings_request_status`
- `idx_borrowings_borrowing_status`
- `idx_borrowings_due_date`

Partial unique index `uq_borrowings_active_asset_per_borrower` disiapkan untuk mencegah user yang sama memiliki peminjaman aktif pada aset yang sama. Phase 2B perlu mengevaluasi ulang index ini setelah lifecycle nullable diterapkan.

## return_requests

Menyimpan pengajuan pengembalian.

Kolom penting:

- `borrowing_id`
- `requested_by`
- `return_date`
- `returned_quantity`
- `return_condition`
- `notes`
- `status`
- `verified_by`
- `verified_at`
- `accepted_quantity`
- `final_condition`
- `verification_notes`

Constraint:

- `returned_quantity > 0`
- `accepted_quantity IS NULL OR accepted_quantity > 0`

Keterbatasan MVP Phase 2B:

- Pengembalian parsial belum didukung.
- `returned_quantity` harus sama dengan `borrowings.quantity`.
- `accepted_quantity` harus sama dengan `borrowings.quantity`.
- Semua unit pada satu pengembalian memakai satu `final_condition`.
- Aturan kesamaan quantity ini akan ditegakkan di service Phase 2B, bukan di constraint SQL, karena membutuhkan perbandingan dengan row borrowing.

## notifications

Menyimpan notifikasi per user.

Kolom penting:

- `user_id`
- `type`
- `title`
- `message`
- `related_asset_id`
- `related_borrowing_id`
- `read_at`
- `created_at`

## activity_logs

Menyimpan riwayat aktivitas.

Kolom penting:

- `actor_user_id`
- `type`
- `description`
- `related_asset_id`
- `related_borrowing_id`
- `metadata JSONB`
- `created_at`

Phase 2A mencatat activity log untuk:

- `CATEGORY_CREATED`
- `CATEGORY_UPDATED`
- `CATEGORY_DELETED`
- `ASSET_CREATED`
- `ASSET_UPDATED`
- `ASSET_DELETED`

## Soft Delete vs Hard Delete

Kelotra memakai soft delete untuk `assets`, `asset_categories`, dan `users` melalui kolom `deleted_at`.

Alasan:

- Peminjaman lama tetap bisa diaudit.
- Activity log tidak kehilangan konteks.
- Aset dan kategori yang pernah dipakai tidak hilang dari riwayat.
- Lebih aman untuk organisasi karena inventaris membutuhkan jejak perubahan.

Aturan:

- Query list default harus menambahkan filter `deleted_at IS NULL`.
- Kategori yang masih dipakai aset aktif tidak boleh dihapus.
- Aset memakai soft delete; pengecekan borrowing aktif akan ditegakkan pada Phase 2B.

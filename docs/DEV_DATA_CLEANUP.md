# Dev Data Cleanup Kelotra

Panduan ini menjelaskan cara membersihkan data regression development secara aman. Jangan menjalankan cleanup destruktif otomatis hanya untuk demo.

## Prinsip

- Jangan hard delete data yang sudah terkait borrowing history.
- Gunakan soft delete untuk aset/kategori bila tersedia.
- Hapus aset/kategori hanya jika tidak memiliki borrowing aktif.
- Data regression yang sudah menjadi riwayat sering lebih baik dibiarkan sebagai bukti workflow.
- Jika ingin demo benar-benar fresh, buat database lokal baru atau reset volume secara sadar.

## 1. Melihat Kategori dan Aset Aktif

Lewat UI:

1. Jalankan backend dan Web.
2. Login Admin.
3. Buka Kategori.
4. Buka Data Aset.
5. Cari nama data regression, misalnya `UI Regression`, `2D2`, atau `2D3`.

Lewat SQL read-only:

```sql
select id, name, created_at, deleted_at
from asset_categories
order by created_at desc;

select id, asset_code, name, total_quantity, available_quantity, condition, deleted_at
from assets
order by created_at desc;
```

## 2. Melihat Borrowing Aktif

Lewat UI:

1. Login Admin.
2. Buka Peminjaman.
3. Buka Pengembalian.
4. Pastikan tidak ada status `Menunggu`, `Dipinjam`, atau `Menunggu Verifikasi` untuk aset yang ingin dibersihkan.

Lewat SQL read-only:

```sql
select id, asset_id, asset_name, borrower_name, request_status, borrowing_status, created_at
from borrowings
where request_status = 'PENDING'
   or borrowing_status in ('BORROWED', 'RETURN_REQUESTED', 'OVERDUE')
order by created_at desc;
```

## 3. Kenapa Data Regression Tidak Selalu Perlu Dihapus

Data seperti `Aset UI 2D3-1330` bisa sudah memiliki histori:

- borrowing dibuat oleh Member;
- approved oleh Admin;
- return request dibuat;
- return verified;
- activity log dan notification tercatat.

Jika aset/kategori dihapus terlalu agresif, laporan dan riwayat bisa kehilangan konteks. Untuk portfolio lokal, data regression yang rapi masih berguna.

## 4. Jangan Hard Delete

Hindari:

```sql
delete from assets where name like '%2D3%';
delete from asset_categories where name like '%2D3%';
```

Hard delete berisiko merusak foreign key, riwayat, laporan, dan audit trail.

## 5. Soft Delete Aset/Kategori

Gunakan UI Admin bila tombol hapus tersedia dan aplikasi mengizinkan. Jika kategori masih dipakai aset aktif, jangan dipaksa.

Aturan aman:

- Aset tidak sedang dipinjam.
- Tidak ada return request aktif.
- Kategori tidak punya aset aktif.
- Riwayat boleh tetap menyimpan referensi nama aset/kategori.

## 6. Membuat Database Development Baru

Gunakan ini hanya jika memang ingin reset semua data development lokal.

Langkah aman:

1. Pastikan tidak ada data penting di database lokal.
2. Stop server Ktor.
3. Stop container:

```powershell
docker compose down
```

4. Hapus volume hanya jika benar-benar ingin reset total. Cek nama volume lebih dulu:

```powershell
docker volume ls
```

5. Setelah yakin, hapus volume development yang sesuai, lalu jalankan ulang:

```powershell
docker compose up -d postgres
```

6. Jalankan server agar Flyway migration dan seed development berjalan lagi:

```powershell
.\gradlew.bat :server:run --console=plain --stacktrace
```

## 7. Checklist Sebelum Demo Fresh

- Backend health `ok`.
- Database health `connected`.
- Admin dan Member bisa login.
- Kategori/aset seed tersedia.
- Local Demo tetap dapat berjalan tanpa backend.
- Tidak ada secret atau data pribadi yang tampil di screenshot.

# Local Persistence Kelotra

Dokumen ini menjelaskan strategi penyimpanan lokal Kelotra pada tahap demo.

## 1. Shared In-Memory State

Selama aplikasi berjalan, seluruh screen Admin dan Anggota memakai satu instance `InMemoryInventoryRepository` dari app container.

Repository mengekspos state melalui `StateFlow`, sehingga perubahan data aset, kategori, peminjaman, pengembalian, notifikasi turunan, dan riwayat aktivitas dapat langsung dibaca oleh UI yang sedang aktif.

Contoh efeknya:

- Anggota mengajukan peminjaman, data langsung muncul di halaman Peminjaman Admin.
- Admin menyetujui peminjaman, status anggota dan stok tersedia langsung berubah.
- Anggota mengajukan pengembalian, halaman Pengembalian Admin langsung mendapat data baru.
- Admin memverifikasi pengembalian, status dan stok diperbarui dari sumber state yang sama.

State in-memory hanya hidup selama proses aplikasi aktif. Tanpa persistence, refresh browser atau restart aplikasi akan kembali ke dummy data awal.

## 2. Local Persistence Browser

Untuk kebutuhan demo Web, Kelotra menyimpan snapshot repository ke browser `localStorage`.

Data yang disimpan:

- assets
- categories
- borrowings, termasuk pengajuan pengembalian dengan status `RETURN_REQUESTED`
- activity logs
- current demo user role

Notifikasi anggota saat ini bersifat turunan dari data `borrowings`, sehingga akan muncul kembali setelah data peminjaman dimuat dari `localStorage`.

Tombol **Reset Data Demo** di Pengaturan Admin akan menghapus data lokal dan memuat dummy data awal.

Sejak Phase 2D-1, reset memulihkan dummy data sambil mempertahankan role demo yang sedang aktif. Snapshot default langsung disimpan kembali agar reload setelah reset tetap konsisten. Operasi ini tidak membaca, menghapus, atau menulis `ApiSessionStorage`.

Keterbatasan `localStorage`:

- Hanya tersedia pada browser dan perangkat yang sama.
- Tidak menyinkronkan data antara Android, Web, iOS, Desktop, atau perangkat berbeda.
- Tidak cocok untuk produksi karena tidak memiliki kontrol akses, audit server, backup terpusat, atau sinkronisasi multi-user.

## 3. Sinkronisasi Sungguhan Melalui Backend

Untuk production, Kelotra tetap membutuhkan backend sebagai sumber data utama.

Backend nantinya bertanggung jawab untuk:

- menyimpan data aset, kategori, peminjaman, pengembalian, notifikasi, dan riwayat secara terpusat;
- menyinkronkan perubahan antar perangkat dan platform;
- menerapkan autentikasi, otorisasi role, dan audit trail;
- mencegah konflik data saat beberapa admin atau anggota bekerja bersamaan;
- menyediakan backup, migrasi data, dan integrasi laporan.

Interface persistence lokal dibuat sederhana agar nanti dapat diganti atau dilapisi repository API tanpa mengunci arsitektur ke `localStorage`.

## 4. Session API Remote

Client Phase 2C-3 menambahkan `ApiSessionStorage` untuk token/session backend. Client Phase 2C-4 mulai memakai storage ini pada mode **Server API** untuk login, session restore, dan logout API.

Session API sengaja dipisahkan dari snapshot demo lokal:

- key Web/Wasm remote: `kelotra.remote.session.v1`;
- key demo Web tetap: `kelotra.demo.state.v1`;
- logout server mode hanya menghapus session/token API;
- reset data demo tetap hanya membersihkan data local demo;
- password dan JWT secret tidak pernah disimpan di persistence client.

Saat startup, user dapat memilih **Local Demo** atau **Server API**:

- Local Demo memakai `InMemoryInventoryRepository` dan local persistence demo.
- Server API memakai backend untuk read dan mutation workflow utama, serta tidak menulis data server ke localStorage demo.
- Logout Local Demo tidak menyentuh session API.
- Logout Server API tidak menjalankan reset demo dan tidak menghapus snapshot demo lokal.
- Mutation Server API memanggil endpoint backend dan tidak pernah mengubah `InMemoryInventoryRepository`.

Default container masih `LOCAL_DEMO`, sehingga local persistence tetap bisa berjalan tanpa backend.

## 5. Hasil Audit Phase 2D-1

- Local Demo hanya menerima `InMemoryInventoryRepository` dan `KelotraPersistence`.
- Server API screen hanya menerima remote repository dari `KelotraRemoteApiContainer`.
- Web/Wasm memakai key berbeda: `kelotra.demo.state.v1` dan `kelotra.remote.session.v1`.
- Logout/reset Local Demo tidak menghapus session API.
- Logout Server API tidak menghapus snapshot demo.
- Mutation remote tidak menyentuh repository lokal.

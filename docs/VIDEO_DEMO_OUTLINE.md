# Video Demo Outline Kelotra

Dokumen ini merangkum alur video demo berdasarkan [DEMO_SCRIPT.md](DEMO_SCRIPT.md). Gunakan data development/demo, jangan tampilkan token, `.env`, password yang sedang diketik, atau secret.

## Versi 3-5 Menit

| Timestamp | Scene | Aksi | Narasi Singkat |
|---|---|---|---|
| 00:00-00:20 | Intro | Tampilkan README atau mode chooser | "Kelotra adalah Asset & Inventory Management System untuk organisasi, kampus, sekolah, dan kepanitiaan." |
| 00:20-00:45 | Mode chooser | Klik atau sorot Local Demo dan Server API | "Aplikasi punya dua mode: Local Demo tanpa backend dan Server API untuk alur full-stack lokal." |
| 00:45-01:25 | Admin create asset | Login Admin, buka Data Aset, tampilkan form tambah aset | "Admin dapat mengelola aset dan kategori dengan validasi form." |
| 01:25-02:05 | Member borrow | Login Member, buka Jelajahi Aset, ajukan peminjaman | "Member dapat mencari aset, memilih tanggal dengan format Indonesia, dan mengirim pengajuan." |
| 02:05-02:40 | Admin approve | Login Admin, buka Peminjaman, setujui pengajuan | "Saat disetujui, stok tersedia berkurang dan status berubah menjadi dipinjam." |
| 02:40-03:20 | Member return | Login Member, buka Peminjaman Saya, ajukan pengembalian | "Member bisa mengajukan pengembalian dan menunggu verifikasi Admin." |
| 03:20-04:10 | Admin verify | Buka Pengembalian, verifikasi return | "Admin memverifikasi jumlah dan kondisi akhir aset. Jika baik, stok kembali bertambah." |
| 04:10-05:00 | Closing | Tampilkan dashboard, notifikasi, dan docs status | "Ini masih full-stack MVP lokal, belum production deployment, dengan roadmap lanjutan yang terdokumentasi." |

## Versi 5-7 Menit

| Timestamp | Scene | Aksi | Narasi Singkat |
|---|---|---|---|
| 00:00-00:35 | Intro masalah | Tampilkan mode chooser atau dashboard | "Banyak organisasi kecil masih mencatat inventaris dan peminjaman secara manual. Kelotra mencoba merapikan alur tersebut." |
| 00:35-01:05 | Tech stack | Tampilkan README bagian Tech Stack | "Stack yang digunakan: Kotlin Multiplatform, Compose Multiplatform, Ktor, PostgreSQL, Flyway, JWT, dan Docker Compose." |
| 01:05-01:45 | Local Demo | Masuk Local Demo, pilih Admin, tampilkan dashboard | "Local Demo tetap tersedia untuk eksplorasi tanpa backend dan tidak dicampur dengan data Server API." |
| 01:45-02:20 | Server API | Login Server API sebagai Admin | "Mode Server API memakai backend lokal dengan autentikasi JWT dan PostgreSQL." |
| 02:20-03:35 | Admin flow | Data Aset, Kategori, Peminjaman, Laporan | "Admin dapat mengelola master data, memantau stok, melihat pengajuan, dan membuka laporan inventory." |
| 03:35-04:45 | Member flow | Login Member, Jelajahi Aset, form peminjaman, Peminjaman Saya | "Member dapat mencari aset, mengajukan peminjaman, melihat status, dan mengajukan pengembalian." |
| 04:45-05:35 | Approval/return | Admin approve, Member return, Admin verify | "Lifecycle utama menjaga stok dan status peminjaman tetap konsisten." |
| 05:35-06:15 | Error handling | Tampilkan state backend unreachable/session expired bila tersedia | "Aplikasi juga menangani backend mati, retry, dan sesi berakhir." |
| 06:15-07:00 | Status dan roadmap | Tampilkan PROJECT_STATUS atau README batasan | "Statusnya full-stack MVP lokal. Belum production deployment, iOS belum manual verified, dan beberapa alur Android masih perlu pengujian lanjutan." |

# Video Demo Script Short Kelotra

Script ini disiapkan untuk rekaman demo 3-5 menit. Gunakan gaya bicara natural, jangan membaca terlalu kaku, dan jangan tampilkan token, `.env`, password yang sedang diketik, atau data sensitif.

## 00:00-00:25 - Intro Masalah

"Halo, saya ingin memperkenalkan Kelotra, sebuah Asset & Inventory Management System untuk organisasi, kampus, sekolah, atau kepanitiaan.

Masalah yang ingin diselesaikan cukup dekat dengan banyak organisasi kecil: data aset sering tersebar di spreadsheet, status peminjaman sulit dilacak, dan stok barang bisa berubah tanpa riwayat yang jelas. Kelotra saya buat sebagai studi kasus full-stack MVP lokal untuk merapikan alur tersebut."

## 00:25-00:50 - Mode Chooser

"Di awal aplikasi ada dua mode. Local Demo berjalan tanpa backend, cocok untuk eksplorasi cepat. Server API memakai backend Ktor, PostgreSQL, Flyway, JWT, dan Docker Compose.

Dua mode ini sengaja dipisahkan supaya data demo lokal tidak bercampur dengan data backend."

## 00:50-01:35 - Admin Dashboard dan Data Aset

"Sekarang saya masuk sebagai Admin atau Divisi Logistik.

Dashboard Admin menampilkan total aset, stok tersedia, aset dipinjam, aset rusak, aktivitas terbaru, dan ringkasan kategori. Dari sini Admin bisa membuka Data Aset untuk melihat inventaris dalam tabel, mengelola kategori, dan memantau status barang.

Di tahap portfolio ini data sudah tersambung ke Server API lokal, sementara Local Demo tetap tersedia sebagai fallback tanpa backend."

## 01:35-02:20 - Member Borrow dan Date Picker

"Berikutnya saya masuk sebagai Member. Member dapat membuka Jelajahi Aset, mencari barang yang tersedia, lalu mengajukan peminjaman.

Pada form peminjaman, tanggal memakai format Indonesia `dd-MM-yyyy` dan bisa dipilih dari date picker Compose Multiplatform. Saat dikirim ke backend, format tetap dikonversi ke ISO `yyyy-MM-dd`, jadi UI ramah pengguna tanpa mengubah kontrak API."

## 02:20-02:55 - Duplicate Borrowing

"Kelotra juga punya proteksi duplicate borrowing. Jika Member masih punya pengajuan atau peminjaman aktif untuk aset yang sama, aplikasi menampilkan popup agar pengajuan tidak dobel.

Validasi seperti ini penting untuk menjaga stok dan status aset tetap konsisten, bahkan di level MVP."

## 02:55-03:35 - Return, Notification, dan Error Handling

"Setelah peminjaman disetujui Admin, Member bisa mengajukan pengembalian dari halaman Peminjaman Saya. Admin kemudian memverifikasi pengembalian dan kondisi akhir aset.

Member menerima notifikasi untuk status pengajuan, persetujuan, penolakan, dan pengembalian. Aplikasi juga punya feedback untuk kondisi error seperti Server API tidak dapat dijangkau atau sesi berakhir."

## 03:35-04:15 - Closing Status dan Roadmap

"Status Kelotra saat ini adalah full-stack MVP lokal untuk portfolio. Project ini belum production-ready dan belum production deployment. iOS juga belum manual verified, dan Android submit borrowing masih saya catat partial.

Roadmap berikutnya adalah memperkuat testing Android, verifikasi iOS di macOS, menyiapkan offline sync untuk mode Server API, dan menambahkan fitur seperti export laporan, QR scanner, serta upload foto aset.

Terima kasih sudah menonton. Saya terbuka untuk feedback arsitektur, UX, maupun ide pengembangan Kelotra berikutnya."

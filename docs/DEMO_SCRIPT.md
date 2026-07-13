# Demo Script Kelotra

Naskah ini dirancang untuk demo 5-7 menit dalam konteks portfolio, kampus, atau presentasi project.

## 1. Pembukaan

"Halo, saya ingin memperkenalkan Kelotra, sebuah Asset & Inventory Management System untuk organisasi, kampus, sekolah, atau kepanitiaan.

Masalah yang ingin diselesaikan cukup sederhana: banyak organisasi punya aset seperti proyektor, stand mic, kabel roll, kursi, banner, atau perlengkapan acara, tetapi pencatatan stok, kondisi, peminjaman, dan pengembalian sering tersebar di spreadsheet atau chat. Kelotra mencoba membuat alur itu lebih rapi dalam satu aplikasi."

## 2. Tech Stack

"Kelotra dibangun dengan Kotlin Multiplatform dan Compose Multiplatform. UI utamanya berada di shared module sehingga bisa dipakai di Android dan Web.

Untuk backend, Kelotra memakai Ktor Server, PostgreSQL, Flyway migration, JWT Auth, dan Ktor Client di sisi client. Project ini juga punya Docker Compose untuk menjalankan PostgreSQL development lokal."

Poin singkat:

- Kotlin Multiplatform.
- Compose Multiplatform shared UI.
- Web/Wasm dan Web/JS fallback.
- Android.
- Ktor + PostgreSQL.
- JWT Auth.

## 3. Dua Mode Aplikasi

"Kelotra punya dua mode yang sengaja dipisahkan.

Pertama, Local Demo. Mode ini berjalan tanpa backend, cocok untuk demo cepat atau kondisi offline. Data dummy tersimpan lokal dan bisa di-reset.

Kedua, Server API. Mode ini memakai backend Ktor dan PostgreSQL, sehingga data dapat dibaca dan dimutasi melalui API lokal development."

Tunjukkan:

- Mode chooser.
- Local Demo.
- Server API.

## 4. Demo Admin

"Sekarang saya masuk sebagai Admin atau Divisi Logistik.

Di dashboard, Admin bisa melihat ringkasan total aset, aset tersedia, aset dipinjam, aset rusak, aktivitas terbaru, dan ringkasan kategori."

Alur klik:

1. Pilih Server API.
2. Login Admin: `admin@kelotra.local`.
3. Buka Dashboard.
4. Buka Kategori.
5. Tambah kategori contoh.
6. Buka Data Aset.
7. Tambah aset contoh dengan stok 5.
8. Buka Laporan.

Narasi:

"Admin dapat mengelola kategori dan aset. Data yang dibuat di mode Server API masuk ke backend, bukan ke Local Demo."

## 5. Demo Member

"Berikutnya saya masuk sebagai Member atau peminjam. Role Member hanya melihat menu yang relevan: Beranda, Jelajahi Aset, Peminjaman Saya, Notifikasi, dan Profil."

Alur klik:

1. Logout Admin.
2. Login Member: `nadia@kelotra.local`.
3. Buka Jelajahi Aset.
4. Cari aset uji.
5. Klik Ajukan Peminjaman.
6. Isi jumlah, kontak, kegiatan, tanggal pinjam, dan batas kembali.
7. Tunjukkan date field `dd-MM-yyyy` dan date picker.
8. Submit peminjaman.

Narasi:

"Tanggal ditampilkan dalam format Indonesia `dd-MM-yyyy`, tetapi saat dikirim ke backend tetap dikonversi ke ISO `yyyy-MM-dd`."

## 6. Duplicate Borrowing Protection

"Jika Member mencoba meminjam aset yang sama lagi saat masih punya pengajuan aktif, aplikasi menampilkan popup active borrowing. Ini menjaga agar satu user tidak membuat pengajuan ganda untuk aset yang sama."

Alur klik:

1. Dari Jelajahi Aset, coba ajukan peminjaman aset yang sama.
2. Tunjukkan popup duplicate borrowing.

## 7. Demo Workflow Approve dan Return

"Sekarang alur berpindah kembali ke Admin.

Admin melihat pengajuan peminjaman, lalu menyetujui. Setelah disetujui, stok tersedia akan turun. Pada contoh regression sebelumnya, stok turun dari 5 menjadi 3."

Alur klik:

1. Logout Member.
2. Login Admin.
3. Buka Peminjaman.
4. Approve pengajuan.
5. Buka Data Aset atau Dashboard untuk melihat stok turun.

Narasi lanjutan:

"Setelah aset dipakai, Member dapat mengajukan pengembalian. Admin kemudian memverifikasi kondisi akhir. Untuk kondisi GOOD, stok tersedia bertambah kembali."

Alur klik:

1. Login Member.
2. Buka Peminjaman Saya.
3. Ajukan Pengembalian.
4. Pilih tanggal dari date picker.
5. Login Admin.
6. Buka Pengembalian.
7. Verify GOOD.
8. Buka Dashboard/Laporan.
9. Tunjukkan stok naik kembali dan aktivitas tercatat.

## 8. Notifikasi

"Setiap perubahan penting menghasilkan notifikasi untuk Member, seperti peminjaman disetujui, pengembalian sedang diverifikasi, dan pengembalian berhasil dikonfirmasi. Notifikasi juga bisa ditandai sebagai dibaca."

Alur klik:

1. Login Member.
2. Buka Notifikasi.
3. Klik Tandai Dibaca.
4. Tunjukkan popup sukses.

## 9. Error Handling

"Kelotra juga menangani beberapa kondisi error yang umum terjadi saat demo backend lokal.

Jika backend dimatikan saat user masih login, aplikasi menampilkan pesan Indonesia 'Server tidak dapat dijangkau' dan tombol 'Coba lagi'. Setelah backend hidup lagi, user dapat retry tanpa session langsung terhapus.

Jika token invalid atau session expired, aplikasi menampilkan 'Sesi Berakhir' dan mengarahkan kembali ke Login Server API."

Tunjukkan bila waktu cukup:

- Backend down + retry.
- Session expired popup.

## 10. Status Project

"Saat ini Kelotra sudah menjadi full-stack MVP lokal. Web/Wasm workflow utama sudah PASS, Android emulator sudah berhasil login dan membaca data, dan Local Demo tetap bisa dipakai tanpa backend.

Ada batasan yang sengaja saya tulis jujur: iOS belum diverifikasi karena environment Windows, Android submit borrowing belum diklaim PASS, dan kondisi return DAMAGED/LOST belum diklik manual di UI walaupun sudah dicakup test/API sebelumnya."

## 11. Penutup

"Roadmap berikutnya adalah melengkapi verification iOS, menambah Android instrumented test, menguji DAMAGED/LOST manual, dan merancang cache/offline server mode tanpa mencampur Local Demo dengan Server API.

Kelotra menunjukkan bagaimana satu shared Kotlin/Compose codebase bisa dipakai untuk membangun aplikasi inventaris yang berjalan di Web dan Android dengan backend Ktor yang realistis."

## Checklist Presenter

- Backend lokal hidup.
- Web/Wasm hidup.
- Database punya seed user Admin dan Member.
- Jangan tampilkan `.env` atau JWT secret.
- Siapkan data uji yang rapi.
- Siapkan fallback cerita jika Android emulator lambat.

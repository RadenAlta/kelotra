# Video Recording Checklist Kelotra

Checklist ini dipakai sebelum merekam demo Kelotra. Tidak perlu merekam video dari Codex; dokumen ini hanya panduan persiapan.

## Setup Rekaman

- [ ] Resolusi rekaman desktop: 1920 x 1080 jika memungkinkan.
- [ ] Alternatif resolusi ringan: 1280 x 720.
- [ ] Browser zoom: 100%.
- [ ] Gunakan browser desktop untuk alur Web/Wasm.
- [ ] Jika merekam Android, pastikan emulator aktif dan resolusi portrait stabil.
- [ ] Audio microphone sudah dicek.
- [ ] Tidak ada notifikasi desktop yang mengganggu.
- [ ] Folder output video sudah disiapkan.

## Environment

- [ ] PostgreSQL lokal hidup.
- [ ] Ktor server hidup di `http://127.0.0.1:8091`.
- [ ] Web/Wasm hidup di `http://localhost:8080/`.
- [ ] CORS mengizinkan port Web yang dipakai.
- [ ] Akun demo local development siap:
  - `admin@kelotra.local`
  - `nadia@kelotra.local`
- [ ] Jangan tampilkan password saat diketik.
- [ ] Jangan tampilkan `.env`, JWT token, Authorization header, database password, atau secret.

## Urutan Scene 3-5 Menit

- [ ] Intro singkat: masalah inventaris organisasi.
- [ ] Mode chooser: Local Demo dan Server API.
- [ ] Login Admin Server API.
- [ ] Admin dashboard.
- [ ] Admin Data Aset.
- [ ] Login Member.
- [ ] Member Jelajahi Aset.
- [ ] Form Ajukan Peminjaman dan date picker.
- [ ] Duplicate borrowing popup atau alur pengajuan.
- [ ] Peminjaman Saya.
- [ ] Error backend tidak terjangkau jika ingin menunjukkan resilience.
- [ ] Closing: status full-stack MVP lokal dan roadmap.

## Data Uji yang Perlu Siap

- [ ] Kategori aset tersedia.
- [ ] Aset seed tersedia: Stand Mic, Kabel Roll, Proyektor Epson, Kursi Lipat, Banner Event.
- [ ] Minimal satu peminjaman aktif untuk demo duplicate borrowing.
- [ ] Minimal satu data peminjaman Member untuk halaman Peminjaman Saya.
- [ ] Dashboard Admin memiliki data yang cukup agar tidak terlihat kosong.

## Sebelum Upload

- [ ] Tonton ulang video penuh.
- [ ] Pastikan tidak ada token/secret/password yang terlihat.
- [ ] Pastikan klaim tetap jujur: full-stack MVP lokal, belum production-ready.
- [ ] Pastikan iOS tidak diklaim manual verified.
- [ ] Pastikan Android submit borrowing tidak diklaim PASS.
- [ ] Export file video dengan nama jelas, misalnya `kelotra-demo-3min.mp4`.

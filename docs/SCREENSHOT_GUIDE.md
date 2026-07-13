# Screenshot Guide Kelotra

Panduan ini membantu mengambil screenshot portfolio Kelotra secara konsisten. Gunakan data demo lokal atau data Server API development. Jangan tampilkan secret, `.env`, token JWT, atau log yang berisi credential.

## Rekomendasi Umum

- Gunakan browser desktop dengan lebar sekitar 1280 px untuk screenshot Web.
- Gunakan emulator Android portrait untuk screenshot mobile.
- Pastikan backend hidup sebelum mengambil screenshot Server API.
- Pakai data uji yang rapi dan mudah dibaca.
- Jangan klaim alur sebagai PASS hanya dari screenshot; status verifikasi tetap mengacu ke `docs/MANUAL_TEST_PLAN.md`.

## Format Nama File

Gunakan nomor urut dan nama pendek:

```text
01-mode-chooser.png
02-local-role-selector.png
03-local-admin-dashboard.png
04-local-reset-demo.png
05-server-login.png
06-admin-dashboard.png
07-admin-categories.png
08-admin-assets.png
09-admin-asset-form.png
10-admin-borrowing-pending.png
11-admin-return-verification.png
12-admin-inventory-report.png
13-member-home.png
14-member-browse-assets.png
15-member-borrowing-form-date-picker.png
16-member-duplicate-borrowing-popup.png
17-member-my-borrowings.png
18-member-return-request-date-picker.png
19-member-notifications.png
20-error-server-unreachable.png
21-error-session-ended.png
22-android-member-login.png
23-android-member-home.png
24-android-browse-assets.png
25-android-my-borrowings.png
26-android-local-admin-dashboard.png
```

## 1. Mode Chooser

Ambil:

- Local Demo option.
- Server API option.
- Catatan bahwa Local Demo tidak membutuhkan server.

File:

- `01-mode-chooser.png`

## 2. Local Demo

Ambil:

- Role selector Admin/Anggota.
- Dashboard Admin lokal.
- Reset data demo confirmation.

File:

- `02-local-role-selector.png`
- `03-local-admin-dashboard.png`
- `04-local-reset-demo.png`

## 3. Server API Login

Ambil:

- Login Server API.
- Popup invalid login jika ingin menunjukkan error handling.

File:

- `05-server-login.png`
- `05b-invalid-login-popup.png`

Catatan: jangan tampilkan password sedang diketik.

## 4. Admin

Ambil:

- Dashboard Admin.
- Kategori.
- Data Aset.
- Form Tambah Aset.
- Peminjaman pending.
- Pengembalian.
- Laporan inventory.
- Profil atau logout dialog bila perlu.

File:

- `06-admin-dashboard.png`
- `07-admin-categories.png`
- `08-admin-assets.png`
- `09-admin-asset-form.png`
- `10-admin-borrowing-pending.png`
- `11-admin-return-verification.png`
- `12-admin-inventory-report.png`

## 5. Member

Ambil:

- Beranda Member.
- Jelajahi Aset.
- Form Ajukan Peminjaman dengan field tanggal `dd-MM-yyyy`.
- Date picker.
- Duplicate borrowing popup.
- Peminjaman Saya.
- Return request date picker.
- Notifikasi.

File:

- `13-member-home.png`
- `14-member-browse-assets.png`
- `15-member-borrowing-form-date-picker.png`
- `16-member-duplicate-borrowing-popup.png`
- `17-member-my-borrowings.png`
- `18-member-return-request-date-picker.png`
- `19-member-notifications.png`

## 6. Error State

Ambil:

- Backend mati: popup atau state "Server tidak dapat dijangkau."
- Session invalid: popup "Sesi Berakhir."
- Tombol "Coba lagi" pada state error.

File:

- `20-error-server-unreachable.png`
- `21-error-session-ended.png`

## 7. Android Emulator

Ambil:

- Login Member.
- Beranda Member.
- Jelajahi Aset.
- Peminjaman Saya.
- Local Demo Admin.

File:

- `22-android-member-login.png`
- `23-android-member-home.png`
- `24-android-browse-assets.png`
- `25-android-my-borrowings.png`
- `26-android-local-admin-dashboard.png`

Status terakhir: Android login/read/navigation/logout/local demo sudah PASS, tetapi submit borrowing Android masih PARTIAL.

## Checklist Sebelum Upload Portfolio

- Tidak ada token, secret, `.env`, atau password terlihat.
- Screenshot sesuai status verifikasi yang jujur.
- Nama file berurutan.
- Screenshot Web dan Android tidak tercampur tanpa label.
- Batasan project tetap dijelaskan di README atau Project Status.

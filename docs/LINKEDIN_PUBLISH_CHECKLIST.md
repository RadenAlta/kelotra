# LinkedIn Publish Checklist Kelotra

Checklist ini dipakai sebelum mempublikasikan Kelotra di LinkedIn. Fokusnya adalah menjaga post tetap siap dibaca, visualnya rapi, dan klaim project tetap jujur.

## Sebelum Posting

- [ ] Buka ulang [LINKEDIN_FINAL_POST.md](LINKEDIN_FINAL_POST.md) dan gunakan bagian `Post Final`.
- [ ] Pastikan repository GitHub sudah public atau bisa diakses oleh audiens yang dituju.
- [ ] Pastikan semua screenshot yang dipilih ada di `docs/screenshots/`.
- [ ] Jangan upload screenshot terminal, `.env`, token, password yang sedang diketik, atau `Authorization` header.
- [ ] Jangan menyebut Kelotra sebagai production-ready.
- [ ] Jangan mengklaim production deployment.
- [ ] Jangan mengklaim iOS sudah manual verified.
- [ ] Jangan mengklaim Android submit borrowing sudah PASS.
- [ ] Sebut status dengan jelas: full-stack MVP lokal untuk portfolio.

## Link GitHub

Gunakan link repository berikut pada post atau komentar pertama:

```text
https://github.com/RadenAlta/kelotra
```

## Urutan Upload Screenshot

Urutan ini dibuat agar pembaca melihat cerita produk dari gambaran besar ke workflow dan error handling.

1. `01-mode-chooser.png`
   Caption: Kelotra memisahkan Local Demo dan Server API agar demo offline tidak bercampur dengan data backend.
2. `06-admin-dashboard.png`
   Caption: Dashboard Admin menampilkan ringkasan stok, status aset, aktivitas terbaru, dan kategori.
3. `08-admin-assets.png`
   Caption: Admin dapat mengelola data aset dari Server API lokal dengan tampilan tabel yang rapi.
4. `12-admin-inventory-report.png`
   Caption: Laporan inventory membantu melihat komposisi aset dan kondisi stok secara ringkas.
5. `15-member-borrowing-form-date-picker.png`
   Caption: Member dapat mengajukan peminjaman dengan date picker dan format tanggal Indonesia.
6. `16-member-duplicate-borrowing-popup.png`
   Caption: Proteksi duplicate borrowing mencegah pengajuan aktif ganda untuk aset yang sama.
7. `19-member-notifications.png`
   Caption: Notifikasi memberi feedback status peminjaman dan pengembalian kepada Member.
8. `20-error-server-unreachable.png`
   Caption: UI tetap memberi pesan jelas saat Server API lokal tidak dapat dijangkau.

## Setelah Posting

- [ ] Simpan link post LinkedIn di dokumen publikasi internal atau catatan pribadi.
- [ ] Cek preview post dari desktop dan mobile LinkedIn.
- [ ] Pastikan screenshot tampil dalam urutan yang benar.
- [ ] Balas feedback awal dengan konteks bahwa project adalah MVP lokal.
- [ ] Catat masukan teknis yang layak masuk roadmap berikutnya.

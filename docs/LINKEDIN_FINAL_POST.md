# LinkedIn Final Post Kelotra

Dokumen ini berisi post final yang siap copy-paste untuk publikasi LinkedIn, beserta rekomendasi screenshot dan caption singkat.

## Post Final

Saya baru menyelesaikan Kelotra, sebuah Asset & Inventory Management System untuk organisasi, kampus, sekolah, dan kepanitiaan.

Kelotra saya bangun sebagai full-stack MVP lokal menggunakan Kotlin Multiplatform, Compose Multiplatform, Ktor, PostgreSQL, Flyway, JWT, dan Docker Compose. Fokus utamanya adalah membuat shared UI lintas Android dan Web, dengan backend lokal untuk mode Server API.

Fitur utama yang sudah tersedia:

- CRUD aset dan kategori
- Workflow peminjaman aset
- Approval dan reject oleh Admin
- Return request oleh Member
- Verify return oleh Admin
- Notifikasi
- Dashboard dan laporan inventory
- Mode Local Demo tanpa backend
- Mode Server API dengan autentikasi JWT

Hal yang paling banyak saya pelajari dari project ini adalah full-stack Kotlin Multiplatform, pemisahan Local Demo dan Server API, API contract, authentication, persistence, manual regression testing, dan dokumentasi portfolio yang jujur.

Status saat ini: Kelotra adalah full-stack MVP lokal. Project ini belum production-ready dan belum production deployment. iOS belum manual verified, dan Android submit borrowing masih saya catat partial.

Saya terbuka untuk feedback, saran arsitektur, atau ide peningkatan agar Kelotra bisa makin matang sebagai studi kasus produk inventory lintas platform.

#Kotlin #KotlinMultiplatform #ComposeMultiplatform #Ktor #PostgreSQL #AndroidDevelopment #WebDevelopment #SoftwareEngineering #PortfolioProject

## Rekomendasi Screenshot

- `01-mode-chooser.png`
- `06-admin-dashboard.png`
- `08-admin-assets.png`
- `15-member-borrowing-form-date-picker.png`
- `16-member-duplicate-borrowing-popup.png`
- `20-error-server-unreachable.png`

## Caption Screenshot

- `01-mode-chooser.png`: Kelotra memisahkan Local Demo dan Server API agar demo offline tidak bercampur dengan data backend.
- `06-admin-dashboard.png`: Dashboard Admin menampilkan ringkasan aset, stok, aktivitas terbaru, dan kategori.
- `08-admin-assets.png`: Data Aset membantu Admin mengelola inventaris dari Server API lokal.
- `15-member-borrowing-form-date-picker.png`: Form peminjaman memakai date picker dengan format Indonesia `dd-MM-yyyy`.
- `16-member-duplicate-borrowing-popup.png`: Proteksi duplicate borrowing mencegah pengajuan aktif ganda untuk aset yang sama.
- `20-error-server-unreachable.png`: UI memberi feedback saat Server API lokal tidak dapat dijangkau.

## Catatan Publikasi

- Project adalah full-stack MVP lokal.
- Belum production-ready.
- Belum production deployment.
- iOS belum manual verified.
- Android submit borrowing masih partial.
- Terbuka untuk feedback.

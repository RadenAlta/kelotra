# Portfolio Summary Kelotra

## Ringkasan 1 Paragraf - Bahasa Indonesia

Kelotra adalah full-stack MVP lokal untuk Asset & Inventory Management System yang ditujukan bagi organisasi, kampus, sekolah, dan kepanitiaan. Project ini menggunakan Kotlin Multiplatform dan Compose Multiplatform untuk shared UI Android/Web, Ktor sebagai backend, PostgreSQL untuk persistence, Flyway untuk migration, JWT untuk autentikasi, serta role Admin/Member untuk mengelola aset, kategori, peminjaman, pengembalian, notifikasi, dashboard, dan laporan inventory.

## Ringkasan 1 Paragraph - English

Kelotra is a local full-stack MVP for an Asset & Inventory Management System designed for organizations, campuses, schools, and event committees. It uses Kotlin Multiplatform and Compose Multiplatform for shared Android/Web UI, Ktor for the backend, PostgreSQL for persistence, Flyway for migrations, JWT for authentication, and Admin/Member roles to manage assets, categories, borrowing, returns, notifications, dashboard, and inventory reports.

## Ringkasan 3 Bullet - Bahasa Indonesia

- Membangun shared Compose UI lintas Android dan Web dengan role navigation untuk Admin dan Member.
- Mengimplementasikan backend Ktor, PostgreSQL, Flyway, JWT, API contract, dan workflow peminjaman/pengembalian.
- Menyediakan dua mode terpisah: Local Demo tanpa backend dan Server API untuk full-stack MVP lokal.

## 3-Bullet Summary - English

- Built shared Compose UI across Android and Web with role-based navigation for Admin and Member users.
- Implemented Ktor backend, PostgreSQL persistence, Flyway migrations, JWT authentication, API contract, and borrowing/return workflows.
- Provided two separate modes: Local Demo without backend and Server API for a local full-stack MVP.

## Ringkasan Teknis - Bahasa Indonesia

Kelotra memakai Kotlin Multiplatform untuk membagi domain, state, dan UI lintas target. Compose Multiplatform digunakan untuk membangun UI responsif dengan navigation berbeda untuk desktop/web dan mobile. Backend Ktor menyediakan REST API dengan JWT authentication, PostgreSQL persistence, dan Flyway migration. Client memiliki fondasi remote API untuk read/mutation tanpa menghapus Local Demo dan InMemoryInventoryRepository.

## Technical Summary - English

Kelotra uses Kotlin Multiplatform to share domain, state, and UI across targets. Compose Multiplatform powers a responsive UI with separate desktop/web and mobile navigation patterns. The Ktor backend exposes REST APIs with JWT authentication, PostgreSQL persistence, and Flyway migrations. The client includes remote API read/mutation foundations while preserving Local Demo and the in-memory repository.

## Problem-Solution - Bahasa Indonesia

Masalah: organisasi kecil sering mengelola aset, peminjaman, dan pengembalian barang secara manual sehingga stok dan status barang sulit dilacak.

Solusi: Kelotra menyediakan MVP lintas platform untuk mencatat aset/kategori, mengajukan peminjaman, melakukan approval, mengajukan pengembalian, memverifikasi kondisi aset, dan melihat ringkasan inventory melalui dashboard dan laporan.

## Problem-Solution - English

Problem: small organizations often manage assets, borrowing, and returns manually, making stock and item status difficult to track.

Solution: Kelotra provides a cross-platform MVP to manage assets/categories, submit borrowing requests, approve or reject requests, request returns, verify asset condition, and monitor inventory through dashboard and reports.

## Ringkasan untuk CV - Bahasa Indonesia

Membangun Kelotra, MVP asset and inventory management berbasis Kotlin Multiplatform dengan shared Compose UI, backend Ktor, PostgreSQL persistence, Flyway migration, JWT authentication, dan workflow peminjaman berbasis role Admin/Member.

## CV Summary - English

Built Kelotra, a Kotlin Multiplatform asset and inventory management MVP with shared Compose UI, Ktor backend, PostgreSQL persistence, Flyway migrations, JWT authentication, and role-based borrowing workflows.

## Ringkasan untuk GitHub Profile - Bahasa Indonesia

Kelotra adalah portfolio full-stack Kotlin Multiplatform untuk sistem inventory lintas Android/Web, dengan Local Demo, Server API, autentikasi JWT, dan workflow peminjaman aset.

## GitHub Profile Summary - English

Kelotra is a full-stack Kotlin Multiplatform portfolio project for Android/Web inventory management, featuring Local Demo, Server API, JWT authentication, and asset borrowing workflows.

## Ringkasan untuk Interview - Bahasa Indonesia

Dalam Kelotra, saya fokus membangun aplikasi KMP yang tidak hanya tampil di UI, tetapi juga memiliki lifecycle data yang jelas. Saya memisahkan Local Demo dan Server API agar demo offline tetap aman, lalu menambahkan backend Ktor/PostgreSQL untuk persistence. Tantangan terpentingnya adalah menjaga role navigation, validasi form, lifecycle peminjaman/pengembalian, error handling, dan dokumentasi status project tetap konsisten.

## Interview Summary - English

In Kelotra, I focused on building a KMP app that goes beyond UI and has a clear data lifecycle. I separated Local Demo from Server API to keep offline demos safe, then added a Ktor/PostgreSQL backend for persistence. The main challenges were keeping role-based navigation, form validation, borrowing/return lifecycle, error handling, and project status documentation consistent.

# GitHub Repository Copy

Dokumen ini berisi copy siap pakai untuk memoles halaman repository GitHub Kelotra.

## Repository Description

Kotlin Multiplatform asset and inventory management MVP with Compose UI, Ktor API, PostgreSQL, JWT auth, and role-based workflow.

## About - Bahasa Indonesia

Kelotra adalah aplikasi Asset & Inventory Management System untuk organisasi, kampus, sekolah, dan kepanitiaan. Project ini dibangun sebagai full-stack MVP lokal dengan Kotlin Multiplatform, shared UI Compose Multiplatform, backend Ktor, PostgreSQL, Flyway migration, JWT authentication, dan workflow berbasis role Admin/Member.

Kelotra menyediakan dua mode demo yang dipisahkan dengan sengaja: Local Demo untuk eksplorasi tanpa backend, dan Server API untuk alur full-stack dengan data backend lokal. Fitur utama mencakup CRUD aset/kategori, pengajuan peminjaman, approval/reject, return request, verify return, notifikasi, dashboard, dan laporan inventory.

## About - English

Kelotra is an Asset & Inventory Management System for organizations, campuses, schools, and event committees. It is built as a local full-stack MVP using Kotlin Multiplatform, shared Compose Multiplatform UI, Ktor backend, PostgreSQL, Flyway migrations, JWT authentication, and Admin/Member role-based workflows.

Kelotra intentionally separates Local Demo mode from Server API mode. Local Demo works without a backend, while Server API demonstrates the full-stack borrowing and return lifecycle using a local backend and database. Core features include asset/category CRUD, borrowing requests, approval/rejection, return requests, return verification, notifications, dashboard, and inventory reports.

## Suggested GitHub Topics

- `kotlin`
- `kotlin-multiplatform`
- `compose-multiplatform`
- `ktor`
- `postgresql`
- `flyway`
- `jwt`
- `inventory-management`
- `asset-management`
- `android`
- `web`
- `portfolio-project`

## Pin Repository Description

Full-stack Kotlin Multiplatform portfolio project for asset inventory, borrowing approval, return verification, and role-based dashboards.

## Suggested README Highlights

- Shared Compose Multiplatform UI untuk Android dan Web.
- Dua mode yang jelas: Local Demo dan Server API.
- Backend Ktor dengan PostgreSQL, Flyway, dan JWT.
- Role Admin/Member dengan navigation dan permission berbeda.
- Workflow peminjaman/pengembalian lengkap untuk MVP lokal.
- Error handling untuk backend unreachable dan session expired.
- Dokumentasi portfolio: status, demo script, screenshot guide, video outline, dan public copy.
- Status verifikasi ditulis jujur, termasuk area yang masih partial/not run.

## Batasan yang Harus Tetap Jujur

- iOS target tersedia, tetapi belum manual verified.
- Android submit borrowing masih partial dan perlu pengujian manual lanjutan.
- Return condition `DAMAGED` dan `LOST` belum manual UI PASS.
- Belum ada production deployment.
- Belum ada offline sync untuk Server API.
- Belum production-ready dan belum memakai data organisasi nyata.

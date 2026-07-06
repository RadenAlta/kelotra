# Backend Phase 2C-1 Auth

Phase 2C-1 menambahkan authentication JWT untuk backend Kelotra. Client Android/Web belum dihubungkan ke API dan masih memakai local demo repository.

## Dependency Baru

Dependency hanya ditambahkan pada modul `:server`.

- `ktor-server-auth`: plugin authentication resmi Ktor.
- `ktor-server-auth-jwt`: dukungan JWT resmi Ktor, kompatibel dengan Ktor `3.5.0` yang sudah dipakai server.
- `org.mindrot:jbcrypt:0.4`: BCrypt password verification di JVM. BCrypt dipilih karena umum dipakai, salted, adaptif, dan tidak menyimpan password plaintext.

Tidak ada dependency client KMP yang ditambahkan.

## Environment JWT

Tambahkan nilai lokal pada `.env`:

```text
JWT_SECRET=<secret-lokal-minimal-32-karakter>
JWT_ISSUER=kelotra-server
JWT_AUDIENCE=kelotra-client
JWT_REALM=Kelotra API
JWT_EXPIRES_IN_MINUTES=60
```

`JWT_SECRET` wajib minimal 32 karakter dan tidak boleh placeholder. Secret tidak pernah ditulis ke source code dan tidak dilog.

Contoh membuat secret lokal PowerShell:

```powershell
[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(48))
```

Jangan memakai secret development untuk production.

## Migration 004

File:

```text
server/db/migrations/004_auth_password_hashes.sql
```

Isi migration:

- Menambahkan enum activity `AUTH_LOGIN_SUCCESS`.
- Mengisi `password_hash` BCrypt untuk user seed development.
- Menyelaraskan unit seed Admin dan Member.

Migration tidak menyimpan password plaintext. Password development hanya didokumentasikan di file ini.

## Kredensial Development

Kredensial ini hanya untuk local development/demo.

- Admin: `admin@kelotra.local` / `Kelotra123!`
- Member: `nadia@kelotra.local` / `Kelotra123!`

Jangan gunakan kredensial ini pada production dan jangan tampilkan di UI aplikasi.

## Endpoint Auth

`POST /api/v1/auth/login`

```json
{
  "email": "admin@kelotra.local",
  "password": "Kelotra123!"
}
```

Response sukses:

```json
{
  "token": "jwt-token",
  "tokenType": "Bearer",
  "expiresInMinutes": 60,
  "user": {
    "id": "uuid",
    "name": "Dimas Arya",
    "email": "admin@kelotra.local",
    "role": "ADMIN",
    "unit": "Admin / Divisi Logistik"
  }
}
```

`GET /api/v1/auth/me`

```text
Authorization: Bearer <jwt-token>
```

Response sukses:

```json
{
  "id": "uuid",
  "name": "Nadia Putri",
  "email": "nadia@kelotra.local",
  "role": "MEMBER",
  "unit": "Anggota / Peminjam",
  "contact": "0812-3456-7890"
}
```

## Contoh PowerShell

Jalankan PostgreSQL:

```powershell
docker compose up -d postgres
```

Jalankan server:

```powershell
$env:SERVER_PORT="8091"
$env:JWT_SECRET="<secret-lokal-minimal-32-karakter>"
.\gradlew.bat :server:run --console=plain
```

Login Admin:

```powershell
$base = "http://127.0.0.1:8091"
$login = Invoke-RestMethod "$base/api/v1/auth/login" `
  -Method POST `
  -ContentType "application/json" `
  -Body '{"email":"admin@kelotra.local","password":"Kelotra123!"}'

$headers = @{Authorization = "Bearer $($login.token)"}
Invoke-RestMethod "$base/api/v1/auth/me" -Headers $headers
Invoke-RestMethod "$base/api/v1/categories" -Headers $headers
```

Login Member:

```powershell
$memberLogin = Invoke-RestMethod "$base/api/v1/auth/login" `
  -Method POST `
  -ContentType "application/json" `
  -Body '{"email":"nadia@kelotra.local","password":"Kelotra123!"}'

$memberHeaders = @{Authorization = "Bearer $($memberLogin.token)"}
Invoke-RestMethod "$base/api/v1/borrowings/me" -Headers $memberHeaders
```

## Development Actor Fallback

Header ini tetap tersedia untuk compatibility testing sementara:

```text
X-Kelotra-Dev-User-Id: <uuid user seed>
```

Aturan:

- Hanya aktif pada `APP_ENV=development`.
- Tidak dipakai jika `Authorization: Bearer <jwt-token>` tersedia.
- Pada production, protected endpoint wajib memakai JWT valid.
- Role dan status aktif user tetap diambil dari database.

Fallback ini wajib dihapus sebelum production release.

## Error Auth

- `400 VALIDATION_ERROR`: email atau password kosong.
- `401 INVALID_CREDENTIALS`: email atau password salah.
- `401 TOKEN_INVALID`: token hilang atau tidak valid.
- `401 TOKEN_EXPIRED`: token kedaluwarsa.
- `401 USER_INACTIVE`: user token sudah nonaktif atau soft deleted.
- `403 FORBIDDEN`: role tidak diizinkan.

Login gagal selalu memakai pesan umum:

```text
Email atau kata sandi tidak valid.
```

## Test

Test server mencakup:

- Login Admin dan Member menghasilkan JWT.
- Login email/password salah mengembalikan `401` dengan pesan umum.
- Response login dan `/auth/me` tidak mengembalikan `password_hash`.
- Token valid membuka `/api/v1/auth/me`.
- Token invalid dan expired mengembalikan `401`.
- Admin JWT bisa membuat kategori.
- Member JWT ditolak saat membuat kategori.
- Member JWT bisa membuat borrowing.
- Member JWT tidak bisa membaca borrowing member lain.
- Development actor tetap bekerja hanya di development.
- Production menolak dev actor header tanpa JWT.
- JWT mendapat prioritas atas dev actor header.
- User yang dinonaktifkan setelah token dibuat ditolak.

## Batasan Phase Ini

Belum dilakukan:

- Remote Repository KMP.
- Integrasi Android/Web ke backend.
- Refresh token.
- Password reset.
- User registration.
- Production deployment.
- Reports/export.

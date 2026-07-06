ALTER TYPE activity_type ADD VALUE IF NOT EXISTS 'AUTH_LOGIN_SUCCESS';

UPDATE users
SET password_hash = '$2a$12$evp7ld/DWih7ad0pRGtNvemm62LmfuguodZS8MkVFCKUZxQE4APCO',
    unit = CASE lower(email)
        WHEN 'admin@kelotra.local' THEN 'Admin / Divisi Logistik'
        WHEN 'nadia@kelotra.local' THEN 'Anggota / Peminjam'
        ELSE unit
    END,
    updated_at = now()
WHERE lower(email) IN (
    'admin@kelotra.local',
    'nadia@kelotra.local',
    'raka@kelotra.local'
);

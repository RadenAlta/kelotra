INSERT INTO users (id, name, email, role, unit, contact)
VALUES
    ('00000000-0000-0000-0000-000000000001', 'Dimas Arya', 'admin@kelotra.local', 'ADMIN', 'Divisi Logistik', '0800-0000-0001'),
    ('00000000-0000-0000-0000-000000000002', 'Nadia Putri', 'nadia@kelotra.local', 'MEMBER', 'Anggota / Peminjam', '0812-3456-7890'),
    ('00000000-0000-0000-0000-000000000003', 'Raka Pratama', 'raka@kelotra.local', 'MEMBER', 'Panitia Acara', '0812-0000-0003')
ON CONFLICT (email) DO NOTHING;

INSERT INTO asset_categories (id, name, description, icon_name, created_by)
VALUES
    ('10000000-0000-0000-0000-000000000001', 'Audio', 'Perangkat audio dan kelengkapan suara.', 'audio', '00000000-0000-0000-0000-000000000001'),
    ('10000000-0000-0000-0000-000000000002', 'Elektronik', 'Perangkat elektronik pendukung kegiatan.', 'electronics', '00000000-0000-0000-0000-000000000001'),
    ('10000000-0000-0000-0000-000000000003', 'Perlengkapan Acara', 'Inventaris untuk kebutuhan acara dan kepanitiaan.', 'event', '00000000-0000-0000-0000-000000000001'),
    ('10000000-0000-0000-0000-000000000004', 'Promosi', 'Media publikasi dan kebutuhan promosi.', 'campaign', '00000000-0000-0000-0000-000000000001')
ON CONFLICT (id) DO NOTHING;

INSERT INTO assets (
    id,
    asset_code,
    name,
    category_id,
    total_quantity,
    available_quantity,
    condition,
    location,
    description,
    created_by
)
VALUES
    ('20000000-0000-0000-0000-000000000001', 'AST-001', 'Stand Mic', '10000000-0000-0000-0000-000000000001', 12, 8, 'GOOD', 'Gudang Event', 'Stand microphone untuk panggung dan seminar.', '00000000-0000-0000-0000-000000000001'),
    ('20000000-0000-0000-0000-000000000002', 'AST-002', 'Kabel Roll', '10000000-0000-0000-0000-000000000002', 20, 14, 'GOOD', 'Gudang Fakultas', 'Kabel roll untuk kebutuhan listrik acara.', '00000000-0000-0000-0000-000000000001'),
    ('20000000-0000-0000-0000-000000000003', 'AST-003', 'Proyektor Epson', '10000000-0000-0000-0000-000000000002', 4, 2, 'GOOD', 'Ruang Multimedia', 'Proyektor untuk presentasi kelas, rapat, dan seminar.', '00000000-0000-0000-0000-000000000001'),
    ('20000000-0000-0000-0000-000000000004', 'AST-004', 'Kursi Lipat', '10000000-0000-0000-0000-000000000003', 50, 42, 'DAMAGED', 'Aula Utama', 'Sebagian kursi perlu pengecekan engsel sebelum dipakai.', '00000000-0000-0000-0000-000000000001'),
    ('20000000-0000-0000-0000-000000000005', 'AST-005', 'Banner Event', '10000000-0000-0000-0000-000000000004', 6, 5, 'GOOD', 'Sekretariat Media', 'Banner reusable untuk booth dan area registrasi.', '00000000-0000-0000-0000-000000000001')
ON CONFLICT (asset_code) DO NOTHING;

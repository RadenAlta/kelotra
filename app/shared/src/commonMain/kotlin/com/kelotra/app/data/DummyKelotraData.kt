package com.kelotra.app.data

import com.kelotra.app.domain.model.ActivityType
import com.kelotra.app.domain.model.Asset
import com.kelotra.app.domain.model.AssetCategory
import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.AssetStatus
import com.kelotra.app.domain.model.CurrentUser
import com.kelotra.app.domain.model.InventoryActivity
import com.kelotra.app.domain.model.LoanRecord
import com.kelotra.app.domain.model.LoanStatus
import com.kelotra.app.domain.model.ReturnRecord
import com.kelotra.app.domain.model.UserRole

object DummyKelotraData {
    val adminUser = CurrentUser(
        id = "user-admin",
        name = "Dimas Arya",
        email = "logistik@kelotra.demo",
        unit = "Divisi Logistik",
        role = UserRole.ADMIN,
    )

    val memberUser = CurrentUser(
        id = "user-member",
        name = "Nadia Putri",
        email = "nadia@kelotra.demo",
        unit = "BEM Fakultas",
        role = UserRole.MEMBER,
    )

    val demoUsers = listOf(adminUser, memberUser)

    val categories = listOf(
        AssetCategory(
            id = "cat-electronics",
            name = "Elektronik",
            description = "Laptop, proyektor, kamera, dan perangkat pendukung acara.",
        ),
        AssetCategory(
            id = "cat-furniture",
            name = "Furniture",
            description = "Meja, kursi, lemari, dan perlengkapan ruang kerja.",
        ),
        AssetCategory(
            id = "cat-event",
            name = "Perlengkapan Event",
            description = "Tenda, sound system, backdrop, dan kebutuhan kepanitiaan.",
        ),
        AssetCategory(
            id = "cat-lab",
            name = "Laboratorium",
            description = "Perangkat praktikum, alat ukur, dan kit pembelajaran.",
        ),
    )

    val assets = listOf(
        Asset(
            id = "asset-001",
            code = "AST-EL-001",
            name = "Laptop Inventaris Lenovo ThinkPad",
            category = categories[0],
            location = "Ruang BEM",
            custodian = "Nadia Putri",
            status = AssetStatus.BORROWED,
            condition = AssetCondition.GOOD,
        ),
        Asset(
            id = "asset-002",
            code = "AST-EL-002",
            name = "Proyektor Epson EB-X49",
            category = categories[0],
            location = "Gudang Fakultas",
            custodian = "Dimas Arya",
            status = AssetStatus.AVAILABLE,
            condition = AssetCondition.GOOD,
        ),
        Asset(
            id = "asset-003",
            code = "AST-FN-011",
            name = "Meja Lipat Seminar",
            category = categories[1],
            location = "Aula Utama",
            custodian = "Unit Sarpras",
            status = AssetStatus.AVAILABLE,
            condition = AssetCondition.GOOD,
        ),
        Asset(
            id = "asset-004",
            code = "AST-EV-017",
            name = "Wireless Microphone Set",
            category = categories[2],
            location = "Ruang Multimedia",
            custodian = "Raka Maulana",
            status = AssetStatus.DAMAGED,
            condition = AssetCondition.DAMAGED,
        ),
        Asset(
            id = "asset-005",
            code = "AST-LB-004",
            name = "Mikroskop Binokuler",
            category = categories[3],
            location = "Lab Biologi",
            custodian = "Dr. Rani",
            status = AssetStatus.MAINTENANCE,
            condition = AssetCondition.MINOR_DAMAGE,
        ),
        Asset(
            id = "asset-006",
            code = "AST-EV-023",
            name = "Speaker Portable 15 Inch",
            category = categories[2],
            location = "Gudang Event",
            custodian = "Panitia Logistik",
            status = AssetStatus.BORROWED,
            condition = AssetCondition.GOOD,
        ),
        Asset(
            id = "asset-007",
            code = "AST-FN-019",
            name = "Kursi Susun Auditorium",
            category = categories[1],
            location = "Aula Utama",
            custodian = "Unit Sarpras",
            status = AssetStatus.AVAILABLE,
            condition = AssetCondition.GOOD,
        ),
        Asset(
            id = "asset-008",
            code = "AST-EL-014",
            name = "Kamera Dokumentasi Sony",
            category = categories[0],
            location = "Sekretariat Media",
            custodian = "Mira Safitri",
            status = AssetStatus.BORROWED,
            condition = AssetCondition.GOOD,
        ),
    )

    val loanRecords = listOf(
        LoanRecord(
            id = "loan-001",
            assetName = "Laptop Inventaris Lenovo ThinkPad",
            borrowerName = "Nadia Putri",
            unit = "BEM Fakultas",
            borrowedAt = "5 Juli 2026",
            dueAt = "12 Juli 2026",
            status = LoanStatus.ACTIVE,
        ),
        LoanRecord(
            id = "loan-002",
            assetName = "Speaker Portable 15 Inch",
            borrowerName = "Panitia Logistik",
            unit = "Seminar Nasional",
            borrowedAt = "4 Juli 2026",
            dueAt = "6 Juli 2026",
            status = LoanStatus.DUE_SOON,
        ),
        LoanRecord(
            id = "loan-003",
            assetName = "Kamera Dokumentasi Sony",
            borrowerName = "Mira Safitri",
            unit = "Tim Media",
            borrowedAt = "2 Juli 2026",
            dueAt = "5 Juli 2026",
            status = LoanStatus.OVERDUE,
        ),
    )

    val returnRecords = listOf(
        ReturnRecord(
            id = "return-001",
            assetName = "Proyektor Epson EB-X49",
            borrowerName = "Himpunan Mahasiswa Informatika",
            returnedAt = "5 Juli 2026",
            condition = AssetCondition.GOOD,
            note = "Sudah dicek dan siap dipakai kembali.",
        ),
        ReturnRecord(
            id = "return-002",
            assetName = "Meja Lipat Seminar",
            borrowerName = "Panitia Wisuda",
            returnedAt = "4 Juli 2026",
            condition = AssetCondition.GOOD,
            note = "Jumlah lengkap sesuai berita acara.",
        ),
        ReturnRecord(
            id = "return-003",
            assetName = "Wireless Microphone Set",
            borrowerName = "UKM Musik",
            returnedAt = "3 Juli 2026",
            condition = AssetCondition.DAMAGED,
            note = "Receiver perlu diperiksa sebelum dipinjamkan lagi.",
        ),
    )

    val recentActivities = listOf(
        InventoryActivity(
            id = "activity-001",
            title = "Proyektor dikembalikan",
            description = "HMI mengembalikan Proyektor Epson EB-X49 dalam kondisi baik.",
            timestamp = "Hari ini, 09.30",
            type = ActivityType.RETURNED,
        ),
        InventoryActivity(
            id = "activity-002",
            title = "Speaker dipinjam",
            description = "Panitia Logistik meminjam Speaker Portable untuk seminar.",
            timestamp = "Kemarin, 16.10",
            type = ActivityType.BORROWED,
        ),
        InventoryActivity(
            id = "activity-003",
            title = "Mikroskop masuk perawatan",
            description = "Lab Biologi menandai Mikroskop Binokuler perlu kalibrasi.",
            timestamp = "3 Juli 2026",
            type = ActivityType.MAINTENANCE,
        ),
        InventoryActivity(
            id = "activity-004",
            title = "Data kursi diperbarui",
            description = "Unit Sarpras memperbarui lokasi Kursi Susun Auditorium.",
            timestamp = "2 Juli 2026",
            type = ActivityType.UPDATED,
        ),
    )

    val dashboardMetrics: List<DashboardMetric>
        get() = listOf(
            DashboardMetric("Total aset", assets.size, "Semua barang terdaftar"),
            DashboardMetric("Tersedia", assets.count { it.status == AssetStatus.AVAILABLE }, "Siap dipinjam"),
            DashboardMetric("Dipinjam", assets.count { it.status == AssetStatus.BORROWED }, "Sedang digunakan"),
            DashboardMetric("Rusak", assets.count { it.status == AssetStatus.DAMAGED }, "Butuh tindak lanjut"),
        )

    val categorySummaries: List<CategorySummary>
        get() = categories.map { category ->
            CategorySummary(
                category = category,
                totalAssets = assets.count { it.category.id == category.id },
            )
        }
}

data class DashboardMetric(
    val label: String,
    val value: Int,
    val helper: String,
)

data class CategorySummary(
    val category: AssetCategory,
    val totalAssets: Int,
)

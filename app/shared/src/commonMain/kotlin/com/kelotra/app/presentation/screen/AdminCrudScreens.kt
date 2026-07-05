package com.kelotra.app.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kelotra.app.data.InMemoryInventoryRepository
import com.kelotra.app.data.RepositoryResult
import com.kelotra.app.domain.model.Asset
import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.Category
import com.kelotra.app.domain.validation.AssetFormData
import com.kelotra.app.domain.validation.AssetFormValidator
import com.kelotra.app.domain.validation.CategoryFormData
import com.kelotra.app.domain.validation.CategoryFormValidator
import com.kelotra.app.presentation.component.AssetConditionChip
import com.kelotra.app.presentation.component.InfoGrid
import com.kelotra.app.presentation.component.KelotraDialog
import com.kelotra.app.presentation.component.KelotraDialogType
import com.kelotra.app.presentation.component.LabelChip
import com.kelotra.app.presentation.component.PageHeader
import com.kelotra.app.presentation.component.SectionCard
import com.kelotra.app.presentation.theme.KelotraBorder
import com.kelotra.app.presentation.theme.KelotraCard
import com.kelotra.app.presentation.theme.KelotraDanger
import com.kelotra.app.presentation.theme.KelotraGreen
import com.kelotra.app.presentation.theme.KelotraMint
import com.kelotra.app.presentation.theme.KelotraMuted
import com.kelotra.app.presentation.theme.KelotraSurface
import com.kelotra.app.presentation.theme.KelotraText
import com.kelotra.app.presentation.theme.conditionContainerColor
import com.kelotra.app.presentation.theme.conditionContentColor

@Composable
fun AssetsScreen(
    repository: InMemoryInventoryRepository,
    dataVersion: Int,
    onDataChanged: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val assets = remember(dataVersion) { repository.getAssets() }
    val categories = remember(dataVersion) { repository.getCategories() }
    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<String?>(null) }
    var conditionFilter by remember { mutableStateOf<AssetCondition?>(null) }
    var availabilityFilter by remember { mutableStateOf(AvailabilityFilter.ALL) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var formMode by remember { mutableStateOf<AssetFormMode?>(null) }
    var detailAsset by remember { mutableStateOf<Asset?>(null) }
    var assetToDelete by remember { mutableStateOf<Asset?>(null) }
    var feedbackDialog by remember { mutableStateOf<CrudDialogState?>(null) }

    val filteredAssets = assets.filter { asset ->
        val query = searchQuery.trim()
        val matchesQuery = query.isBlank() ||
            asset.name.contains(query, ignoreCase = true) ||
            asset.assetCode.contains(query, ignoreCase = true)
        val matchesCategory = categoryFilter == null || asset.categoryId == categoryFilter
        val matchesCondition = conditionFilter == null || asset.condition == conditionFilter
        val matchesAvailability = when (availabilityFilter) {
            AvailabilityFilter.ALL -> true
            AvailabilityFilter.AVAILABLE -> asset.availableQuantity > 0
            AvailabilityFilter.UNAVAILABLE -> asset.availableQuantity == 0
        }

        matchesQuery && matchesCategory && matchesCondition && matchesAvailability
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeader(
                title = "Data Aset",
                subtitle = "Kelola aset organisasi, stok tersedia, kondisi, dan lokasi penyimpanan.",
            )
        }
        item {
            AssetSummaryCard(assets = assets, categories = categories)
        }
        item {
            AssetFilterPanel(
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                categories = categories,
                selectedCategoryId = categoryFilter,
                onCategorySelected = { categoryFilter = it },
                selectedCondition = conditionFilter,
                onConditionSelected = { conditionFilter = it },
                selectedAvailability = availabilityFilter,
                onAvailabilitySelected = { availabilityFilter = it },
                onAddAsset = { formMode = AssetFormMode.Create },
            )
        }
        item {
            errorMessage?.let { message ->
                StateMessageCard(
                    title = "Terjadi kesalahan",
                    message = message,
                    danger = true,
                )
            }
        }
        item {
            when {
                isLoading -> StateMessageCard(
                    title = "Memuat data aset",
                    message = "Data aset sedang disiapkan dari repository lokal.",
                )
                filteredAssets.isEmpty() -> StateMessageCard(
                    title = "Belum ada aset yang cocok",
                    message = "Ubah kata kunci atau filter untuk melihat data lain.",
                )
                else -> AssetResponsiveList(
                    assets = filteredAssets,
                    onDetail = { detailAsset = it },
                    onEdit = { formMode = AssetFormMode.Edit(it) },
                    onDelete = { asset ->
                        if (repository.hasActiveBorrowingsForAsset(asset.id)) {
                            feedbackDialog = CrudDialogState(
                                title = "Aset Tidak Bisa Dihapus",
                                message = "Aset ini masih memiliki peminjaman aktif. Selesaikan peminjaman terlebih dahulu sebelum menghapus aset.",
                                type = KelotraDialogType.ERROR,
                                primaryButtonText = "Mengerti",
                                onPrimaryClick = { feedbackDialog = null },
                            )
                        } else {
                            assetToDelete = asset
                        }
                    },
                )
            }
        }
    }

    formMode?.let { mode ->
        AssetFormDialog(
            mode = mode,
            categories = categories,
            onDismiss = { formMode = null },
            onSubmit = { form ->
                isLoading = true
                val result = when (mode) {
                    AssetFormMode.Create -> repository.createAsset(form)
                    is AssetFormMode.Edit -> repository.updateAsset(mode.asset.id, form)
                }
                isLoading = false

                when (result) {
                    is RepositoryResult.Success -> {
                        errorMessage = null
                        formMode = null
                        onDataChanged()
                    }
                    is RepositoryResult.Error -> errorMessage = result.message
                }
            },
        )
    }

    detailAsset?.let { asset ->
        AssetDetailDialog(
            asset = asset,
            onDismiss = { detailAsset = null },
            onEdit = {
                detailAsset = null
                formMode = AssetFormMode.Edit(asset)
            },
        )
    }

    assetToDelete?.let { asset ->
        ConfirmDeleteDialog(
            title = "Hapus Aset?",
            message = "Data aset akan dihapus dari daftar inventaris. Tindakan ini tidak dapat dibatalkan.",
            onDismiss = { assetToDelete = null },
            onConfirm = {
                when (val result = repository.deleteAsset(asset.id)) {
                    is RepositoryResult.Success -> {
                        errorMessage = null
                        assetToDelete = null
                        onDataChanged()
                    }
                    is RepositoryResult.Error -> {
                        errorMessage = null
                        assetToDelete = null
                        feedbackDialog = CrudDialogState(
                            title = if (result.message.contains("aktif", ignoreCase = true)) {
                                "Aset Tidak Bisa Dihapus"
                            } else {
                                "Aset Gagal Dihapus"
                            },
                            message = if (result.message.contains("aktif", ignoreCase = true)) {
                                "Aset ini masih memiliki peminjaman aktif. Selesaikan peminjaman terlebih dahulu sebelum menghapus aset."
                            } else {
                                result.message
                            },
                            type = KelotraDialogType.ERROR,
                            primaryButtonText = "Mengerti",
                            onPrimaryClick = { feedbackDialog = null },
                        )
                    }
                }
            },
        )
    }

    feedbackDialog?.let { dialog ->
        KelotraDialog(
            title = dialog.title,
            message = dialog.message,
            type = dialog.type,
            primaryButtonText = dialog.primaryButtonText,
            onPrimaryClick = dialog.onPrimaryClick,
            onDismiss = dialog.onPrimaryClick,
        )
    }
}

@Composable
fun CategoriesScreen(
    repository: InMemoryInventoryRepository,
    dataVersion: Int,
    onDataChanged: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val categories = remember(dataVersion) { repository.getCategories() }
    val assets = remember(dataVersion) { repository.getAssets() }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var formMode by remember { mutableStateOf<CategoryFormMode?>(null) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeader(
                title = "Kategori",
                subtitle = "Kelola kategori aset dan lihat jumlah aset yang memakai setiap kategori.",
            )
        }
        item {
            SectionCard(
                title = "Ringkasan kategori",
                trailing = "${categories.size} kategori",
            ) {
                InfoGrid(
                    items = listOf(
                        "Total kategori" to categories.size.toString(),
                        "Dipakai aset" to categories.count { category ->
                            assets.any { it.categoryId == category.id }
                        }.toString(),
                        "Aset terdaftar" to assets.size.toString(),
                        "Mode data" to "In-memory lokal",
                    ),
                )
                Button(
                    onClick = { formMode = CategoryFormMode.Create },
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text("Tambah kategori")
                }
            }
        }
        item {
            errorMessage?.let { message ->
                StateMessageCard(
                    title = "Kategori tidak dapat diproses",
                    message = message,
                    danger = true,
                )
            }
        }
        if (categories.isEmpty()) {
            item {
                StateMessageCard(
                    title = "Belum ada kategori",
                    message = "Tambahkan kategori agar aset bisa dikelompokkan.",
                )
            }
        } else {
            items(categories, key = { it.id }) { category ->
                CategoryAdminCard(
                    category = category,
                    assetCount = repository.countAssetsInCategory(category.id),
                    onEdit = { formMode = CategoryFormMode.Edit(category) },
                    onDelete = { categoryToDelete = category },
                )
            }
        }
    }

    formMode?.let { mode ->
        CategoryFormDialog(
            mode = mode,
            onDismiss = { formMode = null },
            onSubmit = { form ->
                val result = when (mode) {
                    CategoryFormMode.Create -> repository.createCategory(form)
                    is CategoryFormMode.Edit -> repository.updateCategory(mode.category.id, form)
                }
                when (result) {
                    is RepositoryResult.Success -> {
                        errorMessage = null
                        formMode = null
                        onDataChanged()
                    }
                    is RepositoryResult.Error -> errorMessage = result.message
                }
            },
        )
    }

    categoryToDelete?.let { category ->
        ConfirmDeleteDialog(
            title = "Hapus kategori?",
            message = "Kategori ${category.name} hanya bisa dihapus jika belum dipakai aset.",
            onDismiss = { categoryToDelete = null },
            onConfirm = {
                when (val result = repository.deleteCategory(category.id)) {
                    is RepositoryResult.Success -> {
                        errorMessage = null
                        categoryToDelete = null
                        onDataChanged()
                    }
                    is RepositoryResult.Error -> {
                        errorMessage = result.message
                        categoryToDelete = null
                    }
                }
            },
        )
    }
}

@Composable
private fun AssetSummaryCard(
    assets: List<Asset>,
    categories: List<Category>,
) {
    SectionCard(
        title = "Ringkasan data",
        trailing = "${assets.size} jenis aset",
    ) {
        InfoGrid(
            items = listOf(
                "Total unit" to assets.sumOf { it.quantity }.toString(),
                "Unit tersedia" to assets.sumOf { it.availableQuantity }.toString(),
                "Kategori" to categories.size.toString(),
                "Aset rusak/hilang" to assets.count {
                    it.condition == AssetCondition.DAMAGED || it.condition == AssetCondition.LOST
                }.toString(),
            ),
        )
    }
}

@Composable
private fun AssetFilterPanel(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    categories: List<Category>,
    selectedCategoryId: String?,
    onCategorySelected: (String?) -> Unit,
    selectedCondition: AssetCondition?,
    onConditionSelected: (AssetCondition?) -> Unit,
    selectedAvailability: AvailabilityFilter,
    onAvailabilitySelected: (AvailabilityFilter) -> Unit,
    onAddAsset: () -> Unit,
) {
    SectionCard(
        title = "Pencarian dan filter",
        trailing = "Admin",
    ) {
        TextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            label = { Text("Cari nama atau kode aset") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        FilterGroup(title = "Kategori") {
            ChoiceChip(
                text = "Semua",
                selected = selectedCategoryId == null,
                onClick = { onCategorySelected(null) },
            )
            categories.forEach { category ->
                ChoiceChip(
                    text = category.name,
                    selected = selectedCategoryId == category.id,
                    onClick = { onCategorySelected(category.id) },
                )
            }
        }
        FilterGroup(title = "Kondisi") {
            ChoiceChip(
                text = "Semua",
                selected = selectedCondition == null,
                onClick = { onConditionSelected(null) },
            )
            AssetCondition.entries.forEach { condition ->
                ChoiceChip(
                    text = condition.label,
                    selected = selectedCondition == condition,
                    onClick = { onConditionSelected(condition) },
                )
            }
        }
        FilterGroup(title = "Ketersediaan") {
            AvailabilityFilter.entries.forEach { filter ->
                ChoiceChip(
                    text = filter.label,
                    selected = selectedAvailability == filter,
                    onClick = { onAvailabilitySelected(filter) },
                )
            }
        }
        Button(
            onClick = onAddAsset,
            shape = RoundedCornerShape(8.dp),
        ) {
            Text("Tambah aset")
        }
    }
}

@Composable
private fun AssetResponsiveList(
    assets: List<Asset>,
    onDetail: (Asset) -> Unit,
    onEdit: (Asset) -> Unit,
    onDelete: (Asset) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val useTableLayout = maxWidth >= 840.dp

        SectionCard(
            title = "Daftar aset",
            trailing = "${assets.size} data",
        ) {
            if (useTableLayout) {
                AssetTable(
                    assets = assets,
                    onDetail = onDetail,
                    onEdit = onEdit,
                    onDelete = onDelete,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    assets.forEach { asset ->
                        AssetAdminCard(
                            asset = asset,
                            onDetail = { onDetail(asset) },
                            onEdit = { onEdit(asset) },
                            onDelete = { onDelete(asset) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AssetTable(
    assets: List<Asset>,
    onDetail: (Asset) -> Unit,
    onEdit: (Asset) -> Unit,
    onDelete: (Asset) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(KelotraSurface),
    ) {
        AssetTableRow(
            cells = listOf("Kode", "Nama", "Kategori", "Total", "Tersedia", "Kondisi", "Aksi"),
            header = true,
        )
        assets.forEach { asset ->
            AssetTableRow(
                cells = listOf(
                    asset.assetCode,
                    asset.name,
                    asset.categoryName,
                    asset.quantity.toString(),
                    asset.availableQuantity.toString(),
                    asset.condition.label,
                    "",
                ),
                asset = asset,
                onDetail = onDetail,
                onEdit = onEdit,
                onDelete = onDelete,
            )
        }
    }
}

@Composable
private fun AssetTableRow(
    cells: List<String>,
    header: Boolean = false,
    asset: Asset? = null,
    onDetail: (Asset) -> Unit = {},
    onEdit: (Asset) -> Unit = {},
    onDelete: (Asset) -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (header) KelotraMint else KelotraCard)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val weights = listOf(0.9f, 1.5f, 1.2f, 0.7f, 0.8f, 0.8f)
        cells.take(6).forEachIndexed { index, cell ->
            Text(
                text = cell,
                modifier = Modifier.weight(weights[index]),
                style = if (header) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall,
                fontWeight = if (header) FontWeight.Bold else FontWeight.Normal,
                color = if (header) KelotraGreen else KelotraText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (asset == null) {
            Text(
                text = cells.last(),
                modifier = Modifier.weight(1.4f),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = KelotraGreen,
            )
        } else {
            Row(
                modifier = Modifier.weight(1.4f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TableAction("Detail") { onDetail(asset) }
                TableAction("Edit") { onEdit(asset) }
                TableAction("Hapus", danger = true) { onDelete(asset) }
            }
        }
    }
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(KelotraBorder),
    )
}

@Composable
private fun TableAction(
    text: String,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    Text(
        text = text,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        style = MaterialTheme.typography.labelSmall,
        color = if (danger) KelotraDanger else KelotraGreen,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
    )
}

@Composable
private fun AssetAdminCard(
    asset: Asset,
    onDetail: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = KelotraCard),
        border = BorderStroke(1.dp, KelotraBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = asset.assetCode,
                        style = MaterialTheme.typography.labelMedium,
                        color = KelotraGreen,
                    )
                    Text(
                        text = asset.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = KelotraText,
                    )
                }
                AssetConditionChip(condition = asset.condition)
            }
            InfoGrid(
                items = listOf(
                    "Kategori" to asset.categoryName,
                    "Total" to asset.quantity.toString(),
                    "Tersedia" to asset.availableQuantity.toString(),
                    "Lokasi" to asset.location,
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDetail, shape = RoundedCornerShape(8.dp)) {
                    Text("Detail")
                }
                OutlinedButton(onClick = onEdit, shape = RoundedCornerShape(8.dp)) {
                    Text("Edit")
                }
                TextButton(onClick = onDelete) {
                    Text("Hapus", color = KelotraDanger)
                }
            }
        }
    }
}

@Composable
private fun CategoryAdminCard(
    category: Category,
    assetCount: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = KelotraCard),
        border = BorderStroke(1.dp, KelotraBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = KelotraText,
                    )
                    Text(
                        text = category.description.ifBlank { "Tanpa deskripsi" },
                        style = MaterialTheme.typography.bodySmall,
                        color = KelotraMuted,
                    )
                }
                LabelChip(
                    text = "$assetCount aset",
                    containerColor = KelotraMint,
                    contentColor = KelotraGreen,
                )
            }
            InfoGrid(
                items = listOf(
                    "Ikon" to category.iconName,
                    "Dibuat" to category.createdAt,
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit, shape = RoundedCornerShape(8.dp)) {
                    Text("Edit")
                }
                TextButton(onClick = onDelete) {
                    Text("Hapus", color = KelotraDanger)
                }
            }
        }
    }
}

@Composable
private fun AssetFormDialog(
    mode: AssetFormMode,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSubmit: (AssetFormData) -> Unit,
) {
    var formState by remember(mode, categories) {
        mutableStateOf(AssetFormUiState.from(mode.assetOrNull(), categories))
    }
    var errors by remember(mode) { mutableStateOf(emptyMap<String, String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (mode is AssetFormMode.Edit) "Edit aset" else "Tambah aset")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextField(
                    value = formState.name,
                    onValueChange = { formState = formState.copy(name = it) },
                    label = { Text("Nama aset") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                FieldError(errors[AssetFormValidator.FIELD_NAME])
                TextField(
                    value = formState.assetCode,
                    onValueChange = { formState = formState.copy(assetCode = it) },
                    label = { Text("Kode aset") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                FieldError(errors[AssetFormValidator.FIELD_ASSET_CODE])
                FilterGroup(title = "Kategori") {
                    categories.forEach { category ->
                        ChoiceChip(
                            text = category.name,
                            selected = formState.categoryId == category.id,
                            onClick = {
                                formState = formState.copy(
                                    categoryId = category.id,
                                    categoryName = category.name,
                                )
                            },
                        )
                    }
                }
                FieldError(errors[AssetFormValidator.FIELD_CATEGORY])
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextField(
                        value = formState.quantity,
                        onValueChange = { formState = formState.copy(quantity = it.onlyDigits()) },
                        label = { Text("Total") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    TextField(
                        value = formState.availableQuantity,
                        onValueChange = { formState = formState.copy(availableQuantity = it.onlyDigits()) },
                        label = { Text("Tersedia") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }
                FieldError(errors[AssetFormValidator.FIELD_QUANTITY] ?: errors[AssetFormValidator.FIELD_AVAILABLE_QUANTITY])
                FilterGroup(title = "Kondisi") {
                    AssetCondition.entries.forEach { condition ->
                        ChoiceChip(
                            text = condition.label,
                            selected = formState.condition == condition,
                            onClick = { formState = formState.copy(condition = condition) },
                        )
                    }
                }
                TextField(
                    value = formState.location,
                    onValueChange = { formState = formState.copy(location = it) },
                    label = { Text("Lokasi") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                FieldError(errors[AssetFormValidator.FIELD_LOCATION])
                TextField(
                    value = formState.description,
                    onValueChange = { formState = formState.copy(description = it) },
                    label = { Text("Deskripsi") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val form = formState.toFormData()
                    val validation = AssetFormValidator.validate(form)
                    if (validation.isValid) {
                        onSubmit(form)
                    } else {
                        errors = validation.errors
                    }
                },
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}

@Composable
private fun CategoryFormDialog(
    mode: CategoryFormMode,
    onDismiss: () -> Unit,
    onSubmit: (CategoryFormData) -> Unit,
) {
    var formState by remember(mode) {
        mutableStateOf(CategoryFormUiState.from(mode.categoryOrNull()))
    }
    var errors by remember(mode) { mutableStateOf(emptyMap<String, String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (mode is CategoryFormMode.Edit) "Edit kategori" else "Tambah kategori")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextField(
                    value = formState.name,
                    onValueChange = { formState = formState.copy(name = it) },
                    label = { Text("Nama kategori") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                FieldError(errors[CategoryFormValidator.FIELD_NAME])
                TextField(
                    value = formState.description,
                    onValueChange = { formState = formState.copy(description = it) },
                    label = { Text("Deskripsi") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
                TextField(
                    value = formState.iconName,
                    onValueChange = { formState = formState.copy(iconName = it) },
                    label = { Text("Nama ikon") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val form = formState.toFormData()
                    val validation = CategoryFormValidator.validate(form)
                    if (validation.isValid) {
                        onSubmit(form)
                    } else {
                        errors = validation.errors
                    }
                },
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}

@Composable
private fun AssetDetailDialog(
    asset: Asset,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Detail aset") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = asset.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = KelotraText,
                )
                AssetConditionChip(condition = asset.condition)
                InfoGrid(
                    items = listOf(
                        "Kode" to asset.assetCode,
                        "Kategori" to asset.categoryName,
                        "Total" to asset.quantity.toString(),
                        "Tersedia" to asset.availableQuantity.toString(),
                        "Lokasi" to asset.location,
                        "Dibuat" to asset.createdAt,
                        "Diperbarui" to asset.updatedAt,
                        "Deskripsi" to asset.description.ifBlank { "-" },
                    ),
                )
            }
        },
        confirmButton = {
            Button(onClick = onEdit, shape = RoundedCornerShape(8.dp)) {
                Text("Edit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        },
    )
}

@Composable
private fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    KelotraDialog(
        title = title,
        message = message,
        type = KelotraDialogType.CONFIRMATION,
        primaryButtonText = "Hapus",
        secondaryButtonText = "Batal",
        onPrimaryClick = onConfirm,
        onSecondaryClick = onDismiss,
        onDismiss = onDismiss,
    )
}

@Composable
private fun FilterGroup(
    title: String,
    content: @Composable RowScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = KelotraMuted,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
private fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) KelotraGreen else KelotraCard,
        contentColor = if (selected) KelotraCard else KelotraText,
        border = BorderStroke(1.dp, if (selected) KelotraGreen else KelotraBorder),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StateMessageCard(
    title: String,
    message: String,
    danger: Boolean = false,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (danger) conditionContainerColor(AssetCondition.DAMAGED) else KelotraCard,
        ),
        border = BorderStroke(1.dp, if (danger) KelotraDanger else KelotraBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (danger) KelotraDanger else KelotraText,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (danger) KelotraDanger else KelotraMuted,
            )
        }
    }
}

@Composable
private fun FieldError(message: String?) {
    if (message != null) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = KelotraDanger,
        )
    }
}

private sealed class AssetFormMode {
    data object Create : AssetFormMode()
    data class Edit(val asset: Asset) : AssetFormMode()

    fun assetOrNull(): Asset? =
        when (this) {
            Create -> null
            is Edit -> asset
        }
}

private sealed class CategoryFormMode {
    data object Create : CategoryFormMode()
    data class Edit(val category: Category) : CategoryFormMode()

    fun categoryOrNull(): Category? =
        when (this) {
            Create -> null
            is Edit -> category
        }
}

private enum class AvailabilityFilter(val label: String) {
    ALL("Semua"),
    AVAILABLE("Tersedia"),
    UNAVAILABLE("Tidak tersedia"),
}

private data class CrudDialogState(
    val title: String,
    val message: String,
    val type: KelotraDialogType,
    val primaryButtonText: String,
    val onPrimaryClick: () -> Unit,
)

private data class AssetFormUiState(
    val name: String,
    val assetCode: String,
    val categoryId: String,
    val categoryName: String,
    val quantity: String,
    val availableQuantity: String,
    val condition: AssetCondition,
    val location: String,
    val description: String,
) {
    fun toFormData(): AssetFormData =
        AssetFormData(
            name = name,
            assetCode = assetCode,
            categoryId = categoryId,
            categoryName = categoryName,
            quantity = quantity.toIntOrNull(),
            availableQuantity = availableQuantity.toIntOrNull(),
            condition = condition,
            location = location,
            description = description,
        )

    companion object {
        fun from(asset: Asset?, categories: List<Category>): AssetFormUiState {
            val fallbackCategory = categories.firstOrNull()
            return AssetFormUiState(
                name = asset?.name.orEmpty(),
                assetCode = asset?.assetCode.orEmpty(),
                categoryId = asset?.categoryId ?: fallbackCategory?.id.orEmpty(),
                categoryName = asset?.categoryName ?: fallbackCategory?.name.orEmpty(),
                quantity = asset?.quantity?.toString().orEmpty(),
                availableQuantity = asset?.availableQuantity?.toString().orEmpty(),
                condition = asset?.condition ?: AssetCondition.GOOD,
                location = asset?.location.orEmpty(),
                description = asset?.description.orEmpty(),
            )
        }
    }
}

private data class CategoryFormUiState(
    val name: String,
    val description: String,
    val iconName: String,
) {
    fun toFormData(): CategoryFormData =
        CategoryFormData(
            name = name,
            description = description,
            iconName = iconName,
        )

    companion object {
        fun from(category: Category?): CategoryFormUiState =
            CategoryFormUiState(
                name = category?.name.orEmpty(),
                description = category?.description.orEmpty(),
                iconName = category?.iconName ?: "category",
            )
    }
}

private fun String.onlyDigits(): String =
    filter { it.isDigit() }

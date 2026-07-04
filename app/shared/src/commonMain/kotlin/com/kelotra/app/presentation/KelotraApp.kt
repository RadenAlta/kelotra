package com.kelotra.app.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kelotra.app.core.KelotraLayoutMode
import com.kelotra.app.core.kelotraLayoutMode
import com.kelotra.app.data.InMemoryInventoryRepository
import com.kelotra.app.domain.model.CurrentUser
import com.kelotra.app.domain.model.Asset
import com.kelotra.app.domain.model.Category
import com.kelotra.app.navigation.KelotraDestination
import com.kelotra.app.presentation.component.KelotraBottomNavigation
import com.kelotra.app.presentation.component.KelotraSidebar
import com.kelotra.app.presentation.screen.AdminActivityHistoryScreen
import com.kelotra.app.presentation.screen.AdminBorrowingsScreen
import com.kelotra.app.presentation.screen.AdminReturnsScreen
import com.kelotra.app.presentation.screen.AssetsScreen
import com.kelotra.app.presentation.screen.CategoriesScreen
import com.kelotra.app.presentation.screen.DashboardScreen
import com.kelotra.app.presentation.screen.MemberAssetExplorerScreen
import com.kelotra.app.presentation.screen.MemberBorrowingsScreen
import com.kelotra.app.presentation.screen.MemberHomeScreen
import com.kelotra.app.presentation.screen.MemberNotificationCenterScreen
import com.kelotra.app.presentation.screen.MemberProfileScreen
import com.kelotra.app.presentation.screen.PlaceholderScreen
import com.kelotra.app.presentation.screen.RoleSelectorScreen
import com.kelotra.app.presentation.screen.SettingsScreen
import com.kelotra.app.presentation.theme.KelotraSurface
import com.kelotra.app.presentation.theme.KelotraTheme

@Composable
fun KelotraApp() {
    KelotraTheme {
        val repository = remember { InMemoryInventoryRepository() }
        var dataVersion by remember { mutableStateOf(0) }
        var currentUser by remember { mutableStateOf<CurrentUser?>(null) }
        var selectedDestination by remember { mutableStateOf<KelotraDestination?>(null) }

        val user = currentUser
        if (user == null) {
            RoleSelectorScreen(
                onUserSelected = { selectedUser ->
                    currentUser = selectedUser
                    selectedDestination = KelotraDestination.startDestination(selectedUser.role)
                },
            )
            return@KelotraTheme
        }

        val destinations = KelotraDestination.entriesFor(user.role)
        val activeDestination = selectedDestination
            ?.takeIf { it.role == user.role }
            ?: KelotraDestination.startDestination(user.role)
        val assets = remember(dataVersion) { repository.getAssets() }
        val categories = remember(dataVersion) { repository.getCategories() }
        val onRepositoryChanged = { dataVersion += 1 }
        val switchAccount = {
            currentUser = null
            selectedDestination = null
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(KelotraSurface),
        ) {
            when (kelotraLayoutMode(maxWidth)) {
                KelotraLayoutMode.MOBILE -> MobileShell(
                    selectedDestination = activeDestination,
                    destinations = destinations,
                    currentUser = user,
                    repository = repository,
                    dataVersion = dataVersion,
                    assets = assets,
                    categories = categories,
                    onDestinationSelected = { selectedDestination = it },
                    onRepositoryChanged = onRepositoryChanged,
                    onSwitchAccount = switchAccount,
                )

                KelotraLayoutMode.EXPANDED -> ExpandedShell(
                    selectedDestination = activeDestination,
                    destinations = destinations,
                    currentUser = user,
                    repository = repository,
                    dataVersion = dataVersion,
                    assets = assets,
                    categories = categories,
                    onDestinationSelected = { selectedDestination = it },
                    onRepositoryChanged = onRepositoryChanged,
                    onSwitchAccount = switchAccount,
                )
            }
        }
    }
}

@Composable
private fun MobileShell(
    selectedDestination: KelotraDestination,
    destinations: List<KelotraDestination>,
    currentUser: CurrentUser,
    repository: InMemoryInventoryRepository,
    dataVersion: Int,
    assets: List<Asset>,
    categories: List<Category>,
    onDestinationSelected: (KelotraDestination) -> Unit,
    onRepositoryChanged: () -> Unit,
    onSwitchAccount: () -> Unit,
) {
    Scaffold(
        containerColor = KelotraSurface,
        bottomBar = {
            KelotraBottomNavigation(
                selectedDestination = selectedDestination,
                destinations = destinations,
                onDestinationSelected = onDestinationSelected,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            DestinationContent(
                destination = selectedDestination,
                currentUser = currentUser,
                repository = repository,
                dataVersion = dataVersion,
                assets = assets,
                categories = categories,
                onRepositoryChanged = onRepositoryChanged,
                onSwitchAccount = onSwitchAccount,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 18.dp,
                    end = 16.dp,
                    bottom = 22.dp,
                ),
            )
        }
    }
}

@Composable
private fun ExpandedShell(
    selectedDestination: KelotraDestination,
    destinations: List<KelotraDestination>,
    currentUser: CurrentUser,
    repository: InMemoryInventoryRepository,
    dataVersion: Int,
    assets: List<Asset>,
    categories: List<Category>,
    onDestinationSelected: (KelotraDestination) -> Unit,
    onRepositoryChanged: () -> Unit,
    onSwitchAccount: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        KelotraSidebar(
            selectedDestination = selectedDestination,
            destinations = destinations,
            currentUser = currentUser,
            onDestinationSelected = onDestinationSelected,
            onSwitchAccount = onSwitchAccount,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            DestinationContent(
                destination = selectedDestination,
                currentUser = currentUser,
                repository = repository,
                dataVersion = dataVersion,
                assets = assets,
                categories = categories,
                onRepositoryChanged = onRepositoryChanged,
                onSwitchAccount = onSwitchAccount,
                contentPadding = PaddingValues(
                    start = 28.dp,
                    top = 28.dp,
                    end = 28.dp,
                    bottom = 28.dp,
                ),
            )
        }
    }
}

@Composable
private fun DestinationContent(
    destination: KelotraDestination,
    currentUser: CurrentUser,
    repository: InMemoryInventoryRepository,
    dataVersion: Int,
    assets: List<Asset>,
    categories: List<Category>,
    onRepositoryChanged: () -> Unit,
    onSwitchAccount: () -> Unit,
    contentPadding: PaddingValues,
) {
    when (destination) {
        KelotraDestination.ADMIN_DASHBOARD -> DashboardScreen(
            assets = assets,
            categories = categories,
            contentPadding = contentPadding,
        )
        KelotraDestination.ADMIN_ASSETS -> AssetsScreen(
            repository = repository,
            dataVersion = dataVersion,
            onDataChanged = onRepositoryChanged,
            contentPadding = contentPadding,
        )
        KelotraDestination.ADMIN_CATEGORIES -> CategoriesScreen(
            repository = repository,
            dataVersion = dataVersion,
            onDataChanged = onRepositoryChanged,
            contentPadding = contentPadding,
        )
        KelotraDestination.ADMIN_LOANS -> AdminBorrowingsScreen(
            repository = repository,
            dataVersion = dataVersion,
            onDataChanged = onRepositoryChanged,
            contentPadding = contentPadding,
        )
        KelotraDestination.ADMIN_RETURNS -> AdminReturnsScreen(
            repository = repository,
            dataVersion = dataVersion,
            onDataChanged = onRepositoryChanged,
            contentPadding = contentPadding,
        )
        KelotraDestination.ADMIN_HISTORY -> AdminActivityHistoryScreen(
            repository = repository,
            dataVersion = dataVersion,
            contentPadding = contentPadding,
        )
        KelotraDestination.ADMIN_REPORTS -> PlaceholderScreen(
            title = "Laporan",
            subtitle = "Ringkasan laporan aset dan aktivitas untuk kebutuhan audit.",
            items = listOf(
                "Status" to "Placeholder milestone UI",
                "Cakupan" to "Aset, peminjaman, pengembalian",
                "Export" to "Belum aktif",
                "Backend" to "Belum tersambung",
            ),
            contentPadding = contentPadding,
        )
        KelotraDestination.ADMIN_USERS -> PlaceholderScreen(
            title = "Pengguna",
            subtitle = "Kelola akun dan role pengguna organisasi.",
            items = listOf(
                "Admin demo" to "Divisi Logistik",
                "Anggota demo" to "Peminjam aset",
                "Manajemen role" to "Placeholder",
                "Penyimpanan" to "Dummy lokal",
            ),
            contentPadding = contentPadding,
        )
        KelotraDestination.ADMIN_SETTINGS -> SettingsScreen(
            currentUser = currentUser,
            onSwitchAccount = onSwitchAccount,
            contentPadding = contentPadding,
        )
        KelotraDestination.MEMBER_HOME -> MemberHomeScreen(
            currentUser = currentUser,
            assets = assets,
            contentPadding = contentPadding,
        )
        KelotraDestination.MEMBER_ASSETS -> MemberAssetExplorerScreen(
            currentUser = currentUser,
            repository = repository,
            dataVersion = dataVersion,
            onDataChanged = onRepositoryChanged,
            contentPadding = contentPadding,
        )
        KelotraDestination.MEMBER_LOANS -> MemberBorrowingsScreen(
            currentUser = currentUser,
            repository = repository,
            dataVersion = dataVersion,
            onDataChanged = onRepositoryChanged,
            contentPadding = contentPadding,
        )
        KelotraDestination.MEMBER_NOTIFICATIONS -> MemberNotificationCenterScreen(
            currentUser = currentUser,
            repository = repository,
            dataVersion = dataVersion,
            contentPadding = contentPadding,
        )
        KelotraDestination.MEMBER_PROFILE -> MemberProfileScreen(
            currentUser = currentUser,
            onSwitchAccount = onSwitchAccount,
            contentPadding = contentPadding,
        )
    }
}

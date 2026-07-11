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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kelotra.app.core.KelotraLayoutMode
import com.kelotra.app.core.config.KelotraDataMode
import com.kelotra.app.core.kelotraLayoutMode
import com.kelotra.app.data.remote.KelotraRemoteApiContainer
import com.kelotra.app.data.remote.network.ApiError
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.session.toCurrentUser
import com.kelotra.app.data.DummyKelotraData
import com.kelotra.app.data.KelotraAppContainer
import com.kelotra.app.data.InMemoryInventoryRepository
import com.kelotra.app.domain.model.CurrentUser
import com.kelotra.app.domain.model.Asset
import com.kelotra.app.domain.model.Category
import com.kelotra.app.navigation.KelotraDestination
import com.kelotra.app.presentation.component.KelotraDialog
import com.kelotra.app.presentation.component.KelotraDialogType
import com.kelotra.app.presentation.component.KelotraBottomNavigation
import com.kelotra.app.presentation.component.KelotraSidebar
import com.kelotra.app.presentation.remote.RemoteUserMessage
import com.kelotra.app.presentation.remote.serverStartDestinationFor
import com.kelotra.app.presentation.remote.toRemoteUserMessage
import com.kelotra.app.presentation.screen.AdminActivityHistoryScreen
import com.kelotra.app.presentation.screen.AdminBorrowingsScreen
import com.kelotra.app.presentation.screen.AdminReturnsScreen
import com.kelotra.app.presentation.screen.ApiLoginScreen
import com.kelotra.app.presentation.screen.AssetsScreen
import com.kelotra.app.presentation.screen.CategoriesScreen
import com.kelotra.app.presentation.screen.DashboardScreen
import com.kelotra.app.presentation.screen.MemberAssetExplorerScreen
import com.kelotra.app.presentation.screen.MemberBorrowingsScreen
import com.kelotra.app.presentation.screen.MemberHomeScreen
import com.kelotra.app.presentation.screen.MemberNotificationCenterScreen
import com.kelotra.app.presentation.screen.MemberProfileScreen
import com.kelotra.app.presentation.screen.ModeChooserScreen
import com.kelotra.app.presentation.screen.PlaceholderScreen
import com.kelotra.app.presentation.screen.RemoteActivityHistoryScreen
import com.kelotra.app.presentation.screen.RemoteAdminDashboardScreen
import com.kelotra.app.presentation.screen.RemoteAdminAssetMutationScreen
import com.kelotra.app.presentation.screen.RemoteAdminBorrowingMutationScreen
import com.kelotra.app.presentation.screen.RemoteAdminCategoryMutationScreen
import com.kelotra.app.presentation.screen.RemoteAdminReturnMutationScreen
import com.kelotra.app.presentation.screen.RemoteInventoryReportScreen
import com.kelotra.app.presentation.screen.RemoteMemberAssetMutationScreen
import com.kelotra.app.presentation.screen.RemoteMemberBorrowingMutationScreen
import com.kelotra.app.presentation.screen.RemoteMemberHomeScreen
import com.kelotra.app.presentation.screen.RemoteNotificationMutationScreen
import com.kelotra.app.presentation.screen.RemoteProfileScreen
import com.kelotra.app.presentation.screen.RoleSelectorScreen
import com.kelotra.app.presentation.screen.ServerApiLoadingScreen
import com.kelotra.app.presentation.screen.SettingsScreen
import com.kelotra.app.presentation.theme.KelotraSurface
import com.kelotra.app.presentation.theme.KelotraTheme
import kotlinx.coroutines.launch

@Composable
fun KelotraApp() {
    KelotraTheme {
        var selectedMode by remember { mutableStateOf<KelotraDataMode?>(null) }

        when (selectedMode) {
            null -> ModeChooserScreen(
                onModeSelected = { selectedMode = it },
            )
            KelotraDataMode.LOCAL_DEMO -> LocalDemoApp(
                onBackToModeChooser = { selectedMode = null },
            )
            KelotraDataMode.SERVER_API -> ServerApiApp(
                onBackToModeChooser = { selectedMode = null },
            )
        }
    }
}

@Composable
private fun LocalDemoApp(
    onBackToModeChooser: () -> Unit,
) {
    val repository = remember { KelotraAppContainer.repository }
    val repositoryState by repository.state.collectAsState()
    val restoredUser = remember {
        repository.getCurrentUserRole()?.let(DummyKelotraData::userForRole)
    }
    var currentUser by remember { mutableStateOf(restoredUser) }
    var selectedDestination by remember { mutableStateOf<KelotraDestination?>(null) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val user = currentUser
    if (user == null) {
        RoleSelectorScreen(
            onUserSelected = { selectedUser ->
                currentUser = selectedUser
                repository.setCurrentUserRole(selectedUser.role)
                selectedDestination = KelotraDestination.startDestination(selectedUser.role)
            },
            onBackToModeChooser = onBackToModeChooser,
        )
        return
    }

    val destinations = KelotraDestination.entriesFor(user.role)
    val activeDestination = selectedDestination
        ?.takeIf { it.role == user.role }
        ?: KelotraDestination.startDestination(user.role)
    val dataVersion = repositoryState.version
    val assets = repositoryState.assets
    val categories = repositoryState.categories
    val onRepositoryChanged = {}
    val requestLogout = {
        showLogoutDialog = true
    }
    val confirmLogout = {
        currentUser = null
        selectedDestination = null
        repository.setCurrentUserRole(null)
        showLogoutDialog = false
    }
    val resetDemoData = {
        repository.resetDemoData()
        selectedDestination = KelotraDestination.startDestination(user.role)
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
                onLogout = requestLogout,
                onResetDemoData = resetDemoData,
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
                onLogout = requestLogout,
                onResetDemoData = resetDemoData,
            )
        }
    }

    if (showLogoutDialog) {
        KelotraDialog(
            title = "Keluar dari Kelotra?",
            message = "Kamu perlu masuk kembali untuk mengakses akun ini.",
            type = KelotraDialogType.CONFIRMATION,
            primaryButtonText = "Keluar",
            secondaryButtonText = "Batal",
            onPrimaryClick = confirmLogout,
            onSecondaryClick = { showLogoutDialog = false },
            onDismiss = { showLogoutDialog = false },
        )
    }
}

private sealed interface ServerApiAuthState {
    data object Restoring : ServerApiAuthState
    data object Login : ServerApiAuthState
    data class Authenticated(val user: CurrentUser) : ServerApiAuthState
}

@Composable
private fun ServerApiApp(
    onBackToModeChooser: () -> Unit,
) {
    val remoteContainer = remember { KelotraRemoteApiContainer() }
    val coroutineScope = rememberCoroutineScope()
    var authState by remember { mutableStateOf<ServerApiAuthState>(ServerApiAuthState.Restoring) }
    var selectedDestination by remember { mutableStateOf<KelotraDestination?>(null) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var isLoginLoading by remember { mutableStateOf(false) }
    var remoteMessage by remember { mutableStateOf<RemoteUserMessage?>(null) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    fun showRemoteError(error: ApiError) {
        remoteMessage = error.toRemoteUserMessage()
    }

    fun expireServerSession(
        message: RemoteUserMessage = RemoteUserMessage(
            title = "Sesi Berakhir",
            message = "Sesi Server API sudah berakhir. Silakan login kembali.",
            sessionExpired = true,
        ),
    ) {
        coroutineScope.launch {
            remoteContainer.authRepository.logout()
            selectedDestination = null
            authState = ServerApiAuthState.Login
            remoteMessage = message
        }
    }

    fun submitLogin() {
        val normalizedEmail = email.trim()
        emailError = if (normalizedEmail.isBlank()) "Email wajib diisi." else null
        passwordError = if (password.isBlank()) "Kata sandi wajib diisi." else null
        if (emailError != null || passwordError != null || isLoginLoading) {
            return
        }

        coroutineScope.launch {
            isLoginLoading = true
            when (val result = remoteContainer.authRepository.login(normalizedEmail, password)) {
                is ApiResult.Success -> {
                    val user = result.data.toCurrentUser()
                    selectedDestination = serverStartDestinationFor(user.role)
                    authState = ServerApiAuthState.Authenticated(user)
                    email = normalizedEmail
                    password = ""
                    remoteMessage = null
                }
                is ApiResult.Failure -> {
                    showRemoteError(result.error)
                }
            }
            isLoginLoading = false
        }
    }

    LaunchedEffect(remoteContainer) {
        authState = ServerApiAuthState.Restoring
        when (val restoreResult = remoteContainer.authRepository.restoreSession()) {
            is ApiResult.Success -> {
                if (restoreResult.data == null) {
                    authState = ServerApiAuthState.Login
                } else {
                    when (val userResult = remoteContainer.authRepository.currentUser()) {
                        is ApiResult.Success -> {
                            selectedDestination = serverStartDestinationFor(userResult.data.role)
                            authState = ServerApiAuthState.Authenticated(userResult.data)
                        }
                        is ApiResult.Failure -> {
                            val message = userResult.error.toRemoteUserMessage()
                            if (message.sessionExpired) {
                                remoteContainer.authRepository.logout()
                            }
                            selectedDestination = null
                            authState = ServerApiAuthState.Login
                            remoteMessage = message
                        }
                    }
                }
            }
            is ApiResult.Failure -> {
                val message = restoreResult.error.toRemoteUserMessage()
                if (message.sessionExpired) {
                    remoteContainer.authRepository.logout()
                }
                selectedDestination = null
                authState = ServerApiAuthState.Login
                remoteMessage = message
            }
        }
    }

    when (val state = authState) {
        ServerApiAuthState.Restoring -> ServerApiLoadingScreen(
            onBack = onBackToModeChooser,
        )
        ServerApiAuthState.Login -> ApiLoginScreen(
            email = email,
            password = password,
            isLoading = isLoginLoading,
            emailError = emailError,
            passwordError = passwordError,
            onEmailChange = {
                email = it
                emailError = null
            },
            onPasswordChange = {
                password = it
                passwordError = null
            },
            onLogin = ::submitLogin,
            onBack = onBackToModeChooser,
        )
        is ServerApiAuthState.Authenticated -> {
            val destinations = KelotraDestination.entriesFor(state.user.role)
            val activeDestination = selectedDestination
                ?.takeIf { it.role == state.user.role }
                ?: serverStartDestinationFor(state.user.role)
            val requestLogout = {
                showLogoutDialog = true
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(KelotraSurface),
            ) {
                when (kelotraLayoutMode(maxWidth)) {
                    KelotraLayoutMode.MOBILE -> RemoteMobileShell(
                        selectedDestination = activeDestination,
                        destinations = destinations,
                        currentUser = state.user,
                        remoteContainer = remoteContainer,
                        onDestinationSelected = { selectedDestination = it },
                        onLogout = requestLogout,
                        onRemoteError = ::showRemoteError,
                        onSessionExpired = { expireServerSession() },
                    )

                    KelotraLayoutMode.EXPANDED -> RemoteExpandedShell(
                        selectedDestination = activeDestination,
                        destinations = destinations,
                        currentUser = state.user,
                        remoteContainer = remoteContainer,
                        onDestinationSelected = { selectedDestination = it },
                        onLogout = requestLogout,
                        onRemoteError = ::showRemoteError,
                        onSessionExpired = { expireServerSession() },
                    )
                }
            }
        }
    }

    if (showLogoutDialog) {
        KelotraDialog(
            title = "Logout Server API?",
            message = "Sesi Server API akan dihapus dari perangkat ini. Data demo lokal tidak akan diubah.",
            type = KelotraDialogType.CONFIRMATION,
            primaryButtonText = "Logout",
            secondaryButtonText = "Batal",
            onPrimaryClick = {
                coroutineScope.launch {
                    remoteContainer.authRepository.logout()
                    showLogoutDialog = false
                    selectedDestination = null
                    password = ""
                    authState = ServerApiAuthState.Login
                    onBackToModeChooser()
                }
            },
            onSecondaryClick = { showLogoutDialog = false },
            onDismiss = { showLogoutDialog = false },
        )
    }

    remoteMessage?.let { message ->
        KelotraDialog(
            title = message.title,
            message = message.message,
            type = if (message.sessionExpired) KelotraDialogType.WARNING else KelotraDialogType.ERROR,
            primaryButtonText = "Mengerti",
            onPrimaryClick = { remoteMessage = null },
            onDismiss = { remoteMessage = null },
        )
    }
}

@Composable
private fun RemoteMobileShell(
    selectedDestination: KelotraDestination,
    destinations: List<KelotraDestination>,
    currentUser: CurrentUser,
    remoteContainer: KelotraRemoteApiContainer,
    onDestinationSelected: (KelotraDestination) -> Unit,
    onLogout: () -> Unit,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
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
            RemoteDestinationContent(
                destination = selectedDestination,
                currentUser = currentUser,
                remoteContainer = remoteContainer,
                onLogout = onLogout,
                onRemoteError = onRemoteError,
                onSessionExpired = onSessionExpired,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 18.dp,
                    end = 16.dp,
                    bottom = 40.dp,
                ),
            )
        }
    }
}

@Composable
private fun RemoteExpandedShell(
    selectedDestination: KelotraDestination,
    destinations: List<KelotraDestination>,
    currentUser: CurrentUser,
    remoteContainer: KelotraRemoteApiContainer,
    onDestinationSelected: (KelotraDestination) -> Unit,
    onLogout: () -> Unit,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        KelotraSidebar(
            selectedDestination = selectedDestination,
            destinations = destinations,
            currentUser = currentUser,
            onDestinationSelected = onDestinationSelected,
            onLogout = onLogout,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            RemoteDestinationContent(
                destination = selectedDestination,
                currentUser = currentUser,
                remoteContainer = remoteContainer,
                onLogout = onLogout,
                onRemoteError = onRemoteError,
                onSessionExpired = onSessionExpired,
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
private fun RemoteDestinationContent(
    destination: KelotraDestination,
    currentUser: CurrentUser,
    remoteContainer: KelotraRemoteApiContainer,
    onLogout: () -> Unit,
    onRemoteError: (ApiError) -> Unit,
    onSessionExpired: () -> Unit,
    contentPadding: PaddingValues,
) {
    when (destination) {
        KelotraDestination.ADMIN_DASHBOARD -> RemoteAdminDashboardScreen(
            reportsRepository = remoteContainer.reportsRepository,
            onRemoteError = onRemoteError,
            onSessionExpired = onSessionExpired,
            contentPadding = contentPadding,
        )
        KelotraDestination.ADMIN_ASSETS -> RemoteAdminAssetMutationScreen(
            assetRepository = remoteContainer.assetRepository,
            categoryRepository = remoteContainer.categoryRepository,
            reportsRepository = remoteContainer.reportsRepository,
            onRemoteError = onRemoteError,
            onSessionExpired = onSessionExpired,
            contentPadding = contentPadding,
        )
        KelotraDestination.ADMIN_CATEGORIES -> RemoteAdminCategoryMutationScreen(
            categoryRepository = remoteContainer.categoryRepository,
            onRemoteError = onRemoteError,
            onSessionExpired = onSessionExpired,
            contentPadding = contentPadding,
        )
        KelotraDestination.ADMIN_LOANS -> RemoteAdminBorrowingMutationScreen(
            borrowingRepository = remoteContainer.borrowingRepository,
            assetRepository = remoteContainer.assetRepository,
            reportsRepository = remoteContainer.reportsRepository,
            notificationRepository = remoteContainer.notificationRepository,
            onRemoteError = onRemoteError,
            onSessionExpired = onSessionExpired,
            contentPadding = contentPadding,
        )
        KelotraDestination.ADMIN_RETURNS -> RemoteAdminReturnMutationScreen(
            borrowingRepository = remoteContainer.borrowingRepository,
            assetRepository = remoteContainer.assetRepository,
            reportsRepository = remoteContainer.reportsRepository,
            notificationRepository = remoteContainer.notificationRepository,
            onRemoteError = onRemoteError,
            onSessionExpired = onSessionExpired,
            contentPadding = contentPadding,
        )
        KelotraDestination.ADMIN_HISTORY -> RemoteActivityHistoryScreen(
            reportsRepository = remoteContainer.reportsRepository,
            onRemoteError = onRemoteError,
            onSessionExpired = onSessionExpired,
            contentPadding = contentPadding,
        )
        KelotraDestination.ADMIN_REPORTS -> RemoteInventoryReportScreen(
            reportsRepository = remoteContainer.reportsRepository,
            onRemoteError = onRemoteError,
            onSessionExpired = onSessionExpired,
            contentPadding = contentPadding,
        )
        KelotraDestination.ADMIN_USERS -> PlaceholderScreen(
            title = "Pengguna",
            subtitle = "Daftar pengguna backend belum dibuka untuk fase read-only client.",
            items = listOf(
                "Mode" to "Server API",
                "Status" to "Placeholder read-only",
                "Aksi" to "Manajemen pengguna akan tersedia pada fase berikutnya",
            ),
            contentPadding = contentPadding,
        )
        KelotraDestination.ADMIN_SETTINGS -> RemoteProfileScreen(
            currentUser = currentUser,
            onLogout = onLogout,
            title = "Pengaturan",
            contentPadding = contentPadding,
        )
        KelotraDestination.MEMBER_HOME -> RemoteMemberHomeScreen(
            currentUser = currentUser,
            assetRepository = remoteContainer.assetRepository,
            borrowingRepository = remoteContainer.borrowingRepository,
            notificationRepository = remoteContainer.notificationRepository,
            onRemoteError = onRemoteError,
            onSessionExpired = onSessionExpired,
            contentPadding = contentPadding,
        )
        KelotraDestination.MEMBER_ASSETS -> RemoteMemberAssetMutationScreen(
            currentUser = currentUser,
            assetRepository = remoteContainer.assetRepository,
            categoryRepository = remoteContainer.categoryRepository,
            borrowingRepository = remoteContainer.borrowingRepository,
            notificationRepository = remoteContainer.notificationRepository,
            onRemoteError = onRemoteError,
            onSessionExpired = onSessionExpired,
            contentPadding = contentPadding,
        )
        KelotraDestination.MEMBER_LOANS -> RemoteMemberBorrowingMutationScreen(
            borrowingRepository = remoteContainer.borrowingRepository,
            notificationRepository = remoteContainer.notificationRepository,
            onRemoteError = onRemoteError,
            onSessionExpired = onSessionExpired,
            contentPadding = contentPadding,
        )
        KelotraDestination.MEMBER_NOTIFICATIONS -> RemoteNotificationMutationScreen(
            notificationRepository = remoteContainer.notificationRepository,
            onRemoteError = onRemoteError,
            onSessionExpired = onSessionExpired,
            contentPadding = contentPadding,
        )
        KelotraDestination.MEMBER_PROFILE -> RemoteProfileScreen(
            currentUser = currentUser,
            onLogout = onLogout,
            contentPadding = contentPadding,
        )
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
    onLogout: () -> Unit,
    onResetDemoData: () -> Unit,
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
                onLogout = onLogout,
                onResetDemoData = onResetDemoData,
                onNavigateToDestination = onDestinationSelected,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 18.dp,
                    end = 16.dp,
                    bottom = 40.dp,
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
    onLogout: () -> Unit,
    onResetDemoData: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        KelotraSidebar(
            selectedDestination = selectedDestination,
            destinations = destinations,
            currentUser = currentUser,
            onDestinationSelected = onDestinationSelected,
            onLogout = onLogout,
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
                onLogout = onLogout,
                onResetDemoData = onResetDemoData,
                onNavigateToDestination = onDestinationSelected,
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
    onLogout: () -> Unit,
    onResetDemoData: () -> Unit,
    onNavigateToDestination: (KelotraDestination) -> Unit,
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
            onSwitchAccount = onLogout,
            onResetDemoData = onResetDemoData,
            contentPadding = contentPadding,
        )
        KelotraDestination.MEMBER_HOME -> MemberHomeScreen(
            currentUser = currentUser,
            assets = assets,
            borrowings = repository.getBorrowingsForUser(currentUser.id),
            notificationCount = repository.getNotificationsForUser(currentUser.id).size,
            contentPadding = contentPadding,
        )
        KelotraDestination.MEMBER_ASSETS -> MemberAssetExplorerScreen(
            currentUser = currentUser,
            repository = repository,
            dataVersion = dataVersion,
            onDataChanged = onRepositoryChanged,
            onNavigateToLoans = {
                onNavigateToDestination(KelotraDestination.MEMBER_LOANS)
            },
            onNavigateHome = {
                onNavigateToDestination(KelotraDestination.MEMBER_HOME)
            },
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
            onSwitchAccount = onLogout,
            contentPadding = contentPadding,
        )
    }
}

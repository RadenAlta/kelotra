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
import com.kelotra.app.navigation.KelotraDestination
import com.kelotra.app.presentation.component.KelotraBottomNavigation
import com.kelotra.app.presentation.component.KelotraSidebar
import com.kelotra.app.presentation.screen.AssetsScreen
import com.kelotra.app.presentation.screen.CategoriesScreen
import com.kelotra.app.presentation.screen.DashboardScreen
import com.kelotra.app.presentation.screen.HistoryScreen
import com.kelotra.app.presentation.screen.LoansScreen
import com.kelotra.app.presentation.screen.ReturnsScreen
import com.kelotra.app.presentation.screen.SettingsScreen
import com.kelotra.app.presentation.theme.KelotraSurface
import com.kelotra.app.presentation.theme.KelotraTheme

@Composable
fun KelotraApp() {
    KelotraTheme {
        var selectedDestination by remember { mutableStateOf(KelotraDestination.DASHBOARD) }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(KelotraSurface),
        ) {
            when (kelotraLayoutMode(maxWidth)) {
                KelotraLayoutMode.MOBILE -> MobileShell(
                    selectedDestination = selectedDestination,
                    onDestinationSelected = { selectedDestination = it },
                )

                KelotraLayoutMode.EXPANDED -> ExpandedShell(
                    selectedDestination = selectedDestination,
                    onDestinationSelected = { selectedDestination = it },
                )
            }
        }
    }
}

@Composable
private fun MobileShell(
    selectedDestination: KelotraDestination,
    onDestinationSelected: (KelotraDestination) -> Unit,
) {
    Scaffold(
        containerColor = KelotraSurface,
        bottomBar = {
            KelotraBottomNavigation(
                selectedDestination = selectedDestination,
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
    onDestinationSelected: (KelotraDestination) -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        KelotraSidebar(
            selectedDestination = selectedDestination,
            onDestinationSelected = onDestinationSelected,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            DestinationContent(
                destination = selectedDestination,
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
    contentPadding: PaddingValues,
) {
    when (destination) {
        KelotraDestination.DASHBOARD -> DashboardScreen(contentPadding = contentPadding)
        KelotraDestination.ASSETS -> AssetsScreen(contentPadding = contentPadding)
        KelotraDestination.CATEGORIES -> CategoriesScreen(contentPadding = contentPadding)
        KelotraDestination.LOANS -> LoansScreen(contentPadding = contentPadding)
        KelotraDestination.RETURNS -> ReturnsScreen(contentPadding = contentPadding)
        KelotraDestination.HISTORY -> HistoryScreen(contentPadding = contentPadding)
        KelotraDestination.SETTINGS -> SettingsScreen(contentPadding = contentPadding)
    }
}

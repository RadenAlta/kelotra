package com.kelotra.app.presentation.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelotra.app.domain.model.CurrentUser
import com.kelotra.app.navigation.KelotraDestination
import com.kelotra.app.navigation.KelotraNavIcon
import com.kelotra.app.presentation.theme.KelotraBorder
import com.kelotra.app.presentation.theme.KelotraCard
import com.kelotra.app.presentation.theme.KelotraGreen
import com.kelotra.app.presentation.theme.KelotraMint
import com.kelotra.app.presentation.theme.KelotraMuted
import com.kelotra.app.presentation.theme.KelotraText

@Composable
fun KelotraSidebar(
    selectedDestination: KelotraDestination,
    destinations: List<KelotraDestination>,
    currentUser: CurrentUser,
    onDestinationSelected: (KelotraDestination) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxHeight()
            .width(284.dp),
        color = KelotraCard,
        border = BorderStroke(1.dp, KelotraBorder),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(bottom = 18.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = KelotraGreen,
                    contentColor = KelotraCard,
                    modifier = Modifier.size(44.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "K",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
                Column {
                    Text(
                        text = "Kelotra",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = KelotraText,
                    )
                    Text(
                        text = "Asset & Inventory",
                        style = MaterialTheme.typography.bodySmall,
                        color = KelotraMuted,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                destinations.forEach { destination ->
                    SidebarItem(
                        destination = destination,
                        selected = destination == selectedDestination,
                        onClick = { onDestinationSelected(destination) },
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = KelotraMint,
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = KelotraCard,
                            contentColor = KelotraGreen,
                            border = BorderStroke(1.dp, KelotraBorder),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                KelotraNavigationIcon(
                                    icon = KelotraNavIcon.PROFILE,
                                    tint = KelotraGreen,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentUser.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = KelotraGreen,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = currentUser.role.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = KelotraMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onLogout)
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KelotraNavigationIcon(
                            icon = KelotraNavIcon.LOGOUT,
                            tint = KelotraGreen,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Keluar",
                            style = MaterialTheme.typography.labelMedium,
                            color = KelotraGreen,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KelotraBottomNavigation(
    selectedDestination: KelotraDestination,
    destinations: List<KelotraDestination>,
    onDestinationSelected: (KelotraDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = KelotraCard,
        border = BorderStroke(1.dp, KelotraBorder),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val fitAllItems = destinations.size <= 5
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (fitAllItems) {
                            Modifier
                        } else {
                            Modifier.horizontalScroll(rememberScrollState())
                        },
                    )
                    .padding(horizontal = if (fitAllItems) 6.dp else 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(if (fitAllItems) 4.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEach { destination ->
                    BottomNavigationItem(
                        destination = destination,
                        selected = destination == selectedDestination,
                        onClick = { onDestinationSelected(destination) },
                        modifier = if (fitAllItems) Modifier.weight(1f) else Modifier.width(82.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomNavigationItem(
    destination: KelotraDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backgroundColor = if (selected) KelotraMint else KelotraCard
    val contentColor = if (selected) KelotraGreen else KelotraMuted

    Column(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        DestinationMarker(
            destination = destination,
            tint = contentColor,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = destination.mobileLabel,
            color = contentColor,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DestinationMarker(
    destination: KelotraDestination,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    KelotraNavigationIcon(
        icon = destination.icon,
        tint = tint,
        modifier = modifier,
    )
}

@Composable
private fun SidebarItem(
    destination: KelotraDestination,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val backgroundColor = if (selected) KelotraMint else KelotraCard
    val contentColor = if (selected) KelotraGreen else KelotraMuted

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (selected) KelotraCard else KelotraMint,
            contentColor = contentColor,
            border = if (selected) null else BorderStroke(1.dp, KelotraBorder),
            modifier = Modifier.size(32.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KelotraNavigationIcon(
                    icon = destination.icon,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(
            text = destination.title,
            style = MaterialTheme.typography.bodyMedium,
            color = contentColor,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

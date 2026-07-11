package com.kelotra.app.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kelotra.app.data.DummyKelotraData
import com.kelotra.app.domain.model.CurrentUser
import com.kelotra.app.presentation.theme.KelotraBorder
import com.kelotra.app.presentation.theme.KelotraCard
import com.kelotra.app.presentation.theme.KelotraGreen
import com.kelotra.app.presentation.theme.KelotraMint
import com.kelotra.app.presentation.theme.KelotraMuted
import com.kelotra.app.presentation.theme.KelotraSurface
import com.kelotra.app.presentation.theme.KelotraText

@Composable
fun RoleSelectorScreen(
    onUserSelected: (CurrentUser) -> Unit,
    onBackToModeChooser: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KelotraSurface)
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = KelotraCard),
            border = BorderStroke(1.dp, KelotraBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = KelotraGreen,
                    contentColor = KelotraCard,
                ) {
                    Text(
                        text = "K",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Kelotra",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = KelotraText,
                    )
                    Text(
                        text = "Pilih akun demo untuk masuk ke workspace inventaris.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KelotraMuted,
                        textAlign = TextAlign.Center,
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = { onUserSelected(DummyKelotraData.adminUser) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = KelotraGreen),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        RoleButtonContent(
                            title = "Masuk sebagai Admin",
                            subtitle = "Divisi Logistik",
                        )
                    }
                    OutlinedButton(
                        onClick = { onUserSelected(DummyKelotraData.memberUser) },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, KelotraBorder),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        RoleButtonContent(
                            title = "Masuk sebagai Anggota",
                            subtitle = "Peminjam aset",
                            dark = false,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = KelotraMint,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Demo lokal tanpa backend dan tanpa database.",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = KelotraGreen,
                        textAlign = TextAlign.Center,
                    )
                }

                onBackToModeChooser?.let { onBack ->
                    TextButton(onClick = onBack) {
                        Text("Kembali ke pilihan mode")
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleButtonContent(
    title: String,
    subtitle: String,
    dark: Boolean = true,
) {
    val titleColor = if (dark) KelotraCard else KelotraGreen
    val subtitleColor = if (dark) KelotraMint else KelotraMuted

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = titleColor,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                color = subtitleColor,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Text(
            text = "Masuk",
            color = titleColor,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

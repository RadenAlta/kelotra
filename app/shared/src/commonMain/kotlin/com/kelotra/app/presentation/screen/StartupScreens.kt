package com.kelotra.app.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kelotra.app.core.config.KelotraDataMode
import com.kelotra.app.presentation.theme.KelotraBorder
import com.kelotra.app.presentation.theme.KelotraCard
import com.kelotra.app.presentation.theme.KelotraGreen
import com.kelotra.app.presentation.theme.KelotraMint
import com.kelotra.app.presentation.theme.KelotraMuted
import com.kelotra.app.presentation.theme.KelotraSurface
import com.kelotra.app.presentation.theme.KelotraText

@Composable
fun ModeChooserScreen(
    onModeSelected: (KelotraDataMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    StartupCard(modifier = modifier) {
        StartupBrand(
            title = "Kelotra",
            subtitle = "Pilih mode kerja untuk membuka sistem inventaris.",
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = { onModeSelected(KelotraDataMode.LOCAL_DEMO) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = KelotraGreen),
                shape = RoundedCornerShape(8.dp),
            ) {
                StartupButtonContent(
                    title = "Local Demo",
                    subtitle = "Data dummy lokal tanpa backend",
                    dark = true,
                )
            }
            OutlinedButton(
                onClick = { onModeSelected(KelotraDataMode.SERVER_API) },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, KelotraBorder),
                shape = RoundedCornerShape(8.dp),
            ) {
                StartupButtonContent(
                    title = "Server API",
                    subtitle = "Login JWT dan baca data PostgreSQL",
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
                text = "Local Demo tetap tersedia dan tidak membutuhkan server.",
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = KelotraGreen,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun ApiLoginScreen(
    email: String,
    password: String,
    isLoading: Boolean,
    emailError: String?,
    passwordError: String?,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLogin: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StartupCard(modifier = modifier) {
        StartupBrand(
            title = "Login Server API",
            subtitle = "Masuk menggunakan akun backend Kelotra.",
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = email,
                onValueChange = onEmailChange,
                enabled = !isLoading,
                isError = emailError != null,
                label = { Text("Email") },
                supportingText = {
                    if (emailError != null) {
                        Text(emailError)
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                enabled = !isLoading,
                isError = passwordError != null,
                label = { Text("Password") },
                supportingText = {
                    if (passwordError != null) {
                        Text(passwordError)
                    }
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Button(
            onClick = onLogin,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = KelotraGreen),
            shape = RoundedCornerShape(8.dp),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .size(18.dp),
                    strokeWidth = 2.dp,
                    color = KelotraCard,
                )
            } else {
                Text("Login")
            }
        }

        TextButton(
            onClick = onBack,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Kembali ke pilihan mode")
        }

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = KelotraMint,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Akun development: admin@kelotra.local atau nadia@kelotra.local.",
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = KelotraGreen,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun ServerApiLoadingScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StartupCard(modifier = modifier) {
        StartupBrand(
            title = "Server API",
            subtitle = "Memeriksa session tersimpan...",
        )
        CircularProgressIndicator(
            modifier = Modifier.size(32.dp),
            strokeWidth = 3.dp,
            color = KelotraGreen,
        )
        TextButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Kembali ke pilihan mode")
        }
    }
}

@Composable
private fun StartupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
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
                content()
            }
        }
    }
}

@Composable
private fun StartupBrand(
    title: String,
    subtitle: String,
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
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = KelotraText,
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = KelotraMuted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun StartupButtonContent(
    title: String,
    subtitle: String,
    dark: Boolean,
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
            text = "Pilih",
            color = titleColor,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

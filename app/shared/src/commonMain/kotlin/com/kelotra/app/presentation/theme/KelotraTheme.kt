package com.kelotra.app.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.LoanStatus

val KelotraGreen = Color(0xFF0F3D35)
val KelotraTeal = Color(0xFF0E766D)
val KelotraMint = Color(0xFFE6F4F1)
val KelotraSurface = Color(0xFFF7F9F8)
val KelotraCard = Color(0xFFFFFFFF)
val KelotraBorder = Color(0xFFE1E7E5)
val KelotraText = Color(0xFF111817)
val KelotraMuted = Color(0xFF66736F)
val KelotraSuccess = Color(0xFF0B7A53)
val KelotraWarning = Color(0xFF9A6700)
val KelotraDanger = Color(0xFFB42318)
val KelotraInfo = Color(0xFF2364AA)

private val KelotraColorScheme = lightColorScheme(
    primary = KelotraGreen,
    onPrimary = Color.White,
    primaryContainer = KelotraMint,
    onPrimaryContainer = KelotraGreen,
    secondary = KelotraTeal,
    onSecondary = Color.White,
    surface = KelotraSurface,
    onSurface = KelotraText,
    surfaceVariant = Color(0xFFE9EFED),
    onSurfaceVariant = KelotraMuted,
    background = KelotraSurface,
    onBackground = KelotraText,
    outline = KelotraBorder,
    error = KelotraDanger,
)

@Composable
fun KelotraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KelotraColorScheme,
        content = content,
    )
}

fun loanStatusContainerColor(status: LoanStatus): Color =
    when (status) {
        LoanStatus.ACTIVE -> Color(0xFFE7F0FF)
        LoanStatus.DUE_SOON -> Color(0xFFFFF5D6)
        LoanStatus.OVERDUE -> Color(0xFFFFE7E3)
        LoanStatus.COMPLETED -> Color(0xFFE5F6ED)
    }

fun loanStatusContentColor(status: LoanStatus): Color =
    when (status) {
        LoanStatus.ACTIVE -> KelotraInfo
        LoanStatus.DUE_SOON -> KelotraWarning
        LoanStatus.OVERDUE -> KelotraDanger
        LoanStatus.COMPLETED -> KelotraSuccess
    }

fun conditionContentColor(condition: AssetCondition): Color =
    when (condition) {
        AssetCondition.GOOD -> KelotraSuccess
        AssetCondition.DAMAGED -> KelotraDanger
        AssetCondition.LOST -> KelotraWarning
    }

fun conditionContainerColor(condition: AssetCondition): Color =
    when (condition) {
        AssetCondition.GOOD -> Color(0xFFE5F6ED)
        AssetCondition.DAMAGED -> Color(0xFFFFE7E3)
        AssetCondition.LOST -> Color(0xFFFFF5D6)
    }

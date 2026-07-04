package com.kelotra.app.core

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class KelotraLayoutMode {
    MOBILE,
    EXPANDED,
}

fun kelotraLayoutMode(width: Dp): KelotraLayoutMode =
    if (width >= 840.dp) KelotraLayoutMode.EXPANDED else KelotraLayoutMode.MOBILE

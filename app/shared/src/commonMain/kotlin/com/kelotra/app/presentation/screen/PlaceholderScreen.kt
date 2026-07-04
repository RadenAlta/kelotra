package com.kelotra.app.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kelotra.app.presentation.component.InfoGrid
import com.kelotra.app.presentation.component.PageHeader
import com.kelotra.app.presentation.component.SectionCard

@Composable
fun PlaceholderScreen(
    title: String,
    subtitle: String,
    items: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageHeader(
                title = title,
                subtitle = subtitle,
            )
        }
        item {
            SectionCard(title = "Status milestone") {
                InfoGrid(items = items)
            }
        }
    }
}

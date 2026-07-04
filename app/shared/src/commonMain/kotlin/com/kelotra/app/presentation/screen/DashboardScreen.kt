package com.kelotra.app.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kelotra.app.data.DummyKelotraData
import com.kelotra.app.presentation.component.ActivityRow
import com.kelotra.app.presentation.component.CategorySummaryRow
import com.kelotra.app.presentation.component.MetricGrid
import com.kelotra.app.presentation.component.PageHeader
import com.kelotra.app.presentation.component.SectionCard

@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            PageHeader(
                title = "Dashboard",
                subtitle = "Ringkasan kondisi aset dan aktivitas inventaris organisasi.",
            )
        }

        item {
            MetricGrid(metrics = DummyKelotraData.dashboardMetrics)
        }

        item {
            DashboardPanels()
        }
    }
}

@Composable
private fun DashboardPanels() {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth >= 920.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                RecentActivityPanel(modifier = Modifier.weight(1.2f))
                CategorySummaryPanel(modifier = Modifier.weight(1f))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                RecentActivityPanel()
                CategorySummaryPanel()
            }
        }
    }
}

@Composable
private fun RecentActivityPanel(modifier: Modifier = Modifier) {
    SectionCard(
        title = "Aktivitas terbaru",
        trailing = "${DummyKelotraData.recentActivities.size} aktivitas",
        modifier = modifier,
    ) {
        DummyKelotraData.recentActivities.forEachIndexed { index, activity ->
            ActivityRow(activity = activity)
            if (index != DummyKelotraData.recentActivities.lastIndex) {
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun CategorySummaryPanel(modifier: Modifier = Modifier) {
    SectionCard(
        title = "Aset berdasarkan kategori",
        trailing = "${DummyKelotraData.categories.size} kategori",
        modifier = modifier,
    ) {
        DummyKelotraData.categorySummaries.forEachIndexed { index, summary ->
            CategorySummaryRow(
                summary = summary,
                totalAssets = DummyKelotraData.assets.size,
            )
            if (index != DummyKelotraData.categorySummaries.lastIndex) {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

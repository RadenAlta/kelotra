package com.kelotra.app.presentation.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kelotra.app.data.CategorySummary
import com.kelotra.app.data.DashboardMetric
import com.kelotra.app.domain.model.ActivityType
import com.kelotra.app.domain.model.Asset
import com.kelotra.app.domain.model.AssetCondition
import com.kelotra.app.domain.model.InventoryActivity
import com.kelotra.app.domain.model.LoanRecord
import com.kelotra.app.domain.model.LoanStatus
import com.kelotra.app.domain.model.ReturnRecord
import com.kelotra.app.presentation.theme.KelotraBorder
import com.kelotra.app.presentation.theme.KelotraCard
import com.kelotra.app.presentation.theme.KelotraDanger
import com.kelotra.app.presentation.theme.KelotraGreen
import com.kelotra.app.presentation.theme.KelotraInfo
import com.kelotra.app.presentation.theme.KelotraMint
import com.kelotra.app.presentation.theme.KelotraMuted
import com.kelotra.app.presentation.theme.KelotraSuccess
import com.kelotra.app.presentation.theme.KelotraText
import com.kelotra.app.presentation.theme.KelotraWarning
import com.kelotra.app.presentation.theme.conditionContainerColor
import com.kelotra.app.presentation.theme.conditionContentColor
import com.kelotra.app.presentation.theme.loanStatusContainerColor
import com.kelotra.app.presentation.theme.loanStatusContentColor

@Composable
fun PageHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = KelotraText,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = KelotraMuted,
        )
    }
}

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = KelotraCard),
        border = BorderStroke(1.dp, KelotraBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = KelotraText,
                )
                if (trailing != null) {
                    Text(
                        text = trailing,
                        style = MaterialTheme.typography.labelMedium,
                        color = KelotraGreen,
                    )
                }
            }
            content()
        }
    }
}

@Composable
fun MetricGrid(
    metrics: List<DashboardMetric>,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth >= 960.dp -> 4
            maxWidth >= 520.dp -> 2
            else -> 2
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            metrics.chunked(columns).forEach { rowMetrics ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowMetrics.forEach { metric ->
                        MetricCard(
                            metric = metric,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - rowMetrics.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun MetricCard(
    metric: DashboardMetric,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = KelotraCard),
        border = BorderStroke(1.dp, KelotraBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = metric.label,
                style = MaterialTheme.typography.labelLarge,
                color = KelotraMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = metric.value.toString(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = KelotraGreen,
            )
            Text(
                text = metric.helper,
                style = MaterialTheme.typography.bodySmall,
                color = KelotraMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun CategorySummaryRow(
    summary: CategorySummary,
    totalAssets: Int,
    modifier: Modifier = Modifier,
) {
    val fraction = if (totalAssets == 0) 0f else summary.totalAssets.toFloat() / totalAssets.toFloat()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.category.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = KelotraText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = summary.category.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = KelotraMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "${summary.totalAssets} aset",
                style = MaterialTheme.typography.labelLarge,
                color = KelotraGreen,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(KelotraMint),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(KelotraGreen),
            )
        }
    }
}

@Composable
fun AssetCard(
    asset: Asset,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = KelotraCard),
        border = BorderStroke(1.dp, KelotraBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = asset.assetCode,
                        style = MaterialTheme.typography.labelMedium,
                        color = KelotraGreen,
                    )
                    Text(
                        text = asset.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = KelotraText,
                    )
                }
                AssetConditionChip(condition = asset.condition)
            }
            InfoGrid(
                items = listOf(
                    "Kategori" to asset.categoryName,
                    "Tersedia" to "${asset.availableQuantity} dari ${asset.quantity}",
                    "Lokasi" to asset.location,
                    "Deskripsi" to asset.description.ifBlank { "-" },
                ),
            )
        }
    }
}

@Composable
fun LoanCard(
    loan: LoanRecord,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = KelotraCard),
        border = BorderStroke(1.dp, KelotraBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = loan.assetName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = KelotraText,
                    )
                    Text(
                        text = "${loan.borrowerName} - ${loan.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        color = KelotraMuted,
                    )
                }
                LoanStatusChip(status = loan.status)
            }
            InfoGrid(
                items = listOf(
                    "Dipinjam" to loan.borrowedAt,
                    "Jatuh tempo" to loan.dueAt,
                ),
            )
        }
    }
}

@Composable
fun ReturnCard(
    record: ReturnRecord,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = KelotraCard),
        border = BorderStroke(1.dp, KelotraBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.assetName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = KelotraText,
                    )
                    Text(
                        text = record.borrowerName,
                        style = MaterialTheme.typography.bodySmall,
                        color = KelotraMuted,
                    )
                }
                Text(
                    text = record.condition.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = conditionContentColor(record.condition),
                )
            }
            Text(
                text = record.returnedAt,
                style = MaterialTheme.typography.labelMedium,
                color = KelotraGreen,
            )
            Text(
                text = record.note,
                style = MaterialTheme.typography.bodySmall,
                color = KelotraMuted,
            )
        }
    }
}

@Composable
fun ActivityRow(
    activity: InventoryActivity,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        ActivityMarker(type = activity.type)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = activity.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = KelotraText,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = activity.timestamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = KelotraMuted,
                )
            }
            Text(
                text = activity.description,
                style = MaterialTheme.typography.bodySmall,
                color = KelotraMuted,
            )
        }
    }
}

@Composable
fun AssetConditionChip(condition: AssetCondition) {
    LabelChip(
        text = condition.label,
        containerColor = conditionContainerColor(condition),
        contentColor = conditionContentColor(condition),
    )
}

@Composable
fun LoanStatusChip(status: LoanStatus) {
    LabelChip(
        text = status.label,
        containerColor = loanStatusContainerColor(status),
        contentColor = loanStatusContentColor(status),
    )
}

@Composable
fun LabelChip(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun InfoGrid(
    items: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 520.dp) 2 else 1
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.chunked(columns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowItems.forEach { item ->
                        InfoItem(
                            label = item.first,
                            value = item.second,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun InfoItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = KelotraMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = KelotraText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ActivityMarker(type: ActivityType) {
    val color = when (type) {
        ActivityType.ASSET_CREATED -> KelotraGreen
        ActivityType.ASSET_DELETED -> KelotraDanger
        ActivityType.BORROWED -> KelotraInfo
        ActivityType.BORROW_APPROVED -> KelotraSuccess
        ActivityType.BORROW_REJECTED -> KelotraDanger
        ActivityType.RETURNED -> KelotraSuccess
        ActivityType.RETURN_VERIFIED -> KelotraSuccess
        ActivityType.MAINTENANCE -> KelotraWarning
        ActivityType.UPDATED -> KelotraMuted
        ActivityType.ASSET_FLAGGED -> KelotraWarning
    }

    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.12f),
        contentColor = color,
        modifier = Modifier.size(34.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = type.label.take(1),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

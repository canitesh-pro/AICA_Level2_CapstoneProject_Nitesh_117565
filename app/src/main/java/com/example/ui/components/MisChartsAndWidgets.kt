package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.engine.MisCalculationEngine
import com.example.data.model.AgingBucket
import com.example.data.model.CurrencyCode
import com.example.data.model.DisplayScale
import com.example.data.model.KpiMetric
import com.example.data.model.MisProject
import com.example.data.model.MonthlyCashFlowPoint
import com.example.data.model.RagStatus
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMisColors
import kotlin.math.abs
import kotlin.math.max

@Composable
fun RagStatusBadge(
    status: RagStatus,
    customLabel: String = status.label
) {
    val misColors = LocalMisColors.current
    val color = when (status) {
        RagStatus.GREEN -> misColors.positive
        RagStatus.AMBER -> misColors.warning
        RagStatus.RED -> misColors.negative
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = customLabel,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun ExecutiveKpiCard(
    kpi: KpiMetric,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val misColors = LocalMisColors.current
    val statusColor = when (kpi.status) {
        RagStatus.GREEN -> misColors.positive
        RagStatus.AMBER -> misColors.warning
        RagStatus.RED -> misColors.negative
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, misColors.cardBorder),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("kpi_card_${kpi.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = kpi.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
            }
            Text(
                text = kpi.valueText,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = kpi.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CashFlowBarChart(
    points: List<MonthlyCashFlowPoint>,
    currency: CurrencyCode,
    confidentialMode: Boolean,
    modifier: Modifier = Modifier
) {
    val misColors = LocalMisColors.current
    val inflowColor = misColors.chartPrimary
    val outflowColor = misColors.chartSecondary
    val gridColor = misColors.cardBorder.copy(alpha = 0.55f)
    val maxVal = (points.maxOfOrNull { max(it.inflowOmrM, it.outflowOmrM) } ?: 8.0) * 1.15

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, misColors.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Monthly Cash Flow Performance",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${currency.symbol} million · Actual Inflow vs Outflow",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LegendDot("Inflow", inflowColor)
                    LegendDot("Outflow", outflowColor)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(165.dp)
            ) {
                val chartHeight = size.height - 20f
                val stepWidth = size.width / points.size.coerceAtLeast(1)
                val barWidth = (stepWidth * 0.28f).coerceAtMost(32f)
                val gap = 6f

                for (i in 0..3) {
                    val y = chartHeight * (i / 3f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.5f
                    )
                }

                points.forEachIndexed { idx, p ->
                    val centerX = stepWidth * idx + stepWidth / 2f
                    val inH = ((p.inflowOmrM / maxVal).toFloat() * chartHeight).coerceAtLeast(4f)
                    val outH = ((p.outflowOmrM / maxVal).toFloat() * chartHeight).coerceAtLeast(4f)

                    drawRoundRect(
                        color = inflowColor,
                        topLeft = Offset(centerX - barWidth - gap / 2f, chartHeight - inH),
                        size = Size(barWidth, inH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawRoundRect(
                        color = outflowColor,
                        topLeft = Offset(centerX + gap / 2f, chartHeight - outH),
                        size = Size(barWidth, outH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                points.forEach { p ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = p.monthLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (confidentialMode) "••" else String.format("%.1f/%.1f", p.inflowOmrM, p.outflowOmrM),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RollingCashChart(
    items: List<Pair<String, Double>>,
    currency: CurrencyCode,
    confidentialMode: Boolean,
    modifier: Modifier = Modifier
) {
    val misColors = LocalMisColors.current
    val maxAbs = (items.maxOfOrNull { abs(it.second) } ?: 2.0) * 1.15

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, misColors.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "13-Week Rolling Net Cash Forecast",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Net Surplus / (Deficit) in ${currency.symbol}M · Liquidity Floor Monitor",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                val midY = size.height * 0.58f
                drawLine(
                    color = misColors.cardBorder,
                    start = Offset(0f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 2f
                )
                val step = size.width / items.size.coerceAtLeast(1)
                val barW = (step * 0.45f).coerceAtMost(42f)

                items.forEachIndexed { idx, (_, valM) ->
                    val x = step * idx + (step - barW) / 2f
                    val barH = ((abs(valM) / maxAbs).toFloat() * (size.height * 0.48f)).coerceAtLeast(6f)
                    val topY = if (valM >= 0) midY - barH else midY
                    val color = if (valM >= 0) misColors.positive else misColors.negative
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, topY),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                items.forEach { (label, valM) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (confidentialMode) "••" else String.format("%+.2f", valM),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (valM >= 0) misColors.positive else misColors.negative
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConstructionPerformanceCard(
    projects: List<MisProject>,
    onProjectClick: (MisProject) -> Unit,
    modifier: Modifier = Modifier
) {
    val misColors = LocalMisColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, misColors.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Project Construction Performance",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Weighted Physical Actual vs Approved Plan (Tap to drill down)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            projects.forEach { project ->
                val variance = project.progressVariancePp
                val barColor = when {
                    variance >= 0.0 -> misColors.positive
                    variance >= -4.0 -> misColors.warning
                    else -> misColors.negative
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onProjectClick(project) }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${project.physicalProgressPct.toInt()}% / ${project.plannedProgressPct.toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = String.format("%+.1f pp", variance),
                                style = MaterialTheme.typography.labelSmall,
                                color = barColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Dual track: Planned ghost bar + Actual solid bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(misColors.surfaceElevated)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((project.plannedProgressPct / 100.0).toFloat().coerceIn(0f, 1f))
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((project.physicalProgressPct / 100.0).toFloat().coerceIn(0f, 1f))
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(barColor)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UnitInventoryCard(
    sold: Long,
    reserved: Long,
    available: Long,
    onDrillToSales: () -> Unit,
    modifier: Modifier = Modifier
) {
    val misColors = LocalMisColors.current
    val total = (sold + reserved + available).coerceAtLeast(1L).toFloat()
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, misColors.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onDrillToSales)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Portfolio Unit Inventory",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open Unit Matrix",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                if (sold > 0) {
                    Box(
                        modifier = Modifier
                            .weight(sold / total)
                            .height(16.dp)
                            .background(misColors.positive)
                    )
                }
                if (reserved > 0) {
                    Box(
                        modifier = Modifier
                            .weight(reserved / total)
                            .height(16.dp)
                            .background(misColors.warning)
                    )
                }
                if (available > 0) {
                    Box(
                        modifier = Modifier
                            .weight(available / total)
                            .height(16.dp)
                            .background(misColors.chartSecondary)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                InventoryStat("Sold", sold, misColors.positive)
                InventoryStat("Reserved", reserved, misColors.warning)
                InventoryStat("Available", available, misColors.chartSecondary)
            }
        }
    }
}

@Composable
private fun InventoryStat(label: String, count: Long, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Column {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                count.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun AgingHorizontalChart(
    buckets: List<AgingBucket>,
    currency: CurrencyCode,
    scale: DisplayScale,
    confidentialMode: Boolean,
    modifier: Modifier = Modifier
) {
    val misColors = LocalMisColors.current
    val maxAmt = (buckets.maxOfOrNull { it.amountOmrM } ?: 1.0).coerceAtLeast(0.1)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, misColors.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "7-Bucket Customer Receivables Aging",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            buckets.forEach { b ->
                val color = when (b.riskWeight) {
                    RagStatus.GREEN -> misColors.positive
                    RagStatus.AMBER -> misColors.warning
                    RagStatus.RED -> misColors.negative
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${b.label} (${b.customerCount} accts)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            MisCalculationEngine.formatAmountFromMillions(b.amountOmrM, currency, scale, confidentialMode),
                            style = MaterialTheme.typography.labelSmall,
                            color = color
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(misColors.surfaceElevated)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((b.amountOmrM / maxAmt).toFloat().coerceIn(0.03f, 1f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(color)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun KpiFormulaInspectorDialog(
    kpi: KpiMetric,
    period: String,
    onDrillDown: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(kpi.title, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = kpi.valueText,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.primary
                )
                RagStatusBadge(kpi.status)
                HorizontalDivider()
                InfoLine("Definition", kpi.definition)
                InfoLine("Calculation Formula", kpi.formula)
                InfoLine("Verified Source", kpi.source)
                InfoLine("Reporting Period", period)
            }
        },
        confirmButton = {
            Button(onClick = {
                onDismiss()
                onDrillDown(kpi.drillTarget)
            }) {
                Text("Drill Down")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun ProjectDrillDownDialog(
    project: MisProject,
    currency: CurrencyCode,
    scale: DisplayScale,
    confidentialMode: Boolean,
    onSimulateProject: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val misColors = LocalMisColors.current
    val cpi = if (project.actualIncurredCostOmr > 0) {
        (project.approvedBudgetOmr * (project.physicalProgressPct / 100.0)) / project.actualIncurredCostOmr
    } else 1.0
    val spi = if (project.plannedProgressPct > 0) project.physicalProgressPct / project.plannedProgressPct else 1.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(project.name, style = MaterialTheme.typography.titleLarge)
                    Text("${project.code} · ${project.entityName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RagStatusBadge(RagStatus.safeValueOf(project.riskRating), "Risk: ${project.riskRating}")
                HorizontalDivider()
                DetailRow("Gross Dev. Value", MisCalculationEngine.formatAmountFromMillions(project.gdvOmr, currency, scale, confidentialMode))
                DetailRow("Contracted Sales", MisCalculationEngine.formatAmountFromMillions(project.contractedSalesOmr, currency, scale, confidentialMode))
                DetailRow("Collections", MisCalculationEngine.formatAmountFromMillions(project.collectionsOmr, currency, scale, confidentialMode))
                DetailRow("Overdue Rec.", MisCalculationEngine.formatAmountFromMillions(project.overdueReceivablesOmr, currency, scale, confidentialMode))
                HorizontalDivider()
                DetailRow("Approved Budget", MisCalculationEngine.formatAmountFromMillions(project.approvedBudgetOmr, currency, scale, confidentialMode))
                DetailRow("Incurred + ETC", MisCalculationEngine.formatAmountFromMillions(project.forecastFinalCostOmr, currency, scale, confidentialMode))
                DetailRow("Committed Cost", MisCalculationEngine.formatAmountFromMillions(project.committedCostOmr, currency, scale, confidentialMode))
                DetailRow("Forecast Margin", MisCalculationEngine.formatPercent(project.forecastMarginPct))
                HorizontalDivider()
                DetailRow("Physical / Plan", "${project.physicalProgressPct}% / ${project.plannedProgressPct}%")
                DetailRow("EVM SPI / CPI", String.format("%.2fx / %.2fx", spi, cpi))
                DetailRow("Units (S/R/A)", "${project.soldUnits} / ${project.reservedUnits} / ${project.availableUnits}")
                DetailRow("Debt / DSCR", "${MisCalculationEngine.formatAmountFromMillions(project.debtDrawnOmr, currency, scale, confidentialMode)} · ${project.dscr}x")
                DetailRow("Target Handover", project.expectedHandover)
            }
        },
        confirmButton = {
            Button(onClick = {
                onDismiss()
                onSimulateProject(project.id)
            }) {
                Text("Simulate Scenario")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
    }
}

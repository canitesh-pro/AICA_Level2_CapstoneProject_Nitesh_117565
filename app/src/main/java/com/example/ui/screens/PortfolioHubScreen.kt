package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.engine.MisCalculationEngine
import com.example.data.model.CurrencyCode
import com.example.data.model.DisplayScale
import com.example.data.model.MisProject
import com.example.data.model.RagStatus
import com.example.data.model.UnitCell
import com.example.data.model.WorkspaceSettings
import com.example.data.seed.SampleOmanPortfolio
import com.example.ui.components.AgingHorizontalChart
import com.example.ui.components.ProjectDrillDownDialog
import com.example.ui.components.RagStatusBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMisColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortfolioHubScreen(
    initialSubTab: Int = 0,
    settings: WorkspaceSettings,
    projects: List<MisProject>,
    summary: MisCalculationEngine.ConsolidatedSummary,
    onSimulateProject: (String) -> Unit
) {
    val currency = CurrencyCode.safeValueOf(settings.currencyCode)
    val scale = DisplayScale.safeValueOf(settings.displayScale)
    val confidential = settings.confidentialMode

    var selectedTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    val tabs = listOf("Projects & Cost", "Sales & Matrix", "Collections", "Procurement")
    var selectedProject by remember { mutableStateOf<MisProject?>(null) }

    if (selectedProject != null) {
        ProjectDrillDownDialog(
            project = selectedProject!!,
            currency = currency,
            scale = scale,
            confidentialMode = confidential,
            onSimulateProject = onSimulateProject,
            onDismiss = { selectedProject = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("portfolio_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> ProjectsCostTab(projects, currency, scale, confidential) { selectedProject = it }
            1 -> SalesAndMatrixTab(summary, currency, scale, confidential)
            2 -> CollectionsTab(summary, currency, scale, confidential)
            3 -> ProcurementTab(currency, scale, confidential)
        }
    }
}

@Composable
private fun ProjectsCostTab(
    projects: List<MisProject>,
    currency: CurrencyCode,
    scale: DisplayScale,
    confidential: Boolean,
    onSelectProject: (MisProject) -> Unit
) {
    val misColors = LocalMisColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(projects, key = { it.id }) { p ->
            val rag = RagStatus.safeValueOf(p.riskRating)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, misColors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectProject(p) }
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, style = MaterialTheme.typography.titleLarge)
                            Text("${p.code} · ${p.entityName} · ${p.propertyType}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        RagStatusBadge(rag, "${p.projectStatus}")
                    }
                    HorizontalDivider(color = misColors.cardBorder.copy(alpha = 0.5f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ColStat("GDV", MisCalculationEngine.formatAmountFromMillions(p.gdvOmr, currency, scale, confidential))
                        ColStat("Contracted", MisCalculationEngine.formatAmountFromMillions(p.contractedSalesOmr, currency, scale, confidential))
                        ColStat("Forecast Cost", MisCalculationEngine.formatAmountFromMillions(p.forecastFinalCostOmr, currency, scale, confidential))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ColStat("Progress", "${p.physicalProgressPct.toInt()}% / ${p.plannedProgressPct.toInt()}%")
                        ColStat("Overrun", MisCalculationEngine.formatPercent(p.forecastCostOverrunPct))
                        ColStat("Units Sold", "${p.soldUnits}/${p.totalUnits}")
                    }
                }
            }
        }
    }
}

@Composable
private fun SalesAndMatrixTab(
    summary: MisCalculationEngine.ConsolidatedSummary,
    currency: CurrencyCode,
    scale: DisplayScale,
    confidential: Boolean
) {
    val misColors = LocalMisColors.current
    var selectedUnit by remember { mutableStateOf<UnitCell?>(null) }

    if (selectedUnit != null) {
        val u = selectedUnit!!
        AlertDialog(
            onDismissRequest = { selectedUnit = null },
            title = { Text("Unit ${u.unitCode} (${u.floorLabel})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Type: ${u.unitType}")
                    Text("Saleable Area: ${u.areaSqm} sqm")
                    Text("Approved Price: ${if (confidential) "•••" else "${currency.symbol} ${String.format("%.1fK", u.priceOmrK * currency.rateFromOmr)}"}")
                    Text("Price / sqm: ${if (confidential) "•••" else "${currency.symbol} ${String.format("%.0f", (u.priceOmrK * 1000.0 / u.areaSqm) * currency.rateFromOmr)}"}")
                    Text("Status: ${u.status}", fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = { TextButton(onClick = { selectedUnit = null }) { Text("Close") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, misColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Commercial Sales Funnel", style = MaterialTheme.typography.titleLarge)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ColStat("GDV", MisCalculationEngine.formatAmountFromMillions(summary.totalGdvOmrM, currency, scale, confidential))
                        ColStat("Contracted", MisCalculationEngine.formatAmountFromMillions(summary.contractedSalesOmrM, currency, scale, confidential))
                        ColStat("Remaining GDV", MisCalculationEngine.formatAmountFromMillions((summary.totalGdvOmrM - summary.contractedSalesOmrM).coerceAtLeast(0.0), currency, scale, confidential))
                    }
                    Text(
                        "Units: ${summary.soldUnits} Sold · ${summary.reservedUnits} Reserved · ${summary.availableUnits} Available",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            Text("Floor-Wise Unit Availability Matrix (Sample Floors)", style = MaterialTheme.typography.titleLarge)
            Text("Tap any unit tile to inspect unit pricing & area.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        val rows = SampleOmanPortfolio.unitMatrixSample.chunked(4)
        items(rows) { rowUnits ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowUnits.forEach { unit ->
                    val bgColor = when (unit.status) {
                        "SOLD" -> misColors.positive.copy(alpha = 0.22f)
                        "RESERVED" -> misColors.warning.copy(alpha = 0.22f)
                        else -> misColors.chartSecondary.copy(alpha = 0.20f)
                    }
                    val borderColor = when (unit.status) {
                        "SOLD" -> misColors.positive
                        "RESERVED" -> misColors.warning
                        else -> misColors.chartSecondary
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = bgColor,
                        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedUnit = unit }
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(unit.unitCode, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text(unit.status.take(4), style = MaterialTheme.typography.labelMedium, color = borderColor)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionsTab(
    summary: MisCalculationEngine.ConsolidatedSummary,
    currency: CurrencyCode,
    scale: DisplayScale,
    confidential: Boolean
) {
    val misColors = LocalMisColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AgingHorizontalChart(
                buckets = SampleOmanPortfolio.agingBuckets,
                currency = currency,
                scale = scale,
                confidentialMode = confidential
            )
        }
        item {
            Text("High-Risk Overdue Customer Accounts", style = MaterialTheme.typography.titleLarge)
        }
        items(SampleOmanPortfolio.highRiskCustomers) { c ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, misColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(c.customerName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        RagStatusBadge(c.riskLevel, "${c.overdueDays}d overdue")
                    }
                    Text("${c.projectName} · Unit ${c.unitRef} · Officer: ${c.officer}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        if (confidential) "Overdue: •••" else "Overdue: ${currency.symbol} ${String.format("%.1fK", c.overdueOmrK * currency.rateFromOmr)} (Collected ${String.format("%.0fK", c.collectedOmrK)} / ${String.format("%.0fK", c.contractedOmrK)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = misColors.negative
                    )
                }
            }
        }
    }
}

@Composable
private fun ProcurementTab(
    currency: CurrencyCode,
    scale: DisplayScale,
    confidential: Boolean
) {
    val misColors = LocalMisColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Contractor Commitments & Variation Register", style = MaterialTheme.typography.titleLarge)
        }
        items(SampleOmanPortfolio.contractorContracts) { con ->
            val revised = con.originalAwardOmrM + con.approvedVoOmrM
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, misColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(con.contractorName, style = MaterialTheme.typography.titleMedium)
                            Text("${con.contractRef} · ${con.projectName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        RagStatusBadge(con.alertLevel, "Guar. ${con.guaranteeExpiry}")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ColStat("Revised Contract", MisCalculationEngine.formatAmountFromMillions(revised, currency, scale, confidential))
                        ColStat("Pending VOs", MisCalculationEngine.formatAmountFromMillions(con.pendingVoOmrM, currency, scale, confidential))
                        ColStat("Retention Held", MisCalculationEngine.formatAmountFromMillions(con.retentionHeldOmrM, currency, scale, confidential))
                    }
                }
            }
        }
    }
}

@Composable
private fun ColStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

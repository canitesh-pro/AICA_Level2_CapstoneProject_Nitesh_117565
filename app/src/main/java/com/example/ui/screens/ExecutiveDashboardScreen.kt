package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.KpiMetric
import com.example.data.model.MisException
import com.example.data.model.MisProject
import com.example.data.model.RagStatus
import com.example.data.model.UiState
import com.example.data.model.WorkspaceSettings
import com.example.data.seed.SampleOmanPortfolio
import com.example.ui.components.CashFlowBarChart
import com.example.ui.components.ConstructionPerformanceCard
import com.example.ui.components.ExecutiveKpiCard
import com.example.ui.components.KpiFormulaInspectorDialog
import com.example.ui.components.ProjectDrillDownDialog
import com.example.ui.components.RagStatusBadge
import com.example.ui.components.UnitInventoryCard
import com.example.ui.theme.LocalMisColors

@Composable
fun ExecutiveDashboardScreen(
    settings: WorkspaceSettings,
    projectsState: UiState<List<MisProject>>,
    filteredProjects: List<MisProject>,
    summary: MisCalculationEngine.ConsolidatedSummary,
    exceptionsState: UiState<List<MisException>>,
    selectedEntity: String,
    includeCompleted: Boolean,
    onSelectEntity: (String) -> Unit,
    onToggleIncludeCompleted: (Boolean) -> Unit,
    onNavigateModule: (String) -> Unit,
    onSimulateProject: (String) -> Unit
) {
    val misColors = LocalMisColors.current
    val currency = CurrencyCode.safeValueOf(settings.currencyCode)
    val scale = DisplayScale.safeValueOf(settings.displayScale)
    val confidential = settings.confidentialMode

    var inspectedKpi by remember { mutableStateOf<KpiMetric?>(null) }
    var inspectedProject by remember { mutableStateOf<MisProject?>(null) }

    val kpis = remember(summary, currency, scale, confidential, settings.minLiquidityThresholdM) {
        MisCalculationEngine.buildExecutiveKpis(
            summary = summary,
            currency = currency,
            scale = scale,
            confidentialMode = confidential,
            minLiquidityM = settings.minLiquidityThresholdM
        )
    }

    val exceptions = (exceptionsState as? UiState.Success)?.data.orEmpty()
        .filter { it.resolutionStatus != "RESOLVED" }

    if (inspectedKpi != null) {
        KpiFormulaInspectorDialog(
            kpi = inspectedKpi!!,
            period = settings.activePeriod,
            onDrillDown = onNavigateModule,
            onDismiss = { inspectedKpi = null }
        )
    }

    if (inspectedProject != null) {
        ProjectDrillDownDialog(
            project = inspectedProject!!,
            currency = currency,
            scale = scale,
            confidentialMode = confidential,
            onSimulateProject = onSimulateProject,
            onDismiss = { inspectedProject = null }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (settings.sampleDataLoaded) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Illustrative Fictional Portfolio · Al-Mawj Oman (${SampleOmanPortfolio.reportingPeriods.firstOrNull { it.first == settings.activePeriod }?.second ?: settings.activePeriod})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Entity & Scope Filter Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SampleOmanPortfolio.legalEntities.forEach { entity ->
                    FilterChip(
                        selected = selectedEntity == entity,
                        onClick = { onSelectEntity(entity) },
                        label = {
                            Text(
                                text = if (entity.startsWith("All")) "Consolidated" else entity.removePrefix("Al-Mawj "),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
                FilterChip(
                    selected = includeCompleted,
                    onClick = { onToggleIncludeCompleted(!includeCompleted) },
                    label = {
                        Text(
                            text = if (includeCompleted) "All 5 Projects" else "Active Only",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                )
            }
        }

        // Loading / Empty / KPI Grid
        when (projectsState) {
            is UiState.Loading -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = projectsState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (filteredProjects.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, misColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "No active projects in current scope",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Upload a Trial Balance in Data Centre or reload the fictional Oman sample portfolio in Administration.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    item {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val columns = if (maxWidth >= 600.dp) 4 else 2
                            val rows = kpis.chunked(columns)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                rows.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowItems.forEach { kpi ->
                                            ExecutiveKpiCard(
                                                kpi = kpi,
                                                onClick = { inspectedKpi = kpi },
                                                modifier = Modifier.weight(1f)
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

                    // Cash Flow Chart
                    item {
                        CashFlowBarChart(
                            points = SampleOmanPortfolio.monthlyCashFlows,
                            currency = currency,
                            confidentialMode = confidential
                        )
                    }

                    // Construction Performance
                    item {
                        ConstructionPerformanceCard(
                            projects = filteredProjects,
                            onProjectClick = { inspectedProject = it }
                        )
                    }

                    // Unit Inventory Bar
                    item {
                        UnitInventoryCard(
                            sold = summary.soldUnits,
                            reserved = summary.reservedUnits,
                            available = summary.availableUnits,
                            onDrillToSales = { onNavigateModule("SALES") }
                        )
                    }
                }
            }
        }

        // Management Exception Alerts
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, misColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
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
                            text = "Management Exception Alerts",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${exceptions.size} Active",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onNavigateModule("RISKS") }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("view_all_exceptions_btn")
                        )
                    }

                    if (exceptions.isEmpty()) {
                        Text(
                            text = "No open management exceptions.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        exceptions.take(4).forEach { ex ->
                            val rag = RagStatus.safeValueOf(ex.severity)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = misColors.surfaceElevated.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, misColors.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onNavigateModule("RISKS") }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = when (rag) {
                                            RagStatus.RED -> misColors.negative
                                            RagStatus.AMBER -> misColors.warning
                                            RagStatus.GREEN -> misColors.positive
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = ex.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            RagStatusBadge(rag)
                                        }
                                        Text(
                                            text = ex.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Owner: ${ex.owner} · Impact: ${MisCalculationEngine.formatAmountFromMillions(ex.financialImpactOmr, currency, scale, confidential)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

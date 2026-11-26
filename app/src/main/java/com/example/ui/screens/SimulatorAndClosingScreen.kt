package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Slider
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
import com.example.data.model.ClosingPeriod
import com.example.data.model.CurrencyCode
import com.example.data.model.DisplayScale
import com.example.data.model.MisException
import com.example.data.model.MisProject
import com.example.data.model.RagStatus
import com.example.data.model.ScenarioInput
import com.example.data.model.ScenarioResult
import com.example.data.model.UiState
import com.example.data.model.WorkspaceSettings
import com.example.data.seed.SampleOmanPortfolio
import com.example.ui.components.RagStatusBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMisColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimulatorAndClosingScreen(
    initialSubTab: Int = 0,
    settings: WorkspaceSettings,
    projects: List<MisProject>,
    scenarioInput: ScenarioInput,
    scenarioResult: ScenarioResult,
    exceptionsState: UiState<List<MisException>>,
    closingPeriodsState: UiState<List<ClosingPeriod>>,
    onUpdateScenario: ((ScenarioInput) -> ScenarioInput) -> Unit,
    onResetScenario: () -> Unit,
    onUpdateException: (MisException, String, String) -> Unit,
    onUpdateClosingWorkflow: (ClosingPeriod, String, Long, String) -> Unit
) {
    var selectedTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    val tabs = listOf("Scenario Simulator", "Risk Register", "Monthly Closing")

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
                    modifier = Modifier.testTag("sim_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> ScenarioSimulatorTab(
                settings = settings,
                projects = projects,
                input = scenarioInput,
                result = scenarioResult,
                onUpdateScenario = onUpdateScenario,
                onResetScenario = onResetScenario
            )
            1 -> RiskRegisterTab(
                settings = settings,
                exceptionsState = exceptionsState,
                onUpdateException = onUpdateException
            )
            2 -> MonthlyClosingTab(
                closingPeriodsState = closingPeriodsState,
                onUpdateClosingWorkflow = onUpdateClosingWorkflow
            )
        }
    }
}

@Composable
private fun ScenarioSimulatorTab(
    settings: WorkspaceSettings,
    projects: List<MisProject>,
    input: ScenarioInput,
    result: ScenarioResult,
    onUpdateScenario: ((ScenarioInput) -> ScenarioInput) -> Unit,
    onResetScenario: () -> Unit
) {
    val misColors = LocalMisColors.current
    val currency = CurrencyCode.safeValueOf(settings.currencyCode)
    val scale = DisplayScale.safeValueOf(settings.displayScale)
    val confidential = settings.confidentialMode
    val impactPositive = result.profitImpactOmrM >= 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = input.projectId == "CONSOL",
                    onClick = { onUpdateScenario { it.copy(projectId = "CONSOL") } },
                    label = { Text("Consolidated Portfolio") }
                )
                projects.filter { it.projectStatus == "ACTIVE" }.forEach { p ->
                    FilterChip(
                        selected = input.projectId == p.id,
                        onClick = { onUpdateScenario { it.copy(projectId = p.id) } },
                        label = { Text(p.name) }
                    )
                }
            }
        }

        // Output Impact Card (Section 7 layout)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (impactPositive) misColors.positive.copy(alpha = 0.6f) else misColors.negative.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(result.projectName, style = MaterialTheme.typography.titleLarge)
                            Text("Sensitivity Simulation (Non-destructive to approved baseline)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = onResetScenario) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                            Text("Reset")
                        }
                    }

                    HorizontalDivider()

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Original Profit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                MisCalculationEngine.formatAmountFromMillions(result.originalProfitOmrM, currency, scale, confidential),
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily)
                            )
                            Text("Margin ${MisCalculationEngine.formatPercent(result.originalMarginPct, 2)}", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Revised Profit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(
                                MisCalculationEngine.formatAmountFromMillions(result.revisedProfitOmrM, currency, scale, confidential),
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                                color = if (impactPositive) misColors.positive else misColors.negative
                            )
                            Text("Margin ${MisCalculationEngine.formatPercent(result.revisedMarginPct, 2)}", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = (if (impactPositive) misColors.positive else misColors.negative).copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "Profit Impact: ${if (confidential) "•••" else String.format("%+.2fM %s", result.profitImpactOmrM * currency.rateFromOmr, currency.symbol)} (${MisCalculationEngine.formatPercent(result.profitImpactPct)})",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (impactPositive) misColors.positive else misColors.negative
                            )
                            Text(
                                "Est. Project IRR: ${MisCalculationEngine.formatPercent(result.estimatedIrrPct)} · NPV @9.5%: ${MisCalculationEngine.formatAmountFromMillions(result.estimatedNpvOmrM, currency, scale, confidential)} · Break-Even Sales: ${MisCalculationEngine.formatAmountFromMillions(result.breakEvenSalesOmrM, currency, scale, confidential)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Particulars table
                    HorizontalDivider()
                    ComparisonRow("Sales Value", result.originalSalesOmrM, result.revisedSalesOmrM, currency, scale, confidential)
                    ComparisonRow("Development Cost", result.originalCostOmrM, result.revisedCostOmrM, currency, scale, confidential)
                    ComparisonRow("Project Profit", result.originalProfitOmrM, result.revisedProfitOmrM, currency, scale, confidential)
                }
            }
        }

        // Interactive Sliders
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, misColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Scenario Stress Drivers", style = MaterialTheme.typography.titleLarge)

                    SliderControl(
                        label = "Forecast Sales Value Change",
                        valueText = "${input.salesChangePct.roundToInt()}%",
                        value = input.salesChangePct.toFloat(),
                        range = -25f..25f,
                        onValueChange = { v -> onUpdateScenario { it.copy(salesChangePct = v.roundToInt().toDouble()) } }
                    )

                    SliderControl(
                        label = "Development Cost Escalation",
                        valueText = "${input.costChangePct.roundToInt()}%",
                        value = input.costChangePct.toFloat(),
                        range = -15f..30f,
                        onValueChange = { v -> onUpdateScenario { it.copy(costChangePct = v.roundToInt().toDouble()) } }
                    )

                    SliderControl(
                        label = "Construction Delay (Months)",
                        valueText = "${input.delayMonths} mo",
                        value = input.delayMonths.toFloat(),
                        range = 0f..12f,
                        onValueChange = { v -> onUpdateScenario { it.copy(delayMonths = v.roundToInt()) } }
                    )

                    SliderControl(
                        label = "Interest Rate Shock (bps)",
                        valueText = "${input.interestRateShockBps} bps",
                        value = input.interestRateShockBps.toFloat(),
                        range = -100f..300f,
                        onValueChange = { v -> onUpdateScenario { it.copy(interestRateShockBps = v.roundToInt()) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun ComparisonRow(
    label: String,
    orig: Double,
    rev: Double,
    currency: CurrencyCode,
    scale: DisplayScale,
    confidential: Boolean
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.2f))
        Text(MisCalculationEngine.formatAmountFromMillions(orig, currency, scale, confidential, false), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
        Text(MisCalculationEngine.formatAmountFromMillions(rev, currency, scale, confidential, false), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun SliderControl(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

@Composable
private fun RiskRegisterTab(
    settings: WorkspaceSettings,
    exceptionsState: UiState<List<MisException>>,
    onUpdateException: (MisException, String, String) -> Unit
) {
    val misColors = LocalMisColors.current
    val currency = CurrencyCode.safeValueOf(settings.currencyCode)
    val scale = DisplayScale.safeValueOf(settings.displayScale)
    val confidential = settings.confidentialMode
    val exceptions = (exceptionsState as? UiState.Success)?.data.orEmpty()
    var severityFilter by remember { mutableStateOf("ALL") }
    var editing by remember { mutableStateOf<MisException?>(null) }

    if (editing != null) {
        val ex = editing!!
        var actionText by remember(ex.id) { mutableStateOf(ex.mitigationAction) }
        var status by remember(ex.id) { mutableStateOf(ex.resolutionStatus) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Manage Exception") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(ex.title, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("OPEN", "IN_REVIEW", "RESOLVED").forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                    OutlinedTextField(
                        value = actionText,
                        onValueChange = { actionText = it },
                        label = { Text("Mitigation Action Plan") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateException(ex, status, actionText)
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL", "RED", "AMBER", "GREEN").forEach { sev ->
                    FilterChip(selected = severityFilter == sev, onClick = { severityFilter = sev }, label = { Text(sev) })
                }
            }
        }
        val filtered = exceptions.filter { severityFilter == "ALL" || it.severity == severityFilter }
        items(filtered, key = { it.id }) { ex ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, misColors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { editing = ex }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(ex.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        RagStatusBadge(RagStatus.safeValueOf(ex.severity), ex.resolutionStatus)
                    }
                    Text("${ex.projectName} · ${ex.category} · Impact ${MisCalculationEngine.formatAmountFromMillions(ex.financialImpactOmr, currency, scale, confidential)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(ex.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Mitigation: ${ex.mitigationAction}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun MonthlyClosingTab(
    closingPeriodsState: UiState<List<ClosingPeriod>>,
    onUpdateClosingWorkflow: (ClosingPeriod, String, Long, String) -> Unit
) {
    val misColors = LocalMisColors.current
    val periods = (closingPeriodsState as? UiState.Success)?.data.orEmpty()
    var reopenTarget by remember { mutableStateOf<ClosingPeriod?>(null) }

    if (reopenTarget != null) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reopenTarget = null },
            title = { Text("Controlled Reopening (${reopenTarget!!.periodLabel})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Reopening a locked reporting period requires an audit reason (min. 10 characters).", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Mandatory Audit Reason") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = reason.trim().length >= 10,
                    onClick = {
                        onUpdateClosingWorkflow(reopenTarget!!, "RETURNED", 12L, reason.trim())
                        reopenTarget = null
                    }
                ) { Text("Reopen Period") }
            },
            dismissButton = { TextButton(onClick = { reopenTarget = null }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(periods, key = { it.id }) { p ->
            val locked = p.workflowStatus == "LOCKED"
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (locked) misColors.positive else misColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(p.periodLabel, style = MaterialTheme.typography.titleLarge)
                            Text("FC: ${p.controllerReviewer} · CFO: ${p.cfoApprover}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        RagStatusBadge(if (locked) RagStatus.GREEN else RagStatus.AMBER, p.workflowStatus)
                    }
                    LinearProgressIndicator(
                        progress = { (p.completedSteps.toFloat() / p.totalSteps.coerceAtLeast(1L)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Checklist: ${p.completedSteps} / ${p.totalSteps} controls completed", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Audit Log: ${p.auditNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!locked) {
                            Button(
                                onClick = {
                                    val nextStatus = when (p.workflowStatus) {
                                        "DRAFT", "RETURNED" -> "SUBMITTED"
                                        "SUBMITTED", "UNDER_REVIEW" -> "APPROVED"
                                        else -> "LOCKED"
                                    }
                                    val nextSteps = when (nextStatus) {
                                        "SUBMITTED" -> 12L
                                        "APPROVED" -> 15L
                                        else -> 17L
                                    }
                                    onUpdateClosingWorkflow(p, nextStatus, nextSteps, "Workflow advanced to $nextStatus via executive sign-off.")
                                }
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                                Text(
                                    when (p.workflowStatus) {
                                        "DRAFT", "RETURNED" -> "Submit for Review"
                                        "SUBMITTED", "UNDER_REVIEW" -> "CFO Approve"
                                        else -> "Publish & Lock"
                                    }
                                )
                            }
                        } else {
                            OutlinedButton(onClick = { reopenTarget = p }) {
                                Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                                Text("Controlled Reopen")
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, misColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Standard 17-Step Monthly MIS Close Sequence", style = MaterialTheme.typography.titleMedium)
                    val activeDone = periods.firstOrNull()?.completedSteps?.toInt() ?: 13
                    SampleOmanPortfolio.closingChecklistSteps.forEachIndexed { idx, step ->
                        val done = idx < activeDone
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (done) misColors.positive else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            )
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (done) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

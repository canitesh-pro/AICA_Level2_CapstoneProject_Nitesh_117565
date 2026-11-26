package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.Locale
import com.example.data.engine.MisCalculationEngine
import com.example.data.model.CurrencyCode
import com.example.data.model.DisplayScale
import com.example.data.model.GlMapping
import com.example.data.model.MisProject
import com.example.data.model.RagStatus
import com.example.data.model.TbUpload
import com.example.data.model.TbValidationReport
import com.example.data.model.UiState
import com.example.data.model.WorkspaceSettings
import com.example.data.seed.SampleOmanPortfolio
import com.example.ui.components.RagStatusBadge
import com.example.ui.components.RollingCashChart
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMisColors
import java.io.BufferedReader
import java.io.InputStreamReader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialsHubScreen(
    initialSubTab: Int = 0,
    settings: WorkspaceSettings,
    projects: List<MisProject>,
    summary: MisCalculationEngine.ConsolidatedSummary,
    glMappingsState: UiState<List<GlMapping>>,
    tbUploadsState: UiState<List<TbUpload>>,
    lastTbValidation: TbValidationReport?,
    onUploadTrialBalance: (fileName: String, content: String, entityCode: String) -> Unit,
    onApproveGlMapping: (GlMapping, String, String) -> Unit,
    onUpdateLiveProjectMetrics: (String, Map<String, Any>) -> Unit
) {
    val context = LocalContext.current
    val misColors = LocalMisColors.current
    val currency = CurrencyCode.safeValueOf(settings.currencyCode)
    val scale = DisplayScale.safeValueOf(settings.displayScale)
    val confidential = settings.confidentialMode

    var selectedTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    val tabs = listOf("Statements", "Treasury & Debt", "Data Centre", "Oman Tax")
    var pendingExportContent by remember { mutableStateOf(SampleOmanPortfolio.SAMPLE_CONSOLIDATED_TB_CSV) }

    // Document Picker (zero storage permission SAF) for Trial Balance or Project Schedule CSV
    val csvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "Uploaded_Data.csv"
            val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream)).readText()
            }.orEmpty()
            if (text.isNotBlank()) {
                onUploadTrialBalance(fileName, text, "GRP-CONS")
            }
        }
    }

    // SAF CreateDocument for downloading editable sample CSV files onto the device
    val templateExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(pendingExportContent.toByteArray(Charsets.UTF_8))
            }
        }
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
                    modifier = Modifier.testTag("financials_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> StatementsTab(summary, currency, scale, confidential)
            1 -> TreasuryAndDebtTab(summary, currency, scale, confidential, settings.minLiquidityThresholdM)
            2 -> DataCentreTab(
                projects = projects,
                glMappingsState = glMappingsState,
                tbUploadsState = tbUploadsState,
                lastValidation = lastTbValidation,
                onPickCsv = { csvPickerLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain")) },
                onApplyCsvPayload = onUploadTrialBalance,
                onDownloadSampleFile = { fileName, content ->
                    pendingExportContent = content
                    templateExportLauncher.launch(fileName)
                },
                onApproveMapping = onApproveGlMapping,
                onUpdateLiveProjectMetrics = onUpdateLiveProjectMetrics
            )
            3 -> OmanTaxTab(currency, scale, confidential)
        }
    }
}

@Composable
private fun StatementsTab(
    summary: MisCalculationEngine.ConsolidatedSummary,
    currency: CurrencyCode,
    scale: DisplayScale,
    confidential: Boolean
) {
    val misColors = LocalMisColors.current
    var stmtFilter by remember { mutableStateOf("PL") }
    val allLines = remember(summary) { MisCalculationEngine.generateFinancialStatements(summary) }
    val filtered = allLines.filter { it.statementType == stmtFilter }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("PL" to "Profit & Loss", "BS" to "Balance Sheet", "CF" to "Cash Flow").forEach { (code, label) ->
                    FilterChip(
                        selected = stmtFilter == code,
                        onClick = { stmtFilter = code },
                        label = { Text(label) }
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, misColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Account Line", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1.7f))
                        Text("Month", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(0.9f))
                        Text("Budget", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(0.9f))
                        Text("YTD", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(0.9f))
                    }
                    HorizontalDivider()
                    filtered.forEach { line ->
                        val rowBg = if (line.isSubtotal) misColors.surfaceElevated.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface
                        Surface(color = rowBg, modifier = Modifier.fillMaxWidth()) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1.7f)) {
                                        Text(
                                            text = line.label,
                                            style = if (line.isSubtotal) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall,
                                            fontWeight = if (line.isSubtotal) FontWeight.Bold else FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(line.lineCode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = MisCalculationEngine.formatAmountFromMillions(line.currentMonthOmrM, currency, scale, confidential, false),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                    Text(
                                        text = MisCalculationEngine.formatAmountFromMillions(line.budgetMonthOmrM, currency, scale, confidential, false),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                    Text(
                                        text = MisCalculationEngine.formatAmountFromMillions(line.ytdActualOmrM, currency, scale, confidential, false),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                }
                                HorizontalDivider(color = misColors.cardBorder.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = misColors.surfaceElevated.copy(alpha = 0.55f)),
                border = BorderStroke(1.dp, misColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("IFRS 15 & IAS 2 / 23 Reconciliation Note", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "Contracted Sales (${MisCalculationEngine.formatAmountFromMillions(summary.contractedSalesOmrM, currency, scale, confidential)}) differ from YTD IFRS 15 Revenue because revenue is recognized on eligible cost-to-cost POC only after performance obligation assessment, while excess collections remain in Contract Liabilities (GL 2100).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TreasuryAndDebtTab(
    summary: MisCalculationEngine.ConsolidatedSummary,
    currency: CurrencyCode,
    scale: DisplayScale,
    confidential: Boolean,
    minLiquidityM: Double
) {
    val misColors = LocalMisColors.current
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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Liquidity & Cash Segregation", style = MaterialTheme.typography.titleLarge)
                        RagStatusBadge(if (summary.availableCashOmrM >= minLiquidityM) RagStatus.GREEN else RagStatus.RED)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TreasuryMetric("Unrestricted Cash", MisCalculationEngine.formatAmountFromMillions(summary.availableCashOmrM, currency, scale, confidential))
                        TreasuryMetric("Restricted Escrow", MisCalculationEngine.formatAmountFromMillions(summary.restrictedEscrowOmrM, currency, scale, confidential))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TreasuryMetric("Total Debt Drawn", MisCalculationEngine.formatAmountFromMillions(summary.totalDebtOmrM, currency, scale, confidential))
                        TreasuryMetric("Net Debt", MisCalculationEngine.formatAmountFromMillions(summary.netDebtOmrM, currency, scale, confidential))
                    }
                    Text(
                        "Min. Liquidity Covenant Floor: ${MisCalculationEngine.formatAmountFromMillions(minLiquidityM, currency, scale, confidential)} · Headroom positive",
                        style = MaterialTheme.typography.labelMedium,
                        color = misColors.positive
                    )
                }
            }
        }

        item {
            RollingCashChart(
                items = SampleOmanPortfolio.rolling13WeekCashM,
                currency = currency,
                confidentialMode = confidential
            )
        }

        item {
            Text("Bank Facilities & Covenant Monitoring", style = MaterialTheme.typography.titleLarge)
        }

        items(SampleOmanPortfolio.loanFacilities) { loan ->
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
                            Text(loan.facilityName, style = MaterialTheme.typography.titleMedium)
                            Text("${loan.lenderName} · Mat. ${loan.maturity} · ${loan.ratePct}% p.a.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        RagStatusBadge(loan.status, "DSCR ${loan.dscr}x")
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "Drawn: ${MisCalculationEngine.formatAmountFromMillions(loan.drawnOmrM, currency, scale, confidential)} / ${MisCalculationEngine.formatAmountFromMillions(loan.limitOmrM, currency, scale, confidential)}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            "LTV ${loan.ltvPct}% · Min DSCR ${loan.covenantLimitDscr}x",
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
private fun TreasuryMetric(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DataCentreTab(
    projects: List<MisProject>,
    glMappingsState: UiState<List<GlMapping>>,
    tbUploadsState: UiState<List<TbUpload>>,
    lastValidation: TbValidationReport?,
    onPickCsv: () -> Unit,
    onApplyCsvPayload: (fileName: String, content: String, entityCode: String) -> Unit,
    onDownloadSampleFile: (fileName: String, content: String) -> Unit,
    onApproveMapping: (GlMapping, String, String) -> Unit,
    onUpdateLiveProjectMetrics: (String, Map<String, Any>) -> Unit
) {
    val misColors = LocalMisColors.current
    val mappings = (glMappingsState as? UiState.Success)?.data.orEmpty()
    val uploads = (tbUploadsState as? UiState.Success)?.data.orEmpty()
    var editingMapping by remember { mutableStateOf<GlMapping?>(null) }

    if (editingMapping != null) {
        GlMappingEditorDialog(
            mapping = editingMapping!!,
            onSave = { section, prj ->
                onApproveMapping(editingMapping!!, section, prj)
                editingMapping = null
            },
            onDismiss = { editingMapping = null }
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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("CSV Data Upload & Real-Time Sync", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Import either a Trial Balance CSV (Dr/Cr) or a Project Schedule CSV. Changes immediately update all KPIs, Financial Statements, Cash Flow, and Margins.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onPickCsv,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("upload_tb_csv_button")
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Import CSV File")
                        }
                        OutlinedButton(
                            onClick = {
                                onDownloadSampleFile(
                                    "sample_project_schedule_dec2026.csv",
                                    SampleOmanPortfolio.SAMPLE_PROJECT_SCHEDULE_CSV
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Save Schedule CSV")
                        }
                    }

                    Text("Download Editable Sample Files to Device:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDownloadSampleFile(
                                    "sample_trial_balance_consolidated_nov2026.csv",
                                    SampleOmanPortfolio.SAMPLE_CONSOLIDATED_TB_CSV
                                )
                            }
                        ) {
                            Text("Save Nov TB CSV")
                        }
                        OutlinedButton(
                            onClick = {
                                onDownloadSampleFile(
                                    "sample_trial_balance_growth_dec2026.csv",
                                    SampleOmanPortfolio.SAMPLE_GROWTH_DEC_TB_CSV
                                )
                            }
                        ) {
                            Text("Save Dec Growth TB CSV")
                        }
                    }

                    Text("Instant 1-Tap Scenario Sync:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onApplyCsvPayload(
                                    "sample_trial_balance_consolidated_nov2026.csv",
                                    SampleOmanPortfolio.SAMPLE_CONSOLIDATED_TB_CSV,
                                    "GRP-CONS"
                                )
                            },
                            modifier = Modifier.testTag("apply_nov_tb_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Rule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Apply Nov TB")
                        }
                        OutlinedButton(
                            onClick = {
                                onApplyCsvPayload(
                                    "sample_trial_balance_growth_dec2026.csv",
                                    SampleOmanPortfolio.SAMPLE_GROWTH_DEC_TB_CSV,
                                    "GRP-CONS"
                                )
                            },
                            modifier = Modifier.testTag("apply_dec_tb_button")
                        ) {
                            Text("Apply Dec Growth TB")
                        }
                        OutlinedButton(
                            onClick = {
                                onApplyCsvPayload(
                                    "sample_project_schedule_dec2026.csv",
                                    SampleOmanPortfolio.SAMPLE_PROJECT_SCHEDULE_CSV,
                                    "GRP-CONS"
                                )
                            },
                            modifier = Modifier.testTag("apply_dec_schedule_button")
                        ) {
                            Text("Apply Dec Schedule")
                        }
                    }
                }
            }
        }

        if (projects.isNotEmpty()) {
            item {
                LiveProjectDataEditorCard(
                    projects = projects,
                    onApplyUpdate = onUpdateLiveProjectMetrics
                )
            }
        }

        if (lastValidation != null) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = misColors.surfaceElevated),
                    border = BorderStroke(1.dp, if (lastValidation.balanced) misColors.positive else misColors.negative),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Validation Report: ${lastValidation.fileName}", style = MaterialTheme.typography.titleMedium)
                            RagStatusBadge(if (lastValidation.balanced && lastValidation.unmappedGlCodes.isEmpty()) RagStatus.GREEN else RagStatus.AMBER)
                        }
                        Text(
                            "Rows: ${lastValidation.rowCount} · Total Dr: OMR ${String.format("%,.3f", lastValidation.totalDebitOmr)} · Total Cr: OMR ${String.format("%,.3f", lastValidation.totalCreditOmr)}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            "Out-of-balance Diff: OMR ${String.format("%.3f", lastValidation.differenceOmr)} · Unmapped GLs: ${lastValidation.unmappedGlCodes.size} · Missing Project Codes: ${lastValidation.missingProjectCodeRows}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Text("Recent Trial Balance Batches (${uploads.size})", style = MaterialTheme.typography.titleLarge)
        }

        items(uploads, key = { it.id }) { up ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, misColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(up.fileName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        RagStatusBadge(if (up.balanced && up.unmappedCount == 0L) RagStatus.GREEN else RagStatus.AMBER, up.status)
                    }
                    Text(
                        "${up.reportingPeriod} · ${up.entityCode} · ${up.rowCount} lines",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(up.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Text("Permanent GL Mapping Engine (${mappings.size})", style = MaterialTheme.typography.titleLarge)
        }

        items(mappings, key = { it.id }) { m ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, misColors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { editingMapping = m }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${m.glCode} · ${m.accountName}", style = MaterialTheme.typography.titleMedium)
                        Text("${m.statementSection} · ${m.projectCode} · v${m.mappingVersion}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    RagStatusBadge(if (m.approved) RagStatus.GREEN else RagStatus.AMBER, if (m.approved) "Approved" else "Pending")
                }
            }
        }
    }
}

@Composable
private fun GlMappingEditorDialog(
    mapping: GlMapping,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sections = listOf(
        "PL_REVENUE", "PL_COS", "PL_OPEX", "PL_FINANCE",
        "BS_CASH_UNRESTRICTED", "BS_CASH_RESTRICTED", "BS_RECEIVABLE",
        "BS_INVENTORY_WIP", "BS_DEBT", "BS_ADVANCE", "BS_EQUITY"
    )
    var selectedSection by remember { mutableStateOf(mapping.statementSection) }
    var projectCode by remember { mutableStateOf(mapping.projectCode) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Map GL ${mapping.glCode}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(mapping.accountName, style = MaterialTheme.typography.bodyMedium)
                Text("Select IFRS Statement Section:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sections.forEach { sec ->
                        FilterChip(
                            selected = selectedSection == sec,
                            onClick = { selectedSection = sec },
                            label = { Text(sec, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = projectCode,
                    onValueChange = { projectCode = it },
                    label = { Text("Project Allocation Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selectedSection, projectCode.ifBlank { "CONSOL" }) }) {
                Text("Approve Mapping")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun OmanTaxTab(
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
            Text("Oman & GCC Tax Compliance Summary", style = MaterialTheme.typography.titleLarge)
            Text(
                "Management tax visibility reconciled to Trial Balance (not an official statutory filing return).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(SampleOmanPortfolio.taxItems) { item ->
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
                        Text(item.taxType, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        RagStatusBadge(item.status, item.period)
                    }
                    Text(
                        "Base: ${MisCalculationEngine.formatAmountFromMillions(item.taxableBaseOmrM, currency, scale, confidential)} · Tax: ${MisCalculationEngine.formatAmountFromMillions(item.taxAmountOmrM, currency, scale, confidential)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(item.treatmentNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Filing Due: ${item.dueDate}", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun LiveProjectDataEditorCard(
    projects: List<MisProject>,
    onApplyUpdate: (String, Map<String, Any>) -> Unit
) {
    val misColors = LocalMisColors.current
    val activeProjects = remember(projects) {
        projects.filter { it.projectStatus == "ACTIVE" }.ifEmpty { projects }
    }
    var selectedProjectId by remember(activeProjects) {
        mutableStateOf(activeProjects.firstOrNull()?.id.orEmpty())
    }
    val selected = activeProjects.firstOrNull { it.id == selectedProjectId } ?: activeProjects.firstOrNull()

    var salesText by remember(selected?.id, selected?.contractedSalesOmr) {
        mutableStateOf(selected?.let { String.format(Locale.US, "%.3f", it.contractedSalesOmr) }.orEmpty())
    }
    var collectionsText by remember(selected?.id, selected?.collectionsOmr) {
        mutableStateOf(selected?.let { String.format(Locale.US, "%.3f", it.collectionsOmr) }.orEmpty())
    }
    var actualCostText by remember(selected?.id, selected?.actualIncurredCostOmr) {
        mutableStateOf(selected?.let { String.format(Locale.US, "%.3f", it.actualIncurredCostOmr) }.orEmpty())
    }
    var etcText by remember(selected?.id, selected?.estimatedCostToCompleteOmr) {
        mutableStateOf(selected?.let { String.format(Locale.US, "%.3f", it.estimatedCostToCompleteOmr) }.orEmpty())
    }
    var progressText by remember(selected?.id, selected?.physicalProgressPct) {
        mutableStateOf(selected?.let { String.format(Locale.US, "%.1f", it.physicalProgressPct) }.orEmpty())
    }
    var soldUnitsText by remember(selected?.id, selected?.soldUnits) {
        mutableStateOf(selected?.soldUnits?.toString().orEmpty())
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_project_editor_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Live Project Data Editor (Real-Time MIS Sync)", style = MaterialTheme.typography.titleLarge)
            Text(
                "Edit any figure below or tap a quick adjustment to see Dashboard KPIs, Cash Flow, P&L, Balance Sheet, and Margins recalculate immediately.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                activeProjects.forEach { p ->
                    FilterChip(
                        selected = selected?.id == p.id,
                        onClick = { selectedProjectId = p.id },
                        label = { Text("${p.code} (${p.name})") }
                    )
                }
            }

            if (selected != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = salesText,
                        onValueChange = { salesText = it },
                        label = { Text("Sales (M)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = collectionsText,
                        onValueChange = { collectionsText = it },
                        label = { Text("Collections (M)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = actualCostText,
                        onValueChange = { actualCostText = it },
                        label = { Text("Actual Cost (M)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = etcText,
                        onValueChange = { etcText = it },
                        label = { Text("Cost to Comp. (M)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = progressText,
                        onValueChange = { progressText = it },
                        label = { Text("Physical %") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = soldUnitsText,
                        onValueChange = { soldUnitsText = it },
                        label = { Text("Units Sold") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onApplyUpdate(
                                selected.id,
                                mapOf(
                                    "contractedSalesOmr" to (selected.contractedSalesOmr + 2.0),
                                    "collectionsOmr" to (selected.collectionsOmr + 1.5),
                                    "soldUnits" to (selected.soldUnits + 10L).coerceAtMost(selected.totalUnits),
                                    "availableUnits" to (selected.availableUnits - 10L).coerceAtLeast(0L)
                                )
                            )
                        }
                    ) {
                        Text("+2M Sales & +1.5M Cash")
                    }
                    OutlinedButton(
                        onClick = {
                            onApplyUpdate(
                                selected.id,
                                mapOf(
                                    "actualIncurredCostOmr" to (selected.actualIncurredCostOmr + 1.5),
                                    "estimatedCostToCompleteOmr" to (selected.estimatedCostToCompleteOmr + 1.0),
                                    "riskRating" to "RED"
                                )
                            )
                        }
                    ) {
                        Text("+2.5M Cost Overrun")
                    }
                }

                Button(
                    onClick = {
                        val sales = salesText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: selected.contractedSalesOmr
                        val coll = collectionsText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: selected.collectionsOmr
                        val act = actualCostText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: selected.actualIncurredCostOmr
                        val etc = etcText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: selected.estimatedCostToCompleteOmr
                        val phys = progressText.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: selected.physicalProgressPct
                        val sold = soldUnitsText.toLongOrNull()?.coerceIn(0L, selected.totalUnits) ?: selected.soldUnits
                        val avail = (selected.totalUnits - sold - selected.reservedUnits).coerceAtLeast(0L)
                        onApplyUpdate(
                            selected.id,
                            mapOf(
                                "contractedSalesOmr" to sales,
                                "collectionsOmr" to coll,
                                "actualIncurredCostOmr" to act,
                                "estimatedCostToCompleteOmr" to etc,
                                "physicalProgressPct" to phys,
                                "soldUnits" to sold,
                                "availableUnits" to avail
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apply_live_project_update_button")
                ) {
                    Text("Apply Real-Time Update to ${selected.code}")
                }
            }
        }
    }
}

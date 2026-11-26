package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.engine.MisCalculationEngine
import com.example.data.model.AppThemeMode
import com.example.data.model.CurrencyCode
import com.example.data.model.DisplayScale
import com.example.data.model.MisProject
import com.example.data.model.UserRole
import com.example.data.model.WorkspaceSettings
import com.example.data.seed.SampleOmanPortfolio
import com.example.ui.theme.CopperAccent
import com.example.ui.theme.CorpBlue
import com.example.ui.theme.CorpSurface
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GraphiteBg
import com.example.ui.theme.LocalMisColors
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MidnightCyan
import com.example.ui.theme.NavyBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAndReportsSheet(
    userEmail: String?,
    settings: WorkspaceSettings,
    projects: List<MisProject>,
    summary: MisCalculationEngine.ConsolidatedSummary,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectCurrency: (CurrencyCode) -> Unit,
    onSelectScale: (DisplayScale) -> Unit,
    onSelectPeriod: (String) -> Unit,
    onSelectRole: (UserRole) -> Unit,
    onToggleConfidential: () -> Unit,
    onResetSampleData: () -> Unit,
    onClearSampleData: () -> Unit,
    onExportStatusMessage: (String) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val misColors = LocalMisColors.current
    val currentTheme = AppThemeMode.safeValueOf(settings.themeId)
    val currentCurrency = CurrencyCode.safeValueOf(settings.currencyCode)
    val currentScale = DisplayScale.safeValueOf(settings.displayScale)
    val currentRole = UserRole.safeValueOf(settings.activeRole)
    var showClearConfirm by remember { mutableStateOf(false) }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val periodLabel = SampleOmanPortfolio.reportingPeriods
                    .firstOrNull { it.first == settings.activePeriod }?.second ?: settings.activePeriod
                val statements = MisCalculationEngine.generateFinancialStatements(summary)
                val csv = MisCalculationEngine.buildBoardMisCsvPack(
                    periodLabel = periodLabel,
                    summary = summary,
                    projects = projects,
                    statements = statements,
                    currency = currentCurrency
                )
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                }
                onExportStatusMessage("Board MIS CSV Pack saved.")
            } catch (e: Exception) {
                onExportStatusMessage("CSV export failed: ${e.localizedMessage}")
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Sample Oman Portfolio?") },
            text = {
                Text(
                    "Removes illustrative projects, GL mappings, exceptions, and closing steps from your cloud workspace so you can upload live Trial Balances in Data Centre.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearSampleData()
                        showClearConfirm = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_clear_data_button")
                ) {
                    Text("Clear Dataset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Administration & MIS Packs",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = userEmail?.takeIf { it.isNotBlank() } ?: "Authenticated Executive Workspace",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_admin_sheet")) {
                    Icon(Icons.Default.Close, contentDescription = "Close Settings")
                }
            }

            HorizontalDivider(color = misColors.cardBorder)

            // 5 Executive Themes
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Executive Theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppThemeMode.entries.forEach { mode ->
                    val (bgSwatch, accentSwatch) = when (mode) {
                        AppThemeMode.EXECUTIVE_NAVY_GOLD -> NavyBg to GoldAccent
                        AppThemeMode.CORPORATE_WHITE_BLUE -> CorpSurface to CorpBlue
                        AppThemeMode.MIDNIGHT_DARK -> MidnightBg to MidnightCyan
                        AppThemeMode.EMERALD_FINANCE -> EmeraldBg to EmeraldMint
                        AppThemeMode.GRAPHITE_COPPER -> GraphiteBg to CopperAccent
                    }
                    val selected = currentTheme == mode
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else misColors.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectTheme(mode) }
                            .testTag("theme_option_${mode.name}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(bgSwatch)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(accentSwatch)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // Currency & Scale
            Text("Reporting Currency & Scale", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CurrencyCode.entries.forEach { code ->
                    FilterChip(
                        selected = currentCurrency == code,
                        onClick = { onSelectCurrency(code) },
                        label = { Text(code.symbol) },
                        modifier = Modifier.testTag("currency_chip_${code.name}")
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DisplayScale.entries.forEach { scale ->
                    FilterChip(
                        selected = currentScale == scale,
                        onClick = { onSelectScale(scale) },
                        label = { Text(scale.label) },
                        modifier = Modifier.testTag("scale_chip_${scale.name}")
                    )
                }
            }

            // Period & Role
            Text("Reporting Period & Governance Role", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SampleOmanPortfolio.reportingPeriods.forEach { (code, label) ->
                    FilterChip(
                        selected = settings.activePeriod == code,
                        onClick = { onSelectPeriod(code) },
                        label = { Text(label) }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UserRole.entries.forEach { role ->
                    FilterChip(
                        selected = currentRole == role,
                        onClick = { onSelectRole(role) },
                        label = { Text(role.label) },
                        modifier = Modifier.testTag("role_chip_${role.name}")
                    )
                }
            }

            // Confidentiality Toggle
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, misColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Boardroom Confidentiality Mask", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Conceals monetary figures (•••) during screen sharing",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.confidentialMode,
                        onCheckedChange = { onToggleConfidential() },
                        modifier = Modifier.testTag("confidential_mode_switch")
                    )
                }
            }

            // Export & Share MIS Pack
            Text("Board MIS Pack & Sharing", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { csvExportLauncher.launch("RealEstate360_Board_MIS_${settings.activePeriod}.csv") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_csv_pack_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Export CSV Pack")
                }
                OutlinedButton(
                    onClick = {
                        val shareText = buildString {
                            appendLine("RealEstate 360 Executive Summary (${settings.activePeriod})")
                            appendLine("Active Projects: ${summary.projectCount}")
                            appendLine("Total GDV: ${MisCalculationEngine.formatAmountFromMillions(summary.totalGdvOmrM, currentCurrency, currentScale, false)}")
                            appendLine("Contracted Sales: ${MisCalculationEngine.formatAmountFromMillions(summary.contractedSalesOmrM, currentCurrency, currentScale, false)} (${MisCalculationEngine.formatPercent(summary.salesOfGdvPct)})")
                            appendLine("Unrestricted Cash: ${MisCalculationEngine.formatAmountFromMillions(summary.availableCashOmrM, currentCurrency, currentScale, false)}")
                            appendLine("Forecast Margin: ${MisCalculationEngine.formatPercent(summary.forecastMarginPct)}")
                        }
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "RealEstate 360 MIS Summary - ${settings.activePeriod}")
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Executive MIS Summary"))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_mis_summary_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Share Brief")
                }
            }

            // Workspace Data Controls
            Text("Workspace Dataset Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onResetSampleData()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reset_sample_data_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Load Sample Data")
                }
                OutlinedButton(
                    onClick = { showClearConfirm = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("clear_sample_data_button")
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Clear Sample")
                }
            }

            // Multi-Device Install & Sync Info
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, misColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Multi-Device Install & Cloud Sync",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• Android Phones, Tablets & ChromeOS: Export the APK/AAB from the AI Studio Settings menu and install it on any Android device. Sign in with the same Google account to sync all MIS data live.\n• Windows / Desktop: RealEstate 360 is a native Android app (no standalone .exe is generated). Desktop users can run the APK in an Android environment/ChromeOS or open exported Board MIS CSV packs in Excel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            val guide = buildString {
                                appendLine("RealEstate 360 — Multi-Device Setup & Sync Guide")
                                appendLine("1. Android Devices (Phone / Tablet / ChromeOS):")
                                appendLine("   Download the RealEstate 360 APK from the AI Studio Build Settings menu -> Generate APK/AAB, install on your device, and sign in with ${userEmail ?: "your Google account"}.")
                                appendLine("2. Desktop / Excel Analysis:")
                                appendLine("   Use Export CSV Pack in Administration & MIS Packs or run the Android APK in an Android emulator / ChromeOS.")
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "RealEstate 360 Setup & Sync Guide")
                                putExtra(Intent.EXTRA_TEXT, guide)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Setup Guide"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_setup_guide_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Share Device Setup Guide")
                    }
                }
            }

            HorizontalDivider(color = misColors.cardBorder)

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("Sign Out of Google Workspace")
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

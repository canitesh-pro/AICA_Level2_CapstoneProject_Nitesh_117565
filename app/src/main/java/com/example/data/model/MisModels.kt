package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppThemeMode(val displayName: String, val subtitle: String) {
    EXECUTIVE_NAVY_GOLD("Executive Navy & Gold", "Boardroom navy with champagne gold accents"),
    CORPORATE_WHITE_BLUE("Corporate White & Blue", "Crisp institutional daylight interface"),
    MIDNIGHT_DARK("Midnight Dark", "High-contrast obsidian analytical slate"),
    EMERALD_FINANCE("Emerald Finance", "Deep treasury pine & emerald clarity"),
    GRAPHITE_COPPER("Graphite & Copper", "Architectural charcoal with burnished copper");

    companion object {
        fun safeValueOf(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name == raw } ?: EXECUTIVE_NAVY_GOLD
    }
}

enum class CurrencyCode(val symbol: String, val decimals: Int, val rateFromOmr: Double) {
    OMR("OMR", 3, 1.0),
    AED("AED", 2, 9.540),
    SAR("SAR", 2, 9.740),
    USD("USD", 2, 2.597);

    companion object {
        fun safeValueOf(raw: String?): CurrencyCode =
            entries.firstOrNull { it.name == raw } ?: OMR
    }
}

enum class DisplayScale(val label: String, val suffix: String, val divisor: Double) {
    ACTUAL("Actual", "", 1.0),
    THOUSANDS("Thousands ('000)", "K", 1_000.0),
    MILLIONS("Millions (M)", "M", 1.0); // Project stored values are already in OMR Millions for compact MIS

    companion object {
        fun safeValueOf(raw: String?): DisplayScale =
            entries.firstOrNull { it.name == raw } ?: MILLIONS
    }
}

enum class UserRole(val label: String, val canApproveMis: Boolean, val canEditData: Boolean) {
    CEO("Board / CEO", true, false),
    CFO("CFO / Controller", true, true),
    PROJECT_DIRECTOR("Project Director", false, true),
    SALES_HEAD("Sales & Collections", false, true),
    AUDITOR("Internal / External Auditor", false, false);

    companion object {
        fun safeValueOf(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: CFO
    }
}

enum class RagStatus(val label: String) {
    GREEN("Healthy"),
    AMBER("Attention"),
    RED("Critical");

    companion object {
        fun safeValueOf(raw: String?): RagStatus =
            entries.firstOrNull { it.name == raw } ?: AMBER
    }
}

@Keep
@IgnoreExtraProperties
data class WorkspaceSettings(
    @DocumentId val id: String = "settings",
    val userId: String = "",
    val themeId: String = AppThemeMode.EXECUTIVE_NAVY_GOLD.name,
    val currencyCode: String = CurrencyCode.OMR.name,
    val displayScale: String = DisplayScale.MILLIONS.name,
    val activePeriod: String = "2026-11",
    val confidentialMode: Boolean = false,
    val sampleDataLoaded: Boolean = true,
    val activeRole: String = UserRole.CFO.name,
    val minLiquidityThresholdM: Double = 6.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MisProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "",
    val name: String = "",
    val entityName: String = "",
    val propertyType: String = "MIXED_USE",
    val projectStatus: String = "ACTIVE",
    val gdvOmr: Double = 0.0,
    val contractedSalesOmr: Double = 0.0,
    val collectionsOmr: Double = 0.0,
    val overdueReceivablesOmr: Double = 0.0,
    val approvedBudgetOmr: Double = 0.0,
    val actualIncurredCostOmr: Double = 0.0,
    val committedCostOmr: Double = 0.0,
    val estimatedCostToCompleteOmr: Double = 0.0,
    val physicalProgressPct: Double = 0.0,
    val plannedProgressPct: Double = 0.0,
    val certifiedProgressPct: Double = 0.0,
    val totalUnits: Long = 0L,
    val soldUnits: Long = 0L,
    val reservedUnits: Long = 0L,
    val availableUnits: Long = 0L,
    val netSaleableAreaSqm: Double = 0.0,
    val debtDrawnOmr: Double = 0.0,
    val facilityLimitOmr: Double = 0.0,
    val dscr: Double = 1.5,
    val delayMonths: Long = 0L,
    val riskRating: String = "GREEN",
    val expectedHandover: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val forecastFinalCostOmr: Double
        get() = actualIncurredCostOmr + estimatedCostToCompleteOmr

    val forecastCostOverrunOmr: Double
        get() = forecastFinalCostOmr - approvedBudgetOmr

    val forecastCostOverrunPct: Double
        get() = if (approvedBudgetOmr > 0.0) (forecastCostOverrunOmr / approvedBudgetOmr) * 100.0 else 0.0

    val forecastProfitOmr: Double
        get() = gdvOmr - forecastFinalCostOmr

    val forecastMarginPct: Double
        get() = if (gdvOmr > 0.0) (forecastProfitOmr / gdvOmr) * 100.0 else 0.0

    val progressVariancePp: Double
        get() = physicalProgressPct - plannedProgressPct

    val financialProgressPct: Double
        get() = if (forecastFinalCostOmr > 0.0) (actualIncurredCostOmr / forecastFinalCostOmr) * 100.0 else 0.0
}

@Keep
@IgnoreExtraProperties
data class GlMapping(
    @DocumentId val id: String = "",
    val userId: String = "",
    val glCode: String = "",
    val accountName: String = "",
    val statementSection: String = "PL_OPEX",
    val projectCode: String = "CONSOL",
    val allocationRule: String = "Direct Attribution",
    val mappingVersion: Long = 1L,
    val approved: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TbUpload(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fileName: String = "",
    val reportingPeriod: String = "2026-11",
    val entityCode: String = "GRP-CONS",
    val rowCount: Long = 0L,
    val totalDebitOmr: Double = 0.0,
    val totalCreditOmr: Double = 0.0,
    val unmappedCount: Long = 0L,
    val balanced: Boolean = true,
    val status: String = "VALIDATED",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MisException(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val projectName: String = "",
    val category: String = "CONSTRUCTION",
    val severity: String = "AMBER",
    val financialImpactOmr: Double = 0.0,
    val description: String = "",
    val owner: String = "",
    val mitigationAction: String = "",
    val resolutionStatus: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClosingPeriod(
    @DocumentId val id: String = "",
    val userId: String = "",
    val periodCode: String = "2026-11",
    val periodLabel: String = "November 2026",
    val workflowStatus: String = "UNDER_REVIEW",
    val completedSteps: Long = 12L,
    val totalSteps: Long = 17L,
    val controllerReviewer: String = "Group Financial Controller",
    val cfoApprover: String = "Chief Financial Officer",
    val auditNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiCommentary(
    @DocumentId val id: String = "",
    val userId: String = "",
    val periodCode: String = "2026-11",
    val title: String = "",
    val promptText: String = "",
    val commentaryBody: String = "",
    val editedNotes: String = "",
    val approvalStatus: String = "DRAFT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// Operational & Deterministic Analytics Models

data class KpiMetric(
    val id: String,
    val title: String,
    val valueText: String,
    val subtitle: String,
    val status: RagStatus,
    val formula: String,
    val source: String,
    val definition: String,
    val drillTarget: String
)

data class MonthlyCashFlowPoint(
    val monthLabel: String,
    val inflowOmrM: Double,
    val outflowOmrM: Double,
    val forecastInflowOmrM: Double,
    val forecastOutflowOmrM: Double
)

data class FinancialStatementLine(
    val lineCode: String,
    val label: String,
    val statementType: String, // "PL", "BS", "CF"
    val currentMonthOmrM: Double,
    val priorMonthOmrM: Double,
    val budgetMonthOmrM: Double,
    val ytdActualOmrM: Double,
    val ytdBudgetOmrM: Double,
    val isSubtotal: Boolean = false,
    val isHeader: Boolean = false
) {
    val monthlyVarianceOmrM: Double get() = currentMonthOmrM - budgetMonthOmrM
    val monthlyVariancePct: Double?
        get() = if (budgetMonthOmrM != 0.0) (monthlyVarianceOmrM / kotlin.math.abs(budgetMonthOmrM)) * 100.0 else null
}

data class AgingBucket(
    val label: String,
    val amountOmrM: Double,
    val customerCount: Int,
    val riskWeight: RagStatus
)

data class CustomerReceivableItem(
    val customerName: String,
    val unitRef: String,
    val projectName: String,
    val contractedOmrK: Double,
    val collectedOmrK: Double,
    val overdueOmrK: Double,
    val overdueDays: Int,
    val riskLevel: RagStatus,
    val officer: String
)

data class UnitCell(
    val unitCode: String,
    val floorLabel: String,
    val unitType: String,
    val areaSqm: Double,
    val priceOmrK: Double,
    val status: String // SOLD, RESERVED, AVAILABLE, HANDED_OVER
)

data class ContractorContract(
    val contractRef: String,
    val contractorName: String,
    val projectName: String,
    val originalAwardOmrM: Double,
    val approvedVoOmrM: Double,
    val pendingVoOmrM: Double,
    val certifiedToDateOmrM: Double,
    val paidToDateOmrM: Double,
    val retentionHeldOmrM: Double,
    val guaranteeExpiry: String,
    val alertLevel: RagStatus
)

data class LoanFacility(
    val lenderName: String,
    val facilityName: String,
    val limitOmrM: Double,
    val drawnOmrM: Double,
    val ratePct: Double,
    val maturity: String,
    val ltvPct: Double,
    val dscr: Double,
    val covenantLimitDscr: Double,
    val status: RagStatus
)

data class TaxComplianceItem(
    val taxType: String,
    val period: String,
    val taxableBaseOmrM: Double,
    val taxAmountOmrM: Double,
    val treatmentNote: String,
    val dueDate: String,
    val status: RagStatus
)

data class ScenarioInput(
    val projectId: String = "CONSOL",
    val salesChangePct: Double = -5.0,
    val costChangePct: Double = 8.0,
    val delayMonths: Int = 3,
    val monthlyDelayCostOmrM: Double = 0.15,
    val interestRateShockBps: Int = 50
)

data class ScenarioResult(
    val projectName: String,
    val originalSalesOmrM: Double,
    val originalCostOmrM: Double,
    val originalProfitOmrM: Double,
    val originalMarginPct: Double,
    val revisedSalesOmrM: Double,
    val revisedCostOmrM: Double,
    val revisedProfitOmrM: Double,
    val revisedMarginPct: Double,
    val profitImpactOmrM: Double,
    val profitImpactPct: Double?,
    val breakEvenSalesOmrM: Double,
    val estimatedIrrPct: Double,
    val estimatedNpvOmrM: Double
)

data class TbParsedLine(
    val glCode: String,
    val description: String,
    val debitOmr: Double,
    val creditOmr: Double,
    val projectCode: String,
    val mappedSection: String?
)

data class TbValidationReport(
    val fileName: String,
    val rowCount: Int,
    val totalDebitOmr: Double,
    val totalCreditOmr: Double,
    val differenceOmr: Double,
    val balanced: Boolean,
    val unmappedGlCodes: List<String>,
    val missingProjectCodeRows: Int,
    val parsedLines: List<TbParsedLine>
)

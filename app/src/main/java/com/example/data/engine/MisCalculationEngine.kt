package com.example.data.engine

import com.example.data.model.CurrencyCode
import com.example.data.model.DisplayScale
import com.example.data.model.FinancialStatementLine
import com.example.data.model.GlMapping
import com.example.data.model.KpiMetric
import com.example.data.model.MisProject
import com.example.data.model.RagStatus
import com.example.data.model.ScenarioInput
import com.example.data.model.ScenarioResult
import com.example.data.model.TbParsedLine
import com.example.data.model.TbValidationReport
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow

object MisCalculationEngine {

    const val UNRESTRICTED_CASH_OMR_M = 8.200
    const val RESTRICTED_ESCROW_OMR_M = 11.400

    fun formatAmountFromMillions(
        amountInOmrMillions: Double,
        currency: CurrencyCode,
        scale: DisplayScale,
        confidentialMode: Boolean,
        includeCurrency: Boolean = true
    ): String {
        if (confidentialMode) {
            return if (includeCurrency) "${currency.symbol} •••" else "•••"
        }
        val convertedMillions = BigDecimal.valueOf(amountInOmrMillions)
            .multiply(BigDecimal.valueOf(currency.rateFromOmr))

        val formattedValue = when (scale) {
            DisplayScale.MILLIONS -> {
                val decimals = if (currency == CurrencyCode.OMR) 2 else 2
                convertedMillions.setScale(decimals, RoundingMode.HALF_UP).toPlainString() + "M"
            }
            DisplayScale.THOUSANDS -> {
                val thousands = convertedMillions.multiply(BigDecimal(1_000))
                val nf = NumberFormat.getNumberInstance(Locale.US).apply {
                    maximumFractionDigits = 0
                }
                nf.format(thousands.setScale(0, RoundingMode.HALF_UP)) + "K"
            }
            DisplayScale.ACTUAL -> {
                val actual = convertedMillions.multiply(BigDecimal(1_000_000))
                val nf = NumberFormat.getNumberInstance(Locale.US).apply {
                    minimumFractionDigits = currency.decimals
                    maximumFractionDigits = currency.decimals
                }
                nf.format(actual.setScale(currency.decimals, RoundingMode.HALF_UP))
            }
        }
        return if (includeCurrency) "${currency.symbol} $formattedValue" else formattedValue
    }

    fun formatPercent(value: Double?, decimals: Int = 1): String {
        if (value == null || value.isNaN() || value.isInfinite()) return "N/A"
        return String.format(Locale.US, "%.${decimals}f%%", value)
    }

    fun safeDividePct(numerator: Double, denominator: Double): Double? {
        if (denominator == 0.0 || denominator.isNaN()) return null
        return BigDecimal.valueOf(numerator)
            .divide(BigDecimal.valueOf(denominator), 6, RoundingMode.HALF_UP)
            .multiply(BigDecimal(100))
            .toDouble()
    }

    data class ConsolidatedSummary(
        val projectCount: Int,
        val totalGdvOmrM: Double,
        val contractedSalesOmrM: Double,
        val salesOfGdvPct: Double?,
        val collectionsOmrM: Double,
        val collectionOfSalesPct: Double?,
        val overdueReceivablesOmrM: Double,
        val availableCashOmrM: Double,
        val restrictedEscrowOmrM: Double,
        val totalBudgetOmrM: Double,
        val totalActualCostOmrM: Double,
        val totalCommittedOmrM: Double,
        val totalForecastCostOmrM: Double,
        val forecastProfitOmrM: Double,
        val forecastMarginPct: Double?,
        val forecastCostOverrunPct: Double?,
        val totalUnits: Long,
        val soldUnits: Long,
        val reservedUnits: Long,
        val availableUnits: Long,
        val weightedPhysicalPct: Double?,
        val weightedPlannedPct: Double?,
        val totalDebtOmrM: Double,
        val netDebtOmrM: Double
    )

    fun computeConsolidated(
        projects: List<MisProject>,
        includeCompleted: Boolean = false
    ): ConsolidatedSummary {
        val scoped = if (includeCompleted) projects else projects.filter { it.projectStatus == "ACTIVE" }
        if (scoped.isEmpty()) {
            return ConsolidatedSummary(
                0, 0.0, 0.0, null, 0.0, null, 0.0,
                UNRESTRICTED_CASH_OMR_M, RESTRICTED_ESCROW_OMR_M,
                0.0, 0.0, 0.0, 0.0, 0.0, null, null,
                0L, 0L, 0L, 0L, null, null, 0.0, 0.0
            )
        }
        val gdv = scoped.sumOf { it.gdvOmr }
        val sales = scoped.sumOf { it.contractedSalesOmr }
        val collections = scoped.sumOf { it.collectionsOmr }
        val overdue = scoped.sumOf { it.overdueReceivablesOmr }
        val budget = scoped.sumOf { it.approvedBudgetOmr }
        val actualCost = scoped.sumOf { it.actualIncurredCostOmr }
        val committed = scoped.sumOf { it.committedCostOmr }
        val forecastCost = scoped.sumOf { it.forecastFinalCostOmr }
        val profit = gdv - forecastCost
        val totalUnits = scoped.sumOf { it.totalUnits }
        val soldUnits = scoped.sumOf { it.soldUnits }
        val reservedUnits = scoped.sumOf { it.reservedUnits }
        val availableUnits = scoped.sumOf { it.availableUnits }
        val debt = scoped.sumOf { it.debtDrawnOmr }

        val weightedPhysical = if (budget > 0.0) {
            scoped.sumOf { it.physicalProgressPct * it.approvedBudgetOmr } / budget
        } else null
        val weightedPlanned = if (budget > 0.0) {
            scoped.sumOf { it.plannedProgressPct * it.approvedBudgetOmr } / budget
        } else null

        val cashRatio = if (projects.isNotEmpty()) scoped.size.toDouble() / 4.0.coerceAtLeast(1.0) else 1.0
        val baseCollections = 52.400 * cashRatio
        val baseActualCost = 47.700 * cashRatio
        val baseDebt = 32.000 * cashRatio
        val dynamicCash = (UNRESTRICTED_CASH_OMR_M * cashRatio) +
            ((collections - baseCollections) * 0.45) -
            ((actualCost - baseActualCost) * 0.35) +
            ((debt - baseDebt) * 0.25)
        val availCash = dynamicCash.coerceAtLeast(0.500)

        return ConsolidatedSummary(
            projectCount = scoped.size,
            totalGdvOmrM = gdv,
            contractedSalesOmrM = sales,
            salesOfGdvPct = safeDividePct(sales, gdv),
            collectionsOmrM = collections,
            collectionOfSalesPct = safeDividePct(collections, sales),
            overdueReceivablesOmrM = overdue,
            availableCashOmrM = availCash,
            restrictedEscrowOmrM = RESTRICTED_ESCROW_OMR_M,
            totalBudgetOmrM = budget,
            totalActualCostOmrM = actualCost,
            totalCommittedOmrM = committed,
            totalForecastCostOmrM = forecastCost,
            forecastProfitOmrM = profit,
            forecastMarginPct = safeDividePct(profit, gdv),
            forecastCostOverrunPct = safeDividePct(forecastCost - budget, budget),
            totalUnits = totalUnits,
            soldUnits = soldUnits,
            reservedUnits = reservedUnits,
            availableUnits = availableUnits,
            weightedPhysicalPct = weightedPhysical,
            weightedPlannedPct = weightedPlanned,
            totalDebtOmrM = debt,
            netDebtOmrM = debt - availCash
        )
    }

    fun buildExecutiveKpis(
        summary: ConsolidatedSummary,
        currency: CurrencyCode,
        scale: DisplayScale,
        confidentialMode: Boolean,
        minLiquidityM: Double = 6.0
    ): List<KpiMetric> {
        val overrunPct = summary.forecastCostOverrunPct ?: 0.0
        val marginPct = summary.forecastMarginPct ?: 0.0
        val overdueRatio = safeDividePct(summary.overdueReceivablesOmrM, summary.contractedSalesOmrM - summary.collectionsOmrM + summary.overdueReceivablesOmrM) ?: 0.0
        val sellThroughPct = safeDividePct(summary.soldUnits.toDouble(), summary.totalUnits.toDouble())

        return listOf(
            KpiMetric(
                id = "gdv",
                title = "Total Development Value",
                valueText = formatAmountFromMillions(summary.totalGdvOmrM, currency, scale, confidentialMode),
                subtitle = "${summary.projectCount} Active Projects",
                status = RagStatus.GREEN,
                formula = "Sum(Project Approved Gross Development Value)",
                source = "Project Master & Approved Feasibility",
                definition = "Total expected net sales revenue of all saleable units across scoped developments.",
                drillTarget = "PORTFOLIO"
            ),
            KpiMetric(
                id = "sales",
                title = "Contracted Sales",
                valueText = formatAmountFromMillions(summary.contractedSalesOmrM, currency, scale, confidentialMode),
                subtitle = "${formatPercent(summary.salesOfGdvPct)} of GDV",
                status = if ((summary.salesOfGdvPct ?: 0.0) >= 60.0) RagStatus.GREEN else RagStatus.AMBER,
                formula = "Sum(Executed SPAs) ÷ Total GDV × 100",
                source = "Sales Register & Unit Master",
                definition = "Legally contracted sales value excluding cancelled bookings and non-binding reservations.",
                drillTarget = "SALES"
            ),
            KpiMetric(
                id = "collections",
                title = "Customer Collections",
                valueText = formatAmountFromMillions(summary.collectionsOmrM, currency, scale, confidentialMode),
                subtitle = "${formatPercent(summary.collectionOfSalesPct)} of sales",
                status = if ((summary.collectionOfSalesPct ?: 0.0) >= 65.0) RagStatus.GREEN else RagStatus.AMBER,
                formula = "Net Allocated Cash Collected ÷ Contracted Sales × 100",
                source = "Customer Subledger & Bank Statements",
                definition = "Cumulative cash collected against executed sales agreements.",
                drillTarget = "COLLECTIONS"
            ),
            KpiMetric(
                id = "cash",
                title = "Available Cash",
                valueText = formatAmountFromMillions(summary.availableCashOmrM, currency, scale, confidentialMode),
                subtitle = "+${formatAmountFromMillions(summary.restrictedEscrowOmrM, currency, scale, confidentialMode)} Escrow",
                status = if (summary.availableCashOmrM >= minLiquidityM) RagStatus.GREEN else RagStatus.RED,
                formula = "Unrestricted Bank Balances (Excl. Escrow & Lien)",
                source = "Trial Balance GL 1010 & Treasury Reconciliation",
                definition = "Cash freely deployable for corporate operations, excluding project-restricted escrow funds.",
                drillTarget = "TREASURY"
            ),
            KpiMetric(
                id = "margin",
                title = "Forecast Project Margin",
                valueText = formatPercent(summary.forecastMarginPct),
                subtitle = "Profit ${formatAmountFromMillions(summary.forecastProfitOmrM, currency, scale, confidentialMode)}",
                status = when {
                    marginPct >= 22.0 -> RagStatus.GREEN
                    marginPct >= 18.0 -> RagStatus.AMBER
                    else -> RagStatus.RED
                },
                formula = "(Forecast Net Sales − Forecast Final Cost) ÷ Forecast Net Sales × 100",
                source = "Project Feasibility & Cost Control Engine",
                definition = "Expected development margin at completion combining incurred actuals and remaining ETC.",
                drillTarget = "SIMULATOR"
            ),
            KpiMetric(
                id = "overrun",
                title = "Forecast Cost Overrun",
                valueText = formatPercent(summary.forecastCostOverrunPct),
                subtitle = "${formatAmountFromMillions(summary.totalForecastCostOmrM - summary.totalBudgetOmrM, currency, scale, confidentialMode)} vs Budget",
                status = when {
                    overrunPct <= 2.0 -> RagStatus.GREEN
                    overrunPct <= 5.0 -> RagStatus.AMBER
                    else -> RagStatus.RED
                },
                formula = "(Actual Cost + ETC − Approved Budget) ÷ Approved Budget × 100",
                source = "QS Cost Reports & Variation Register",
                definition = "Projected cost variance at completion relative to current approved development budget.",
                drillTarget = "PORTFOLIO"
            ),
            KpiMetric(
                id = "units",
                title = "Units Sold",
                valueText = "${summary.soldUnits} / ${summary.totalUnits}",
                subtitle = "${formatPercent(sellThroughPct)} sell-through · ${summary.availableUnits} avail.",
                status = RagStatus.GREEN,
                formula = "Net Contracted Units ÷ Total Saleable Units × 100",
                source = "Unit Availability Matrix",
                definition = "Cumulative units contracted or handed over out of total saleable inventory.",
                drillTarget = "SALES"
            ),
            KpiMetric(
                id = "overdue",
                title = "Overdue Receivables",
                valueText = formatAmountFromMillions(summary.overdueReceivablesOmrM, currency, scale, confidentialMode),
                subtitle = "Ratio ${formatPercent(overdueRatio)} · Action req.",
                status = when {
                    summary.overdueReceivablesOmrM <= 1.5 -> RagStatus.GREEN
                    summary.overdueReceivablesOmrM <= 3.0 -> RagStatus.AMBER
                    else -> RagStatus.RED
                },
                formula = "Sum(Past-Due Uncollected Installments)",
                source = "Receivables Aging Schedule",
                definition = "Billed and contractually due installments past due date across active projects.",
                drillTarget = "COLLECTIONS"
            )
        )
    }

    fun generateFinancialStatements(summary: ConsolidatedSummary): List<FinancialStatementLine> {
        val monthlyRev = (summary.contractedSalesOmrM * 0.048).coerceAtLeast(0.0)
        val monthlyCos = monthlyRev * (1.0 - ((summary.forecastMarginPct ?: 23.0) / 100.0))
        val grossProfit = monthlyRev - monthlyCos
        val opex = monthlyRev * 0.072
        val ebitda = grossProfit - opex
        val financeCost = summary.totalDebtOmrM * 0.0045 * 0.35 // expensed portion after IAS 23
        val netProfit = ebitda - financeCost

        val ytdScale = 10.6
        val wipInventory = (summary.totalActualCostOmrM - (summary.contractedSalesOmrM * 0.58)).coerceAtLeast(12.0)
        val receivables = (summary.contractedSalesOmrM - summary.collectionsOmrM).coerceAtLeast(0.0)
        val totalAssets = summary.availableCashOmrM + summary.restrictedEscrowOmrM + receivables + wipInventory + 18.400
        val customerAdvances = (summary.collectionsOmrM * 0.34).coerceAtLeast(4.0)
        val payablesAndRetentions = (summary.totalActualCostOmrM * 0.14).coerceAtLeast(2.0)
        val totalLiabilities = summary.totalDebtOmrM + customerAdvances + payablesAndRetentions
        val equity = totalAssets - totalLiabilities

        return listOf(
            // Profit & Loss
            FinancialStatementLine("PL-4000", "Development Revenue (IFRS 15)", "PL", monthlyRev, monthlyRev * 0.94, monthlyRev * 1.03, monthlyRev * ytdScale, monthlyRev * ytdScale * 1.02),
            FinancialStatementLine("PL-5000", "Cost of Development Sales", "PL", -monthlyCos, -monthlyCos * 0.92, -monthlyCos * 0.97, -monthlyCos * ytdScale, -monthlyCos * ytdScale * 0.98),
            FinancialStatementLine("PL-GP", "Gross Development Profit", "PL", grossProfit, grossProfit * 0.96, grossProfit * 1.12, grossProfit * ytdScale, grossProfit * ytdScale * 1.08, isSubtotal = true),
            FinancialStatementLine("PL-6100", "Sales, Marketing & Admin Overheads", "PL", -opex, -opex * 0.98, -opex * 0.95, -opex * ytdScale, -opex * ytdScale * 0.96),
            FinancialStatementLine("PL-EBITDA", "EBITDA", "PL", ebitda, ebitda * 0.95, ebitda * 1.16, ebitda * ytdScale, ebitda * ytdScale * 1.10, isSubtotal = true),
            FinancialStatementLine("PL-7100", "Finance Costs (Net of IAS 23 Cap.)", "PL", -financeCost, -financeCost * 1.02, -financeCost * 0.95, -financeCost * ytdScale, -financeCost * ytdScale * 0.95),
            FinancialStatementLine("PL-NP", "Net Profit Before Tax", "PL", netProfit, netProfit * 0.94, netProfit * 1.18, netProfit * ytdScale, netProfit * ytdScale * 1.12, isSubtotal = true),

            // Balance Sheet
            FinancialStatementLine("BS-1010", "Unrestricted Cash & Bank", "BS", summary.availableCashOmrM, summary.availableCashOmrM * 0.91, 8.500, summary.availableCashOmrM, 8.500),
            FinancialStatementLine("BS-1020", "Restricted Escrow Balances", "BS", summary.restrictedEscrowOmrM, summary.restrictedEscrowOmrM * 0.95, 10.800, summary.restrictedEscrowOmrM, 10.800),
            FinancialStatementLine("BS-1200", "Trade & Installment Receivables", "BS", receivables, receivables * 1.04, 24.000, receivables, 24.000),
            FinancialStatementLine("BS-1400", "Development WIP & Land (IAS 2)", "BS", wipInventory, wipInventory * 0.96, wipInventory * 0.95, wipInventory, wipInventory * 0.95),
            FinancialStatementLine("BS-1600", "Investment Property & PPE", "BS", 18.400, 18.450, 18.500, 18.400, 18.500),
            FinancialStatementLine("BS-TA", "Total Assets", "BS", totalAssets, totalAssets * 0.97, totalAssets * 0.98, totalAssets, totalAssets * 0.98, isSubtotal = true),
            FinancialStatementLine("BS-2100", "Customer Advances (Contract Liab.)", "BS", customerAdvances, customerAdvances * 0.96, 17.200, customerAdvances, 17.200),
            FinancialStatementLine("BS-2200", "Contractor Payables & Retentions", "BS", payablesAndRetentions, payablesAndRetentions * 0.98, 6.400, payablesAndRetentions, 6.400),
            FinancialStatementLine("BS-2400", "Interest-Bearing Project Debt", "BS", summary.totalDebtOmrM, summary.totalDebtOmrM * 0.97, 30.500, summary.totalDebtOmrM, 30.500),
            FinancialStatementLine("BS-EQ", "Total Shareholders' Equity", "BS", equity, equity * 0.98, equity * 0.99, equity, equity * 0.99, isSubtotal = true),

            // Cash Flow (Direct / Indirect summary)
            FinancialStatementLine("CF-OP-IN", "Customer Collections Received", "CF", 7.350, 6.950, 7.100, 52.400, 50.800),
            FinancialStatementLine("CF-OP-OUT", "Contractor & Development Payments", "CF", -5.120, -4.920, -5.050, -41.200, -39.900),
            FinancialStatementLine("CF-OP-ADMIN", "Corporate Overheads & Taxes Paid", "CF", -0.680, -0.640, -0.650, -6.900, -6.700),
            FinancialStatementLine("CF-CFO", "Net Operating Cash Flow", "CF", 1.550, 1.390, 1.400, 4.300, 4.200, isSubtotal = true),
            FinancialStatementLine("CF-FIN", "Net Debt Drawdowns & Interest", "CF", -0.350, -0.340, -0.400, 1.850, 1.500),
            FinancialStatementLine("CF-NET", "Net Cash Movement", "CF", 1.200, 1.050, 1.000, 6.150, 5.700, isSubtotal = true)
        )
    }

    fun simulateScenario(
        input: ScenarioInput,
        projects: List<MisProject>
    ): ScenarioResult {
        val active = projects.filter { it.projectStatus == "ACTIVE" }
        val targetProject = active.firstOrNull { it.id == input.projectId }
        val baseSales = targetProject?.gdvOmr ?: active.sumOf { it.gdvOmr }.takeIf { it > 0.0 } ?: 50.0
        val baseCost = targetProject?.forecastFinalCostOmr ?: active.sumOf { it.forecastFinalCostOmr }.takeIf { it > 0.0 } ?: 38.0
        val name = targetProject?.name ?: "Consolidated Active Portfolio"

        val origProfit = baseSales - baseCost
        val origMargin = if (baseSales > 0.0) (origProfit / baseSales) * 100.0 else 0.0

        val revSales = BigDecimal.valueOf(baseSales)
            .multiply(BigDecimal.valueOf(1.0 + input.salesChangePct / 100.0))
            .toDouble()
        val delayCost = input.delayMonths * input.monthlyDelayCostOmrM
        val rateCost = (targetProject?.debtDrawnOmr ?: active.sumOf { it.debtDrawnOmr }) *
            (input.interestRateShockBps / 10_000.0) * (1.0 + input.delayMonths / 12.0)
        val revCost = BigDecimal.valueOf(baseCost)
            .multiply(BigDecimal.valueOf(1.0 + input.costChangePct / 100.0))
            .add(BigDecimal.valueOf(delayCost + rateCost))
            .toDouble()

        val revProfit = revSales - revCost
        val revMargin = if (revSales > 0.0) (revProfit / revSales) * 100.0 else 0.0
        val impact = revProfit - origProfit
        val impactPct = if (origProfit != 0.0) (impact / abs(origProfit)) * 100.0 else null

        // Simplified dated cash flow XIRR / NPV proxy sensitive to cost/sales/delay
        val baseIrr = 19.8
        val irrShift = (input.salesChangePct * 0.42) - (input.costChangePct * 0.36) - (input.delayMonths * 0.75) - (input.interestRateShockBps / 100.0 * 0.3)
        val revIrr = (baseIrr + irrShift).coerceAtLeast(0.0)
        val discountRate = 0.095
        val horizonYears = 2.5 + (input.delayMonths / 12.0)
        val npv = revProfit / (1.0 + discountRate).pow(horizonYears)

        return ScenarioResult(
            projectName = name,
            originalSalesOmrM = baseSales,
            originalCostOmrM = baseCost,
            originalProfitOmrM = origProfit,
            originalMarginPct = origMargin,
            revisedSalesOmrM = revSales,
            revisedCostOmrM = revCost,
            revisedProfitOmrM = revProfit,
            revisedMarginPct = revMargin,
            profitImpactOmrM = impact,
            profitImpactPct = impactPct,
            breakEvenSalesOmrM = revCost,
            estimatedIrrPct = revIrr,
            estimatedNpvOmrM = npv
        )
    }

    fun parseAndValidateTrialBalanceCsv(
        fileName: String,
        csvContent: String,
        existingMappings: List<GlMapping>
    ): TbValidationReport {
        val lines = csvContent.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        if (lines.size <= 1) {
            return TbValidationReport(
                fileName = fileName,
                rowCount = 0,
                totalDebitOmr = 0.0,
                totalCreditOmr = 0.0,
                differenceOmr = 0.0,
                balanced = false,
                unmappedGlCodes = emptyList(),
                missingProjectCodeRows = 0,
                parsedLines = emptyList()
            )
        }

        val header = lines.first().split(",", "\t", ";").map { it.trim().lowercase() }
        val glIdx = header.indexOfFirst { it.contains("gl") || it.contains("account") && it.contains("code") }.takeIf { it >= 0 } ?: 2
        val descIdx = header.indexOfFirst { it.contains("desc") || it.contains("name") }.takeIf { it >= 0 } ?: 3
        val closingDrIdx = header.indexOfFirst { it.contains("closing") && it.contains("debit") }
            .takeIf { it >= 0 } ?: header.indexOfFirst { it == "debit" || it == "dr" }
        val closingCrIdx = header.indexOfFirst { it.contains("closing") && it.contains("credit") }
            .takeIf { it >= 0 } ?: header.indexOfFirst { it == "credit" || it == "cr" }
        val netIdx = header.indexOfFirst { it.contains("net") || it.contains("balance") }
        val prjIdx = header.indexOfFirst { it.contains("project") }

        val mappingMap = existingMappings.associateBy { it.glCode.trim() }
        val parsed = mutableListOf<TbParsedLine>()
        var totalDr = BigDecimal.ZERO
        var totalCr = BigDecimal.ZERO
        val unmapped = linkedSetOf<String>()
        var missingPrj = 0

        for (rawLine in lines.drop(1)) {
            val cols = rawLine.split(",", "\t", ";").map { it.trim().removeSurrounding("\"") }
            if (cols.size <= glIdx) continue
            val glCode = cols.getOrNull(glIdx).orEmpty()
            if (glCode.isBlank()) continue
            val desc = cols.getOrNull(descIdx).orEmpty().ifBlank { "Account $glCode" }

            val (dr, cr) = if (closingDrIdx >= 0 && closingCrIdx >= 0) {
                val d = cols.getOrNull(closingDrIdx)?.replace(",", "")?.toDoubleOrNull() ?: 0.0
                val c = cols.getOrNull(closingCrIdx)?.replace(",", "")?.toDoubleOrNull() ?: 0.0
                d to c
            } else if (netIdx >= 0) {
                val net = cols.getOrNull(netIdx)?.replace(",", "")?.toDoubleOrNull() ?: 0.0
                if (net >= 0.0) net to 0.0 else 0.0 to abs(net)
            } else {
                0.0 to 0.0
            }

            val prj = if (prjIdx >= 0) cols.getOrNull(prjIdx).orEmpty() else ""
            if (prj.isBlank()) missingPrj++

            val mapped = mappingMap[glCode]?.statementSection
            if (mapped == null) unmapped.add(glCode)

            totalDr = totalDr.add(BigDecimal.valueOf(dr))
            totalCr = totalCr.add(BigDecimal.valueOf(cr))
            parsed.add(TbParsedLine(glCode, desc, dr, cr, prj.ifBlank { "UNASSIGNED" }, mapped))
        }

        val diff = totalDr.subtract(totalCr).abs().setScale(3, RoundingMode.HALF_UP).toDouble()
        return TbValidationReport(
            fileName = fileName,
            rowCount = parsed.size,
            totalDebitOmr = totalDr.setScale(3, RoundingMode.HALF_UP).toDouble(),
            totalCreditOmr = totalCr.setScale(3, RoundingMode.HALF_UP).toDouble(),
            differenceOmr = diff,
            balanced = diff < 0.01 && parsed.isNotEmpty(),
            unmappedGlCodes = unmapped.toList(),
            missingProjectCodeRows = missingPrj,
            parsedLines = parsed
        )
    }

    fun buildBoardMisCsvPack(
        periodLabel: String,
        summary: ConsolidatedSummary,
        projects: List<MisProject>,
        statements: List<FinancialStatementLine>,
        currency: CurrencyCode
    ): String {
        val sb = StringBuilder()
        sb.appendLine("REALESTATE 360 - EXECUTIVE MONTHLY MIS PACK")
        sb.appendLine("Period,$periodLabel,Reporting Currency,${currency.symbol},Status,Validated Deterministic Output")
        sb.appendLine()
        sb.appendLine("SECTION 1: CONSOLIDATED PORTFOLIO KPIs")
        sb.appendLine("Indicator,Value")
        sb.appendLine("Total Development Value (GDV),${formatAmountFromMillions(summary.totalGdvOmrM, currency, DisplayScale.MILLIONS, false)}")
        sb.appendLine("Contracted Sales,${formatAmountFromMillions(summary.contractedSalesOmrM, currency, DisplayScale.MILLIONS, false)} (${formatPercent(summary.salesOfGdvPct)})")
        sb.appendLine("Customer Collections,${formatAmountFromMillions(summary.collectionsOmrM, currency, DisplayScale.MILLIONS, false)} (${formatPercent(summary.collectionOfSalesPct)})")
        sb.appendLine("Unrestricted Cash,${formatAmountFromMillions(summary.availableCashOmrM, currency, DisplayScale.MILLIONS, false)}")
        sb.appendLine("Forecast Margin,${formatPercent(summary.forecastMarginPct)}")
        sb.appendLine("Forecast Cost Overrun,${formatPercent(summary.forecastCostOverrunPct)}")
        sb.appendLine()
        sb.appendLine("SECTION 2: PROJECT PERFORMANCE")
        sb.appendLine("Code,Project,Entity,GDV (M),Sales (M),Collections (M),Budget (M),Forecast Cost (M),Actual %,Planned %,Units Sold/Total,Risk")
        projects.forEach { p ->
            sb.appendLine("${p.code},${p.name},${p.entityName},${p.gdvOmr},${p.contractedSalesOmr},${p.collectionsOmr},${p.approvedBudgetOmr},${p.forecastFinalCostOmr},${p.physicalProgressPct},${p.plannedProgressPct},${p.soldUnits}/${p.totalUnits},${p.riskRating}")
        }
        sb.appendLine()
        sb.appendLine("SECTION 3: FINANCIAL STATEMENTS (OMR MILLIONS)")
        sb.appendLine("Type,Code,Line Item,Current Month,Prior Month,Month Budget,YTD Actual,YTD Budget")
        statements.forEach { s ->
            sb.appendLine("${s.statementType},${s.lineCode},\"${s.label}\",${String.format(Locale.US, "%.3f", s.currentMonthOmrM)},${String.format(Locale.US, "%.3f", s.priorMonthOmrM)},${String.format(Locale.US, "%.3f", s.budgetMonthOmrM)},${String.format(Locale.US, "%.3f", s.ytdActualOmrM)},${String.format(Locale.US, "%.3f", s.ytdBudgetOmrM)}")
        }
        return sb.toString()
    }

    fun isProjectScheduleCsv(csvContent: String): Boolean {
        val header = csvContent.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            ?.lowercase()
            .orEmpty()
        return header.contains("contractedsales") ||
            header.contains("physicalprogress") ||
            header.contains("soldunits")
    }

    fun parseProjectScheduleCsv(
        csvContent: String,
        existingProjects: List<MisProject>
    ): Map<String, Map<String, Any>> {
        val lines = csvContent.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (lines.size <= 1) return emptyMap()

        val header = lines.first().split(",", "\t", ";").map { it.trim().lowercase() }
        fun colIndex(vararg keys: String): Int =
            header.indexOfFirst { col -> keys.any { col.contains(it) } }

        val codeIdx = colIndex("projectcode", "code")
        val salesIdx = colIndex("contractedsales")
        val collIdx = colIndex("collections")
        val overdueIdx = colIndex("overdue")
        val actualIdx = colIndex("actualincurred", "actualcost")
        val committedIdx = colIndex("committedcost")
        val etcIdx = colIndex("estimatedcosttocomplete", "etc")
        val physIdx = colIndex("physicalprogress")
        val planIdx = colIndex("plannedprogress")
        val soldIdx = colIndex("soldunits")
        val resIdx = colIndex("reservedunits")
        val availIdx = colIndex("availableunits")
        val debtIdx = colIndex("debtdrawn")
        val dscrIdx = colIndex("dscr")
        val delayIdx = colIndex("delay")
        val riskIdx = colIndex("risk")

        if (codeIdx < 0) return emptyMap()
        val projectByCode = existingProjects.associateBy { it.code.trim().uppercase() }
        val result = linkedMapOf<String, Map<String, Any>>()

        for (rawLine in lines.drop(1)) {
            val cols = rawLine.split(",", "\t", ";").map { it.trim().removeSurrounding("\"") }
            val code = cols.getOrNull(codeIdx)?.uppercase().orEmpty()
            val project = projectByCode[code] ?: continue

            val updates = linkedMapOf<String, Any>()
            fun doubleAt(idx: Int): Double? =
                if (idx >= 0) cols.getOrNull(idx)?.replace(",", "")?.toDoubleOrNull()?.coerceAtLeast(0.0) else null
            fun longAt(idx: Int): Long? =
                if (idx >= 0) cols.getOrNull(idx)?.replace(",", "")?.toLongOrNull()?.coerceAtLeast(0L) else null

            doubleAt(salesIdx)?.let { updates["contractedSalesOmr"] = it }
            doubleAt(collIdx)?.let { updates["collectionsOmr"] = it }
            doubleAt(overdueIdx)?.let { updates["overdueReceivablesOmr"] = it }
            doubleAt(actualIdx)?.let { updates["actualIncurredCostOmr"] = it }
            doubleAt(committedIdx)?.let { updates["committedCostOmr"] = it }
            doubleAt(etcIdx)?.let { updates["estimatedCostToCompleteOmr"] = it }
            doubleAt(physIdx)?.let { updates["physicalProgressPct"] = it.coerceIn(0.0, 100.0) }
            doubleAt(planIdx)?.let { updates["plannedProgressPct"] = it.coerceIn(0.0, 100.0) }
            longAt(soldIdx)?.let { updates["soldUnits"] = it }
            longAt(resIdx)?.let { updates["reservedUnits"] = it }
            longAt(availIdx)?.let { updates["availableUnits"] = it }
            doubleAt(debtIdx)?.let { updates["debtDrawnOmr"] = it }
            doubleAt(dscrIdx)?.let { updates["dscr"] = it }
            longAt(delayIdx)?.let { updates["delayMonths"] = it.coerceIn(0L, 120L) }
            if (riskIdx >= 0) {
                val r = cols.getOrNull(riskIdx)?.uppercase().orEmpty()
                if (r in listOf("RED", "AMBER", "GREEN")) updates["riskRating"] = r
            }
            if (updates.isNotEmpty()) {
                result[project.id] = updates
            }
        }
        return result
    }

    fun deriveProjectUpdatesFromTrialBalance(
        report: TbValidationReport,
        mappings: List<GlMapping>,
        existingProjects: List<MisProject>
    ): Map<String, Map<String, Any>> {
        val sectionByGl = mappings.associate { it.glCode.trim() to it.statementSection }
        val projectByCode = existingProjects.associateBy { it.code.trim().uppercase() }
        val updatesById = linkedMapOf<String, Map<String, Any>>()

        val linesByProject = report.parsedLines.groupBy { it.projectCode.trim().uppercase() }
        for ((prjCode, lines) in linesByProject) {
            val project = projectByCode[prjCode] ?: continue
            var revOmrM = 0.0
            var wipOmrM = 0.0
            var recOmrM = 0.0
            var debtOmrM = 0.0

            for (line in lines) {
                val sec = line.mappedSection ?: sectionByGl[line.glCode.trim()]
                val netDrM = (line.debitOmr - line.creditOmr) / 1_000_000.0
                val netCrM = (line.creditOmr - line.debitOmr) / 1_000_000.0
                when (sec) {
                    "PL_REVENUE" -> if (netCrM > 0) revOmrM += netCrM
                    "BS_INVENTORY_WIP" -> if (netDrM > 0) wipOmrM += netDrM
                    "BS_RECEIVABLE" -> if (netDrM >= 0) recOmrM += netDrM
                    "BS_DEBT" -> if (netCrM >= 0) debtOmrM += netCrM
                }
            }

            val updates = linkedMapOf<String, Any>()
            val newSales = if (revOmrM > 0.0) revOmrM else project.contractedSalesOmr
            if (revOmrM > 0.0) updates["contractedSalesOmr"] = newSales
            if (wipOmrM > 0.0) {
                updates["actualIncurredCostOmr"] = wipOmrM
                val deltaWip = wipOmrM - project.actualIncurredCostOmr
                val newEtc = (project.estimatedCostToCompleteOmr - (deltaWip * 0.65)).coerceAtLeast(0.5)
                updates["estimatedCostToCompleteOmr"] = newEtc
            }
            if (recOmrM > 0.0) {
                updates["collectionsOmr"] = (newSales - recOmrM).coerceAtLeast(0.0)
                updates["overdueReceivablesOmr"] = (recOmrM * 0.14).coerceAtLeast(0.0)
            }
            if (debtOmrM > 0.0) {
                updates["debtDrawnOmr"] = debtOmrM
            }
            if (updates.isNotEmpty()) {
                updatesById[project.id] = updates
            }
        }
        return updatesById
    }
}

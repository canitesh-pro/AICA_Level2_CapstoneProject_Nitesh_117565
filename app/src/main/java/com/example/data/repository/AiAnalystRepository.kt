package com.example.data.repository

import com.example.data.engine.MisCalculationEngine
import com.example.data.model.CurrencyCode
import com.example.data.model.DisplayScale
import com.example.data.model.MisException
import com.example.data.model.MisProject
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AiAnalystRepository {

    // Lazily initialized so Firebase.ai is only evaluated upon first inference
    private val model by lazy {
        Firebase.ai.generativeModel(modelName = "gemini-3.8-flash")
    }

    fun streamAnalysis(
        userQuestion: String,
        periodLabel: String,
        summary: MisCalculationEngine.ConsolidatedSummary,
        projects: List<MisProject>,
        exceptions: List<MisException>,
        currency: CurrencyCode
    ): Flow<String> {
        val groundedPrompt = buildGroundedPrompt(
            userQuestion = userQuestion,
            periodLabel = periodLabel,
            summary = summary,
            projects = projects,
            exceptions = exceptions,
            currency = currency
        )
        return model.generateContentStream(groundedPrompt).map { chunk ->
            chunk.text.orEmpty()
        }
    }

    private fun buildGroundedPrompt(
        userQuestion: String,
        periodLabel: String,
        summary: MisCalculationEngine.ConsolidatedSummary,
        projects: List<MisProject>,
        exceptions: List<MisException>,
        currency: CurrencyCode
    ): String {
        val projectLines = projects.joinToString("\n") { p ->
            "- ${p.name} (${p.code}, ${p.entityName}, Status=${p.projectStatus}): " +
                "GDV=${MisCalculationEngine.formatAmountFromMillions(p.gdvOmr, currency, DisplayScale.MILLIONS, false)}, " +
                "Sales=${MisCalculationEngine.formatAmountFromMillions(p.contractedSalesOmr, currency, DisplayScale.MILLIONS, false)}, " +
                "Collections=${MisCalculationEngine.formatAmountFromMillions(p.collectionsOmr, currency, DisplayScale.MILLIONS, false)}, " +
                "Overdue=${MisCalculationEngine.formatAmountFromMillions(p.overdueReceivablesOmr, currency, DisplayScale.MILLIONS, false)}, " +
                "ApprovedBudget=${MisCalculationEngine.formatAmountFromMillions(p.approvedBudgetOmr, currency, DisplayScale.MILLIONS, false)}, " +
                "ForecastCost=${MisCalculationEngine.formatAmountFromMillions(p.forecastFinalCostOmr, currency, DisplayScale.MILLIONS, false)} " +
                "(Overrun=${MisCalculationEngine.formatPercent(p.forecastCostOverrunPct)}), " +
                "Physical=${p.physicalProgressPct}% vs Planned=${p.plannedProgressPct}%, " +
                "Units=${p.soldUnits}/${p.totalUnits} sold (${p.availableUnits} avail), DSCR=${p.dscr}x, Risk=${p.riskRating}"
        }

        val exceptionLines = exceptions.joinToString("\n") { e ->
            "- [${e.severity}/${e.resolutionStatus}] ${e.title} (${e.projectName}): ${e.description} | Owner: ${e.owner}"
        }

        return """
You are the AI Management Analyst for RealEstate 360 (Oman Real Estate Development MIS).
STRICT FINANCIAL CONTROL RULES:
1. Use ONLY the verified deterministic figures provided below. Do NOT invent, extrapolate, or alter any financial figures.
2. Clearly distinguish confirmed variance facts (from the verified figures) from potential operational causes requiring management verification.
3. Keep commentary concise, executive-ready (Board/CFO level), and structured with clear bullet points and recommended actions with owners.

VERIFIED PORTFOLIO SNAPSHOT ($periodLabel · Currency ${currency.symbol}):
- Active Projects: ${summary.projectCount}
- Total GDV: ${MisCalculationEngine.formatAmountFromMillions(summary.totalGdvOmrM, currency, DisplayScale.MILLIONS, false)}
- Contracted Sales: ${MisCalculationEngine.formatAmountFromMillions(summary.contractedSalesOmrM, currency, DisplayScale.MILLIONS, false)} (${MisCalculationEngine.formatPercent(summary.salesOfGdvPct)} of GDV)
- Customer Collections: ${MisCalculationEngine.formatAmountFromMillions(summary.collectionsOmrM, currency, DisplayScale.MILLIONS, false)} (${MisCalculationEngine.formatPercent(summary.collectionOfSalesPct)} of sales)
- Unrestricted Cash: ${MisCalculationEngine.formatAmountFromMillions(summary.availableCashOmrM, currency, DisplayScale.MILLIONS, false)} | Restricted Escrow: ${MisCalculationEngine.formatAmountFromMillions(summary.restrictedEscrowOmrM, currency, DisplayScale.MILLIONS, false)}
- Forecast Project Margin: ${MisCalculationEngine.formatPercent(summary.forecastMarginPct)}
- Forecast Cost Overrun: ${MisCalculationEngine.formatPercent(summary.forecastCostOverrunPct)}
- Overdue Receivables: ${MisCalculationEngine.formatAmountFromMillions(summary.overdueReceivablesOmrM, currency, DisplayScale.MILLIONS, false)}
- Portfolio Units: ${summary.soldUnits} Sold / ${summary.reservedUnits} Reserved / ${summary.availableUnits} Available (Total ${summary.totalUnits})
- Total Debt Drawn: ${MisCalculationEngine.formatAmountFromMillions(summary.totalDebtOmrM, currency, DisplayScale.MILLIONS, false)}

PROJECT BREAKDOWN:
$projectLines

ACTIVE EXCEPTIONS & RISKS:
$exceptionLines

MANAGEMENT REQUEST:
$userQuestion
        """.trimIndent()
    }
}

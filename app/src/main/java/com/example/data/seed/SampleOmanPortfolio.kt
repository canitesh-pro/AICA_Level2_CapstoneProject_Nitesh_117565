package com.example.data.seed

import com.example.data.model.AgingBucket
import com.example.data.model.ClosingPeriod
import com.example.data.model.ContractorContract
import com.example.data.model.CustomerReceivableItem
import com.example.data.model.GlMapping
import com.example.data.model.LoanFacility
import com.example.data.model.MisException
import com.example.data.model.MisProject
import com.example.data.model.MonthlyCashFlowPoint
import com.example.data.model.RagStatus
import com.example.data.model.TaxComplianceItem
import com.example.data.model.TbUpload
import com.example.data.model.UnitCell

object SampleOmanPortfolio {
    const val GROUP_NAME = "Al-Mawj Real Estate Development Group (Fictional)"

    val legalEntities = listOf(
        "All Consolidated (3 Entities)",
        "Al-Mawj Marina SPV LLC",
        "Al-Mawj Residential LLC",
        "Al-Mawj Commercial LLC"
    )

    val reportingPeriods = listOf(
        "2026-11" to "November 2026",
        "2026-10" to "October 2026",
        "2026-09" to "September 2026"
    )

    fun seedProjects(userId: String): List<Pair<String, MisProject>> = listOf(
        "prj_marina" to MisProject(
            id = "prj_marina",
            userId = userId,
            code = "PRJ-MRN",
            name = "Marina Residences",
            entityName = "Al-Mawj Marina SPV LLC",
            propertyType = "MIXED_USE",
            projectStatus = "ACTIVE",
            gdvOmr = 42.000,
            contractedSalesOmr = 31.200,
            collectionsOmr = 21.800,
            overdueReceivablesOmr = 1.450,
            approvedBudgetOmr = 31.000,
            actualIncurredCostOmr = 24.600,
            committedCostOmr = 6.100,
            estimatedCostToCompleteOmr = 8.450,
            physicalProgressPct = 75.0,
            plannedProgressPct = 80.0,
            certifiedProgressPct = 73.2,
            totalUnits = 320L,
            soldUnits = 242L,
            reservedUnits = 24L,
            availableUnits = 54L,
            netSaleableAreaSqm = 38_400.0,
            debtDrawnOmr = 12.500,
            facilityLimitOmr = 18.000,
            dscr = 1.38,
            delayMonths = 2L,
            riskRating = "RED",
            expectedHandover = "Q3 2027"
        ),
        "prj_garden" to MisProject(
            id = "prj_garden",
            userId = userId,
            code = "PRJ-GRD",
            name = "Garden Villas",
            entityName = "Al-Mawj Residential LLC",
            propertyType = "RESIDENTIAL",
            projectStatus = "ACTIVE",
            gdvOmr = 28.000,
            contractedSalesOmr = 21.600,
            collectionsOmr = 15.100,
            overdueReceivablesOmr = 0.650,
            approvedBudgetOmr = 21.000,
            actualIncurredCostOmr = 10.100,
            committedCostOmr = 7.400,
            estimatedCostToCompleteOmr = 10.500,
            physicalProgressPct = 48.0,
            plannedProgressPct = 45.0,
            certifiedProgressPct = 47.0,
            totalUnits = 180L,
            soldUnits = 138L,
            reservedUnits = 14L,
            availableUnits = 28L,
            netSaleableAreaSqm = 31_500.0,
            debtDrawnOmr = 6.200,
            facilityLimitOmr = 10.000,
            dscr = 1.82,
            delayMonths = 0L,
            riskRating = "GREEN",
            expectedHandover = "Q1 2028"
        ),
        "prj_business" to MisProject(
            id = "prj_business",
            userId = userId,
            code = "PRJ-BZH",
            name = "Business Heights",
            entityName = "Al-Mawj Commercial LLC",
            propertyType = "COMMERCIAL",
            projectStatus = "ACTIVE",
            gdvOmr = 32.000,
            contractedSalesOmr = 16.500,
            collectionsOmr = 10.400,
            overdueReceivablesOmr = 1.050,
            approvedBudgetOmr = 24.500,
            actualIncurredCostOmr = 8.900,
            committedCostOmr = 10.200,
            estimatedCostToCompleteOmr = 16.850,
            physicalProgressPct = 32.0,
            plannedProgressPct = 40.0,
            certifiedProgressPct = 30.5,
            totalUnits = 280L,
            soldUnits = 154L,
            reservedUnits = 16L,
            availableUnits = 110L,
            netSaleableAreaSqm = 29_800.0,
            debtDrawnOmr = 9.800,
            facilityLimitOmr = 14.000,
            dscr = 1.18,
            delayMonths = 4L,
            riskRating = "RED",
            expectedHandover = "Q4 2028"
        ),
        "prj_palm" to MisProject(
            id = "prj_palm",
            userId = userId,
            code = "PRJ-PLM",
            name = "Palm Waterfront",
            entityName = "Al-Mawj Marina SPV LLC",
            propertyType = "MIXED_USE",
            projectStatus = "ACTIVE",
            gdvOmr = 23.000,
            contractedSalesOmr = 9.200,
            collectionsOmr = 5.100,
            overdueReceivablesOmr = 0.450,
            approvedBudgetOmr = 17.500,
            actualIncurredCostOmr = 4.100,
            committedCostOmr = 7.900,
            estimatedCostToCompleteOmr = 14.200,
            physicalProgressPct = 20.0,
            plannedProgressPct = 22.0,
            certifiedProgressPct = 19.0,
            totalUnits = 220L,
            soldUnits = 94L,
            reservedUnits = 10L,
            availableUnits = 116L,
            netSaleableAreaSqm = 24_200.0,
            debtDrawnOmr = 3.500,
            facilityLimitOmr = 8.000,
            dscr = 1.65,
            delayMonths = 1L,
            riskRating = "AMBER",
            expectedHandover = "Q2 2029"
        ),
        "prj_khuwair" to MisProject(
            id = "prj_khuwair",
            userId = userId,
            code = "PRJ-KHW",
            name = "Al-Khuwair Plaza",
            entityName = "Al-Mawj Residential LLC",
            propertyType = "RESIDENTIAL",
            projectStatus = "COMPLETED",
            gdvOmr = 34.500,
            contractedSalesOmr = 33.800,
            collectionsOmr = 33.100,
            overdueReceivablesOmr = 0.280,
            approvedBudgetOmr = 25.400,
            actualIncurredCostOmr = 24.950,
            committedCostOmr = 0.250,
            estimatedCostToCompleteOmr = 0.200,
            physicalProgressPct = 100.0,
            plannedProgressPct = 100.0,
            certifiedProgressPct = 100.0,
            totalUnits = 500L,
            soldUnits = 490L,
            reservedUnits = 2L,
            availableUnits = 8L,
            netSaleableAreaSqm = 46_000.0,
            debtDrawnOmr = 0.000,
            facilityLimitOmr = 0.000,
            dscr = 2.45,
            delayMonths = 0L,
            riskRating = "GREEN",
            expectedHandover = "Handed Over"
        )
    )

    fun seedGlMappings(userId: String): List<Pair<String, GlMapping>> = listOf(
        "gl_1010" to GlMapping("gl_1010", userId, "1010", "Bank Muscat - Operating Unrestricted", "BS_CASH_UNRESTRICTED", "CONSOL", "Direct Entity Balance", 2L, true),
        "gl_1020" to GlMapping("gl_1020", userId, "1020", "Oman Housing Escrow Restricted Accounts", "BS_CASH_RESTRICTED", "PRJ-MRN", "Project Escrow Attribution", 1L, true),
        "gl_1200" to GlMapping("gl_1200", userId, "1200", "Trade & Installment Receivables", "BS_RECEIVABLE", "CONSOL", "Customer Subledger Link", 1L, true),
        "gl_1400" to GlMapping("gl_1400", userId, "1400", "Development Work-in-Progress (IAS 2)", "BS_INVENTORY_WIP", "CONSOL", "Direct Project Coding", 3L, true),
        "gl_2100" to GlMapping("gl_2100", userId, "2100", "Customer Advances & Contract Liabilities (IFRS 15)", "BS_ADVANCE", "CONSOL", "Unit Sales Subledger", 2L, true),
        "gl_2400" to GlMapping("gl_2400", userId, "2400", "Syndicated Construction Term Facilities", "BS_DEBT", "CONSOL", "Facility Agreement Code", 1L, true),
        "gl_3000" to GlMapping("gl_3000", userId, "3000", "Share Capital & Retained Earnings", "BS_EQUITY", "CONSOL", "Legal Entity Equity", 1L, true),
        "gl_4001" to GlMapping("gl_4001", userId, "4001", "Property Development Revenue (Over-time IFRS 15)", "PL_REVENUE", "PRJ-MRN", "Cost-to-Cost POC Driver", 2L, true),
        "gl_5001" to GlMapping("gl_5001", userId, "5001", "Recognized Cost of Sales (Land & Construction)", "PL_COS", "CONSOL", "NSA Pro-Rata Allocation", 2L, true),
        "gl_6100" to GlMapping("gl_6100", userId, "6100", "Corporate Overheads & Sales Commissions", "PL_OPEX", "CONSOL", "GDV Weighted Overhead", 1L, true),
        "gl_7100" to GlMapping("gl_7100", userId, "7100", "Borrowing Costs Expensed (Non-Qualifying)", "PL_FINANCE", "CONSOL", "IAS 23 Eligibility Split", 1L, true)
    )

    fun seedTbUploads(userId: String): List<Pair<String, TbUpload>> = listOf(
        "tb_2026_11" to TbUpload(
            id = "tb_2026_11",
            userId = userId,
            fileName = "AlMawj_Group_TB_2026_11.csv",
            reportingPeriod = "2026-11",
            entityCode = "GRP-CONS",
            rowCount = 148L,
            totalDebitOmr = 164_820_450.000,
            totalCreditOmr = 164_820_450.000,
            unmappedCount = 0L,
            balanced = true,
            status = "VALIDATED",
            notes = "All 148 GL lines balanced (Dr = Cr). Intercompany eliminations of OMR 4.250M reconciled."
        ),
        "tb_2026_10" to TbUpload(
            id = "tb_2026_10",
            userId = userId,
            fileName = "AlMawj_Group_TB_2026_10.csv",
            reportingPeriod = "2026-10",
            entityCode = "GRP-CONS",
            rowCount = 144L,
            totalDebitOmr = 158_110_200.000,
            totalCreditOmr = 158_110_200.000,
            unmappedCount = 0L,
            balanced = true,
            status = "PUBLISHED",
            notes = "Locked October 2026 statutory & MIS trial balance."
        )
    )

    fun seedExceptions(userId: String): List<Pair<String, MisException>> = listOf(
        "exc_bzh_delay" to MisException(
            id = "exc_bzh_delay",
            userId = userId,
            title = "Business Heights – construction delay",
            projectName = "Business Heights",
            category = "CONSTRUCTION",
            severity = "RED",
            financialImpactOmr = 1.850,
            description = "8 percentage points behind approved plan (32% actual vs 40% planned). Curtain-wall shipment delayed at Sohar Port.",
            owner = "VP Construction",
            mitigationAction = "Deploy second MEP shift & air-freight priority facade brackets",
            resolutionStatus = "OPEN"
        ),
        "exc_mrn_overrun" to MisException(
            id = "exc_mrn_overrun",
            userId = userId,
            title = "Marina Residences – cost overrun risk",
            projectName = "Marina Residences",
            category = "COST_OVERRUN",
            severity = "RED",
            financialImpactOmr = 2.050,
            description = "Forecast final cost (OMR 33.050M) exceeds approved budget (OMR 31.000M) by 6.6% due to marine piling VOs.",
            owner = "Commercial Director",
            mitigationAction = "Value-engineer podium finishes and ring-fence remaining contingency",
            resolutionStatus = "IN_REVIEW"
        ),
        "exc_col_overdue" to MisException(
            id = "exc_col_overdue",
            userId = userId,
            title = "Customer collection follow-up",
            projectName = "Consolidated Portfolio",
            category = "COLLECTION",
            severity = "AMBER",
            financialImpactOmr = 3.600,
            description = "OMR 3.600M overdue across active portfolio; 18 customers exceed 90 days overdue.",
            owner = "Head of Collections",
            mitigationAction = "Issue final 15-day contractual notices and restructure 4 corporate bulk buyers",
            resolutionStatus = "OPEN"
        ),
        "exc_bzh_covenant" to MisException(
            id = "exc_bzh_covenant",
            userId = userId,
            title = "Business Heights – DSCR covenant headroom tight",
            projectName = "Business Heights",
            category = "COVENANT",
            severity = "AMBER",
            financialImpactOmr = 9.800,
            description = "Current facility DSCR at 1.18x versus minimum bank covenant of 1.15x.",
            owner = "Group Treasurer",
            mitigationAction = "Accelerate Q4 corporate floor sales collection to reduce revolving tranche",
            resolutionStatus = "IN_REVIEW"
        )
    )

    fun seedClosingPeriods(userId: String): List<Pair<String, ClosingPeriod>> = listOf(
        "per_2026_11" to ClosingPeriod(
            id = "per_2026_11",
            userId = userId,
            periodCode = "2026-11",
            periodLabel = "November 2026",
            workflowStatus = "UNDER_REVIEW",
            completedSteps = 13L,
            totalSteps = 17L,
            controllerReviewer = "Fatma Al-Harthi (FC)",
            cfoApprover = "Salim Al-Lawati (CFO)",
            auditNote = "TB reconciled; awaiting CFO sign-off on Marina Residences EAC revision."
        ),
        "per_2026_10" to ClosingPeriod(
            id = "per_2026_10",
            userId = userId,
            periodCode = "2026-10",
            periodLabel = "October 2026",
            workflowStatus = "LOCKED",
            completedSteps = 17L,
            totalSteps = 17L,
            controllerReviewer = "Fatma Al-Harthi (FC)",
            cfoApprover = "Salim Al-Lawati (CFO)",
            auditNote = "Board pack v1.0 published and locked on 08 Nov 2026."
        )
    )

    val monthlyCashFlows = listOf(
        MonthlyCashFlowPoint("Jun", 4.80, 4.10, 4.60, 4.20),
        MonthlyCashFlowPoint("Jul", 5.60, 4.95, 5.20, 4.80),
        MonthlyCashFlowPoint("Aug", 5.10, 5.45, 5.50, 5.10),
        MonthlyCashFlowPoint("Sep", 6.40, 5.20, 6.00, 5.30),
        MonthlyCashFlowPoint("Oct", 6.95, 5.90, 6.50, 5.75),
        MonthlyCashFlowPoint("Nov", 7.35, 6.15, 7.10, 6.10)
    )

    val rolling13WeekCashM = listOf(
        "Wk 1-2" to 1.45,
        "Wk 3-4" to 0.90,
        "Wk 5-6" to -0.65,
        "Wk 7-8" to 1.15,
        "Wk 9-10" to 0.40,
        "Wk 11-13" to 1.85
    )

    val agingBuckets = listOf(
        AgingBucket("Not Yet Due", 22.500, 318, RagStatus.GREEN),
        AgingBucket("1–30 Days", 1.350, 42, RagStatus.GREEN),
        AgingBucket("31–60 Days", 0.890, 24, RagStatus.AMBER),
        AgingBucket("61–90 Days", 0.560, 14, RagStatus.AMBER),
        AgingBucket("91–180 Days", 0.440, 9, RagStatus.RED),
        AgingBucket("181–365 Days", 0.240, 6, RagStatus.RED),
        AgingBucket(">365 Days", 0.120, 3, RagStatus.RED)
    )

    val highRiskCustomers = listOf(
        CustomerReceivableItem("Al-Noor Commercial Holdings", "BZH-08-04", "Business Heights", 420.0, 165.0, 98.5, 195, RagStatus.RED, "K. Al-Balushi"),
        CustomerReceivableItem("Muscat Maritime Logistics", "MRN-14-02", "Marina Residences", 315.0, 180.0, 64.2, 142, RagStatus.RED, "S. Al-Riyami"),
        CustomerReceivableItem("Sohar Gulf Trading LLC", "BZH-05-01", "Business Heights", 285.0, 140.0, 52.0, 118, RagStatus.RED, "K. Al-Balushi"),
        CustomerReceivableItem("Tariq Al-Busaidi", "MRN-09-07", "Marina Residences", 188.0, 122.0, 31.4, 76, RagStatus.AMBER, "M. Al-Hinai"),
        CustomerReceivableItem("Oman Horizon Investments", "PLM-03-11", "Palm Waterfront", 240.0, 130.0, 28.0, 48, RagStatus.AMBER, "M. Al-Hinai")
    )

    val unitMatrixSample = listOf(
        UnitCell("M-1201", "F12", "3BR Penthouse", 215.0, 248.0, "SOLD"),
        UnitCell("M-1202", "F12", "3BR Penthouse", 210.0, 242.0, "SOLD"),
        UnitCell("M-1203", "F12", "2BR Marina", 142.0, 165.0, "RESERVED"),
        UnitCell("M-1204", "F12", "2BR Marina", 140.0, 162.0, "AVAILABLE"),
        UnitCell("M-1101", "F11", "2BR Marina", 142.0, 160.0, "SOLD"),
        UnitCell("M-1102", "F11", "2BR Marina", 142.0, 160.0, "SOLD"),
        UnitCell("M-1103", "F11", "1BR Suite", 88.0, 98.5, "RESERVED"),
        UnitCell("M-1104", "F11", "1BR Suite", 86.0, 96.0, "AVAILABLE"),
        UnitCell("M-1001", "F10", "2BR Marina", 140.0, 156.0, "SOLD"),
        UnitCell("M-1002", "F10", "1BR Suite", 86.0, 94.0, "SOLD"),
        UnitCell("M-1003", "F10", "1BR Suite", 88.0, 95.5, "SOLD"),
        UnitCell("M-1004", "F10", "Studio Loft", 58.0, 66.0, "AVAILABLE"),
        UnitCell("B-0801", "F08", "Grade-A Office", 310.0, 345.0, "SOLD"),
        UnitCell("B-0802", "F08", "Grade-A Office", 295.0, 328.0, "AVAILABLE"),
        UnitCell("B-0803", "F08", "Executive Suite", 185.0, 210.0, "RESERVED"),
        UnitCell("B-0804", "F08", "Executive Suite", 190.0, 215.0, "AVAILABLE")
    )

    val contractorContracts = listOf(
        ContractorContract("CON-MRN-01", "Galfar Engineering & Contracting", "Marina Residences", 22.500, 1.850, 0.420, 18.400, 16.560, 1.840, "30 Sep 2027", RagStatus.RED),
        ContractorContract("CON-GRD-02", "Al-Tasnim Enterprises LLC", "Garden Villas", 15.800, 0.310, 0.080, 7.650, 6.885, 0.765, "15 Mar 2028", RagStatus.GREEN),
        ContractorContract("CON-BZH-03", "Oman Shapoorji Construction", "Business Heights", 19.200, 0.940, 0.650, 6.100, 5.490, 0.610, "20 Jan 2027", RagStatus.AMBER),
        ContractorContract("CON-PLM-04", "Douglas OHI LLC", "Palm Waterfront", 13.400, 0.150, 0.120, 2.750, 2.475, 0.275, "30 Jun 2029", RagStatus.GREEN)
    )

    val loanFacilities = listOf(
        LoanFacility("Bank Muscat", "Marina Senior Construction Facility", 18.000, 12.500, 5.45, "Dec 2028", 54.0, 1.38, 1.25, RagStatus.GREEN),
        LoanFacility("Bank Sohar Islamic", "Business Heights Murabaha", 14.000, 9.800, 5.85, "Jun 2029", 61.5, 1.18, 1.15, RagStatus.AMBER),
        LoanFacility("National Bank of Oman", "Garden Villas Revolving Credit", 10.000, 6.200, 5.20, "Sep 2028", 41.0, 1.82, 1.25, RagStatus.GREEN),
        LoanFacility("Ahli Bank Oman", "Palm Waterfront Bridge Loan", 8.000, 3.500, 5.65, "Mar 2030", 38.0, 1.65, 1.20, RagStatus.GREEN)
    )

    val taxItems = listOf(
        TaxComplianceItem("Oman VAT (5% Commercial / Exempt Res.)", "Q4 2026", 14.820, 0.741, "Residential first-supply exempt; commercial Business Heights taxable @ 5%", "30 Jan 2027", RagStatus.GREEN),
        TaxComplianceItem("Oman Corporate Income Tax (15%)", "FY 2026 Prov.", 16.400, 2.460, "Provisional accrual reconciled to YTD IFRS 15 PBT", "31 Mar 2027", RagStatus.GREEN),
        TaxComplianceItem("Withholding Tax (Foreign Consultancy)", "Nov 2026", 0.420, 0.042, "10% WHT on overseas facade engineering fees", "14 Dec 2026", RagStatus.AMBER)
    )

    val closingChecklistSteps = listOf(
        "1. Open Reporting Period (Nov 2026)",
        "2. Upload Consolidated Trial Balance",
        "3. Validate Dr/Cr & Opening-Closing Roll",
        "4. Upload Sales, Collections & QS Progress",
        "5. Review Missing Operational Schedules",
        "6. Resolve Unmapped GL Exceptions",
        "7. Reconcile Customer & Inventory Subledgers",
        "8. Process Approved Management Adjustments",
        "9. Run Deterministic 31-KPI Engine",
        "10. Generate Preliminary MIS Statements",
        "11. Obtain Department Variance Explanations",
        "12. Review & Approve EAC / Cash Forecasts",
        "13. Complete Financial Controller Review",
        "14. Obtain Group CFO Approval",
        "15. Obtain CEO / Board Executive Sign-off",
        "16. Publish Board MIS Pack",
        "17. Lock & Archive Reporting Period"
    )

    const val SAMPLE_CSV_TEMPLATE = """CompanyCode,ReportingPeriod,GLCode,AccountDescription,OpeningDebit,OpeningCredit,PeriodDebit,PeriodCredit,ClosingDebit,ClosingCredit,ProjectCode,CostCentre,Currency
ALMAWJ-MRN,2026-11,1010,Bank Muscat Operating Unrestricted,4100000.000,0.000,2850000.000,2350000.000,4600000.000,0.000,PRJ-MRN,TREASURY,OMR
ALMAWJ-MRN,2026-11,1020,Escrow Restricted Account,8200000.000,0.000,1900000.000,1200000.000,8900000.000,0.000,PRJ-MRN,ESCROW,OMR
ALMAWJ-MRN,2026-11,1400,Development WIP Inventory IAS 2,21400000.000,0.000,3200000.000,0.000,24600000.000,0.000,PRJ-MRN,CONST,OMR
ALMAWJ-MRN,2026-11,2100,Customer Advances IFRS 15,0.000,14100000.000,0.000,1900000.000,0.000,16000000.000,PRJ-MRN,SALES,OMR
ALMAWJ-MRN,2026-11,4001,Property Development Revenue,0.000,19600000.000,0.000,2500000.000,0.000,22100000.000,PRJ-MRN,SALES,OMR
ALMAWJ-MRN,2026-11,5001,Recognized Cost of Sales,0.000,0.000,1500000.000,1500000.000,0.000,0.000,PRJ-MRN,CONST,OMR
"""

    const val SAMPLE_CONSOLIDATED_TB_CSV = """CompanyCode,ReportingPeriod,GLCode,AccountDescription,OpeningDebit,OpeningCredit,PeriodDebit,PeriodCredit,ClosingDebit,ClosingCredit,ProjectCode,CostCentre,Currency
ALMAWJ-MRN,2026-11,1010,Bank Muscat Operating Unrestricted,2900000.000,0.000,1500000.000,1100000.000,3300000.000,0.000,PRJ-MRN,TREASURY,OMR
ALMAWJ-MRN,2026-11,1020,Escrow Restricted Account,4500000.000,0.000,1100000.000,700000.000,4900000.000,0.000,PRJ-MRN,ESCROW,OMR
ALMAWJ-MRN,2026-11,1200,Customer Installment Receivables,9800000.000,0.000,1100000.000,1500000.000,9400000.000,0.000,PRJ-MRN,SALES,OMR
ALMAWJ-MRN,2026-11,1400,Development WIP Inventory IAS 2,22800000.000,0.000,1800000.000,0.000,24600000.000,0.000,PRJ-MRN,CONST,OMR
ALMAWJ-MRN,2026-11,2100,Customer Advances IFRS 15,0.000,9400000.000,0.000,1000000.000,0.000,10400000.000,PRJ-MRN,SALES,OMR
ALMAWJ-MRN,2026-11,2400,Project Term Debt Facility,0.000,12000000.000,0.000,500000.000,0.000,12500000.000,PRJ-MRN,TREASURY,OMR
ALMAWJ-MRN,2026-11,4001,Property Development Revenue,0.000,29500000.000,0.000,1700000.000,0.000,31200000.000,PRJ-MRN,SALES,OMR
ALMAWJ-MRN,2026-11,5001,Recognized Cost of Sales,10400000.000,0.000,1500000.000,0.000,11900000.000,0.000,PRJ-MRN,CONST,OMR
ALMAWJ-GRD,2026-11,1010,Bank Muscat Operating Unrestricted,2100000.000,0.000,900000.000,700000.000,2300000.000,0.000,PRJ-GRD,TREASURY,OMR
ALMAWJ-GRD,2026-11,1020,Escrow Restricted Account,2800000.000,0.000,600000.000,300000.000,3100000.000,0.000,PRJ-GRD,ESCROW,OMR
ALMAWJ-GRD,2026-11,1200,Customer Installment Receivables,6800000.000,0.000,400000.000,700000.000,6500000.000,0.000,PRJ-GRD,SALES,OMR
ALMAWJ-GRD,2026-11,1400,Development WIP Inventory IAS 2,9200000.000,0.000,900000.000,0.000,10100000.000,0.000,PRJ-GRD,CONST,OMR
ALMAWJ-GRD,2026-11,2400,Project Term Debt Facility,0.000,5900000.000,0.000,300000.000,0.000,6200000.000,PRJ-GRD,TREASURY,OMR
ALMAWJ-GRD,2026-11,4001,Property Development Revenue,0.000,20400000.000,0.000,1200000.000,0.000,21600000.000,PRJ-GRD,SALES,OMR
ALMAWJ-GRD,2026-11,5001,Recognized Cost of Sales,5400000.000,0.000,400000.000,0.000,5800000.000,0.000,PRJ-GRD,CONST,OMR
ALMAWJ-BZH,2026-11,1010,Bank Muscat Operating Unrestricted,1500000.000,0.000,500000.000,400000.000,1600000.000,0.000,PRJ-BZH,TREASURY,OMR
ALMAWJ-BZH,2026-11,1020,Escrow Restricted Account,2100000.000,0.000,300000.000,200000.000,2200000.000,0.000,PRJ-BZH,ESCROW,OMR
ALMAWJ-BZH,2026-11,1200,Customer Installment Receivables,6400000.000,0.000,200000.000,500000.000,6100000.000,0.000,PRJ-BZH,SALES,OMR
ALMAWJ-BZH,2026-11,1400,Development WIP Inventory IAS 2,8100000.000,0.000,800000.000,0.000,8900000.000,0.000,PRJ-BZH,CONST,OMR
ALMAWJ-BZH,2026-11,2400,Project Term Debt Facility,0.000,9200000.000,0.000,600000.000,0.000,9800000.000,PRJ-BZH,TREASURY,OMR
ALMAWJ-BZH,2026-11,4001,Property Development Revenue,0.000,15600000.000,0.000,900000.000,0.000,16500000.000,PRJ-BZH,SALES,OMR
ALMAWJ-BZH,2026-11,5001,Recognized Cost of Sales,6500000.000,0.000,800000.000,0.000,7300000.000,0.000,PRJ-BZH,CONST,OMR
ALMAWJ-PLM,2026-11,1010,Bank Muscat Operating Unrestricted,900000.000,0.000,300000.000,200000.000,1000000.000,0.000,PRJ-PLM,TREASURY,OMR
ALMAWJ-PLM,2026-11,1020,Escrow Restricted Account,1100000.000,0.000,200000.000,100000.000,1200000.000,0.000,PRJ-PLM,ESCROW,OMR
ALMAWJ-PLM,2026-11,1200,Customer Installment Receivables,4600000.000,0.000,300000.000,400000.000,4500000.000,0.000,PRJ-PLM,SALES,OMR
ALMAWJ-PLM,2026-11,1400,Development WIP Inventory IAS 2,3600000.000,0.000,500000.000,0.000,4100000.000,0.000,PRJ-PLM,CONST,OMR
ALMAWJ-PLM,2026-11,2400,Project Term Debt Facility,0.000,3300000.000,0.000,200000.000,0.000,3500000.000,PRJ-PLM,TREASURY,OMR
ALMAWJ-PLM,2026-11,4001,Property Development Revenue,0.000,10800000.000,0.000,400000.000,0.000,11200000.000,PRJ-PLM,SALES,OMR
ALMAWJ-PLM,2026-11,5001,Recognized Cost of Sales,3400000.000,0.000,500000.000,0.000,3900000.000,0.000,PRJ-PLM,CONST,OMR
ALMAWJ-CORP,2026-11,6100,Group Admin & Sales Overheads,2650000.000,0.000,350000.000,0.000,3000000.000,0.000,CONSOL,CORP,OMR
ALMAWJ-CORP,2026-11,7100,Net Finance Cost Expensed,780000.000,0.000,120000.000,0.000,900000.000,0.000,CONSOL,TREASURY,OMR
ALMAWJ-CORP,2026-11,3000,Share Capital & Retained Earnings,0.000,3700000.000,0.000,0.000,0.000,3700000.000,CONSOL,CORP,OMR
"""

    const val SAMPLE_GROWTH_DEC_TB_CSV = """CompanyCode,ReportingPeriod,GLCode,AccountDescription,OpeningDebit,OpeningCredit,PeriodDebit,PeriodCredit,ClosingDebit,ClosingCredit,ProjectCode,CostCentre,Currency
ALMAWJ-MRN,2026-12,1010,Bank Muscat Operating Unrestricted,3300000.000,0.000,2400000.000,1400000.000,4300000.000,0.000,PRJ-MRN,TREASURY,OMR
ALMAWJ-MRN,2026-12,1020,Escrow Restricted Account,4900000.000,0.000,1600000.000,800000.000,5700000.000,0.000,PRJ-MRN,ESCROW,OMR
ALMAWJ-MRN,2026-12,1200,Customer Installment Receivables,9400000.000,0.000,900000.000,1800000.000,8500000.000,0.000,PRJ-MRN,SALES,OMR
ALMAWJ-MRN,2026-12,1400,Development WIP Inventory IAS 2,24600000.000,0.000,1600000.000,0.000,26200000.000,0.000,PRJ-MRN,CONST,OMR
ALMAWJ-MRN,2026-12,2100,Customer Advances IFRS 15,0.000,10400000.000,0.000,1500000.000,0.000,11900000.000,PRJ-MRN,SALES,OMR
ALMAWJ-MRN,2026-12,2400,Project Term Debt Facility,0.000,12500000.000,700000.000,0.000,0.000,11800000.000,PRJ-MRN,TREASURY,OMR
ALMAWJ-MRN,2026-12,4001,Property Development Revenue,0.000,31200000.000,0.000,3100000.000,0.000,34300000.000,PRJ-MRN,SALES,OMR
ALMAWJ-MRN,2026-12,5001,Recognized Cost of Sales,11900000.000,0.000,1400000.000,0.000,13300000.000,0.000,PRJ-MRN,CONST,OMR
ALMAWJ-GRD,2026-12,1010,Bank Muscat Operating Unrestricted,2300000.000,0.000,1300000.000,700000.000,2900000.000,0.000,PRJ-GRD,TREASURY,OMR
ALMAWJ-GRD,2026-12,1020,Escrow Restricted Account,3100000.000,0.000,900000.000,400000.000,3600000.000,0.000,PRJ-GRD,ESCROW,OMR
ALMAWJ-GRD,2026-12,1200,Customer Installment Receivables,6500000.000,0.000,600000.000,1200000.000,5900000.000,0.000,PRJ-GRD,SALES,OMR
ALMAWJ-GRD,2026-12,1400,Development WIP Inventory IAS 2,10100000.000,0.000,1400000.000,0.000,11500000.000,0.000,PRJ-GRD,CONST,OMR
ALMAWJ-GRD,2026-12,2400,Project Term Debt Facility,0.000,6200000.000,400000.000,0.000,0.000,5800000.000,PRJ-GRD,TREASURY,OMR
ALMAWJ-GRD,2026-12,4001,Property Development Revenue,0.000,21600000.000,0.000,2400000.000,0.000,24000000.000,PRJ-GRD,SALES,OMR
ALMAWJ-GRD,2026-12,5001,Recognized Cost of Sales,5800000.000,0.000,1000000.000,0.000,6800000.000,0.000,PRJ-GRD,CONST,OMR
ALMAWJ-BZH,2026-12,1010,Bank Muscat Operating Unrestricted,1600000.000,0.000,900000.000,400000.000,2100000.000,0.000,PRJ-BZH,TREASURY,OMR
ALMAWJ-BZH,2026-12,1020,Escrow Restricted Account,2200000.000,0.000,700000.000,200000.000,2700000.000,0.000,PRJ-BZH,ESCROW,OMR
ALMAWJ-BZH,2026-12,1200,Customer Installment Receivables,6100000.000,0.000,500000.000,900000.000,5700000.000,0.000,PRJ-BZH,SALES,OMR
ALMAWJ-BZH,2026-12,1400,Development WIP Inventory IAS 2,8900000.000,0.000,1200000.000,0.000,10100000.000,0.000,PRJ-BZH,CONST,OMR
ALMAWJ-BZH,2026-12,2400,Project Term Debt Facility,0.000,9800000.000,0.000,400000.000,0.000,10200000.000,PRJ-BZH,TREASURY,OMR
ALMAWJ-BZH,2026-12,4001,Property Development Revenue,0.000,16500000.000,0.000,2700000.000,0.000,19200000.000,PRJ-BZH,SALES,OMR
ALMAWJ-BZH,2026-12,5001,Recognized Cost of Sales,7300000.000,0.000,700000.000,0.000,8000000.000,0.000,PRJ-BZH,CONST,OMR
ALMAWJ-PLM,2026-12,1010,Bank Muscat Operating Unrestricted,1000000.000,0.000,600000.000,200000.000,1400000.000,0.000,PRJ-PLM,TREASURY,OMR
ALMAWJ-PLM,2026-12,1020,Escrow Restricted Account,1200000.000,0.000,500000.000,100000.000,1600000.000,0.000,PRJ-PLM,ESCROW,OMR
ALMAWJ-PLM,2026-12,1200,Customer Installment Receivables,4500000.000,0.000,400000.000,700000.000,4200000.000,0.000,PRJ-PLM,SALES,OMR
ALMAWJ-PLM,2026-12,1400,Development WIP Inventory IAS 2,4100000.000,0.000,900000.000,0.000,5000000.000,0.000,PRJ-PLM,CONST,OMR
ALMAWJ-PLM,2026-12,2400,Project Term Debt Facility,0.000,3500000.000,0.000,300000.000,0.000,3800000.000,PRJ-PLM,TREASURY,OMR
ALMAWJ-PLM,2026-12,4001,Property Development Revenue,0.000,11200000.000,0.000,2300000.000,0.000,13500000.000,PRJ-PLM,SALES,OMR
ALMAWJ-PLM,2026-12,5001,Recognized Cost of Sales,3900000.000,0.000,1100000.000,0.000,5000000.000,0.000,PRJ-PLM,CONST,OMR
ALMAWJ-CORP,2026-12,6100,Group Admin & Sales Overheads,3000000.000,0.000,350000.000,0.000,3350000.000,0.000,CONSOL,CORP,OMR
ALMAWJ-CORP,2026-12,7100,Net Finance Cost Expensed,900000.000,0.000,150000.000,0.000,1050000.000,0.000,CONSOL,TREASURY,OMR
ALMAWJ-CORP,2026-12,3000,Share Capital & Retained Earnings,0.000,3700000.000,0.000,700000.000,0.000,4400000.000,CONSOL,CORP,OMR
"""

    const val SAMPLE_PROJECT_SCHEDULE_CSV = """ProjectCode,ProjectName,ContractedSalesOmrM,CollectionsOmrM,OverdueReceivablesOmrM,ActualIncurredCostOmrM,CommittedCostOmrM,EstimatedCostToCompleteOmrM,PhysicalProgressPct,PlannedProgressPct,SoldUnits,ReservedUnits,AvailableUnits,DebtDrawnOmrM,Dscr,DelayMonths,RiskRating
PRJ-MRN,Marina Residences,34.500,26.400,0.850,25.900,5.200,7.100,82.0,83.0,268,18,34,11.800,1.52,1,AMBER
PRJ-GRD,Garden Villas,24.100,18.200,0.400,11.600,6.500,9.100,56.0,51.0,152,12,16,5.800,1.95,0,GREEN
PRJ-BZH,Business Heights,19.800,13.400,0.720,10.200,9.400,14.900,41.0,44.0,186,18,76,10.200,1.26,1,AMBER
PRJ-PLM,Palm Waterfront,13.900,9.100,0.280,5.100,8.200,10.400,24.0,24.0,76,14,130,3.800,1.72,0,GREEN
"""
}

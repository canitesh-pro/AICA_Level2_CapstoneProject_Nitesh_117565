const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DATABASE_ID = "ai-studio-android-realesta-5d276ad8-06f3-4b08-a56f-e8f8892928cc";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function validProjectPayload(uid, ts) {
  return {
    userId: uid,
    code: "PRJ-MRN",
    name: "Marina Residences",
    entityName: "Al-Mawj Marina SPV LLC",
    propertyType: "MIXED_USE",
    projectStatus: "ACTIVE",
    gdvOmr: 42.0,
    contractedSalesOmr: 31.2,
    collectionsOmr: 21.8,
    overdueReceivablesOmr: 1.4,
    approvedBudgetOmr: 31.0,
    actualIncurredCostOmr: 24.5,
    committedCostOmr: 6.2,
    estimatedCostToCompleteOmr: 2.15,
    physicalProgressPct: 75.0,
    plannedProgressPct: 80.0,
    certifiedProgressPct: 73.5,
    totalUnits: 320,
    soldUnits: 242,
    reservedUnits: 24,
    availableUnits: 54,
    netSaleableAreaSqm: 38400.0,
    debtDrawnOmr: 12.5,
    facilityLimitOmr: 18.0,
    dscr: 1.42,
    delayMonths: 2,
    riskRating: "RED",
    expectedHandover: "Q3 2027",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user: cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").doc("prj_1").set(validProjectPayload(ALICE_UID, ts))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("config").doc("settings").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("exceptions").get());
});

test("Authenticated owner: valid WorkspaceSettings create & partial update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("config").doc("settings").set({
      userId: ALICE_UID,
      themeId: "EXECUTIVE_NAVY_GOLD",
      currencyCode: "OMR",
      displayScale: "MILLIONS",
      activePeriod: "2026-11",
      confidentialMode: false,
      sampleDataLoaded: true,
      activeRole: "CFO",
      minLiquidityThresholdM: 6.0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("config").doc("settings").update({
      themeId: "EMERALD_FINANCE",
      confidentialMode: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field (Shadow Update Test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("config").doc("settings").update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner: valid MisProject create, partial update, and list succeed; rejects @DocumentId id key", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("prj_marina").set(validProjectPayload(ALICE_UID, ts))
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("projects").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("prj_marina").update({
      physicalProgressPct: 76.5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject explicit id key on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("prj_bad").set({
      ...validProjectPayload(ALICE_UID, ts),
      id: "prj_bad",
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("prj_future").set(
      validProjectPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );
});

test("Cross-user isolation: Bob cannot read or mutate Alice's financial data", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("projects").doc("prj_marina").set(validProjectPayload(ALICE_UID, ts));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("prj_marina").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("prj_marina").update({
      physicalProgressPct: 10.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("GL mappings, TB uploads, and Exceptions rules enforce schema & ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gl_mappings").doc("gl_4001").set({
      userId: ALICE_UID,
      glCode: "4001",
      accountName: "Residential Unit Sales Revenue",
      statementSection: "PL_REVENUE",
      projectCode: "PRJ-MRN",
      allocationRule: "Direct Project Attribution",
      mappingVersion: 1,
      approved: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tb_uploads").doc("tb_2026_11").set({
      userId: ALICE_UID,
      fileName: "AlMawj_TB_Nov2026.csv",
      reportingPeriod: "2026-11",
      entityCode: "GRP-CONS",
      rowCount: 42,
      totalDebitOmr: 185420.5,
      totalCreditOmr: 185420.5,
      unmappedCount: 0,
      balanced: true,
      status: "VALIDATED",
      notes: "Auto-reconciled with zero unmapped GL accounts",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("exceptions").doc("exc_1").set({
      userId: ALICE_UID,
      title: "Business Heights - construction delay",
      projectName: "Business Heights",
      category: "CONSTRUCTION",
      severity: "RED",
      financialImpactOmr: 1.85,
      description: "8 percentage points behind approved baseline schedule.",
      owner: "VP Construction",
      mitigationAction: "Deploy second MEP shift & accelerate facade procurement",
      resolutionStatus: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Closing period & AI commentary terminal LOCKED enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("closing_periods").doc("per_2026_11").set({
      userId: ALICE_UID,
      periodCode: "2026-11",
      periodLabel: "November 2026",
      workflowStatus: "APPROVED",
      completedSteps: 15,
      totalSteps: 17,
      controllerReviewer: "Senior Financial Controller",
      cfoApprover: "Group CFO",
      auditNote: "Approved for Board pack distribution",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("closing_periods").doc("per_2026_11").update({
      workflowStatus: "LOCKED",
      completedSteps: 17,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot silently edit locked period without reopening reason
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("closing_periods").doc("per_2026_11").update({
      workflowStatus: "DRAFT",
      auditNote: "short",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Controlled reopen with mandatory reason >= 10 chars succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("closing_periods").doc("per_2026_11").update({
      workflowStatus: "RETURNED",
      auditNote: "CFO requested accrual adjustment for retention release",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // AI Commentary locking
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_commentary").doc("ai_1").set({
      userId: ALICE_UID,
      periodCode: "2026-11",
      title: "November 2026 Executive Board Summary",
      promptText: "Summarize portfolio margin and cash risks",
      commentaryBody: "Portfolio GDV stands at OMR 125.000M with 62.8% contracted sales.",
      editedNotes: "",
      approvalStatus: "LOCKED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_commentary").doc("ai_1").update({
      editedNotes: "Tampering after lock",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
